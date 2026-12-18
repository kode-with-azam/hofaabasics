package com.hofaabasics.platform.events;

import static java.nio.charset.StandardCharsets.UTF_8;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.TimeUnit;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.header.Header;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.actuate.endpoint.annotation.Endpoint;
import org.jspecify.annotations.Nullable;
import org.springframework.boot.actuate.endpoint.annotation.Selector;
import org.springframework.boot.actuate.endpoint.annotation.WriteOperation;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.util.ClassUtils;

/**
 * Step 6.9b: POST /actuator/dlqreplay/{topic} with {"group":"inventory"} sends that group's dead letters back to {topic}.
 * Bad data is skipped unless includeBadData=true. Safe to repeat: consumers are idempotent.
 */
@Endpoint(id = "dlqreplay")
public class DlqReplayEndpoint {

    private static final Logger log = LoggerFactory.getLogger(DlqReplayEndpoint.class);

    private final ConsumerFactory<String, String> consumers;
    private final KafkaTemplate<Object, Object> kafka;

    public DlqReplayEndpoint(ConsumerFactory<String, String> consumers, KafkaTemplate<Object, Object> kafka) {
        this.consumers = consumers;
        this.kafka = kafka;
    }

    @WriteOperation
    public Map<String, Object> replay(@Selector String topic, String group, @Nullable Boolean includeBadData) throws Exception {
        String dlq = topic + ".dlq";
        boolean badDataToo = Boolean.TRUE.equals(includeBadData);
        int replayed = 0, skippedBadData = 0, otherGroups = 0;

        Properties overrides = new Properties();
        overrides.put(ConsumerConfig.GROUP_PROTOCOL_CONFIG, "classic");     // no group: we assign partitions ourselves
        overrides.put(ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, "false");
        try (Consumer<String, String> consumer = consumers.createConsumer(null, "dlq-replay", null, overrides)) {
            List<TopicPartition> partitions = consumer.partitionsFor(dlq, Duration.ofSeconds(10)).stream()
                    .map(p -> new TopicPartition(dlq, p.partition())).toList();
            consumer.assign(partitions);
            consumer.seekToBeginning(partitions);
            Map<TopicPartition, Long> end = consumer.endOffsets(partitions);   // snapshot: letters that fail again wait for the next replay

            while (partitions.stream().anyMatch(tp -> consumer.position(tp) < end.get(tp))) {
                for (ConsumerRecord<String, String> dead : consumer.poll(Duration.ofSeconds(1))) {
                    if (dead.offset() >= end.get(new TopicPartition(dead.topic(), dead.partition()))) continue;
                    if (!group.equals(header(dead, KafkaHeaders.DLT_ORIGINAL_CONSUMER_GROUP))) { otherGroups++; continue; }
                    if (!badDataToo && isBadData(header(dead, KafkaHeaders.DLT_EXCEPTION_CAUSE_FQCN))) { skippedBadData++; continue; }
                    kafka.send(backTo(topic, dead)).get(15, TimeUnit.SECONDS);
                    replayed++;
                }
            }
        }

        log.info("DLQ replay {} for group {}: {} replayed, {} bad data skipped, {} of other groups", topic, group, replayed, skippedBadData, otherGroups);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("topic", topic);
        result.put("group", group);
        result.put("replayed", replayed);
        result.put("skippedBadData", skippedBadData);
        result.put("otherGroups", otherGroups);
        return result;
    }

    /** The original record again: same key and value, its own headers (correlationId) without the kafka_dlt-* failure details. */
    private static ProducerRecord<Object, Object> backTo(String topic, ConsumerRecord<String, String> dead) {
        var record = new ProducerRecord<Object, Object>(topic, dead.key(), dead.value());
        for (Header header : dead.headers()) {
            if (!header.key().startsWith("kafka_dlt-")) record.headers().add(header);
        }
        record.headers().add("dlqReplayed", "true".getBytes(UTF_8));
        return record;
    }

    /** Same classification as the error handler: parse errors and InvalidEventException will fail again unchanged. */
    static boolean isBadData(String causeClass) {
        if (causeClass == null) return false;
        try {
            Class<?> cause = ClassUtils.forName(causeClass, DlqReplayEndpoint.class.getClassLoader());
            return tools.jackson.core.JacksonException.class.isAssignableFrom(cause) || InvalidEventException.class.isAssignableFrom(cause);
        } catch (ClassNotFoundException | LinkageError e) {
            return false;
        }
    }

    private static String header(ConsumerRecord<?, ?> record, String name) {
        Header header = record.headers().lastHeader(name);
        return header == null ? null : new String(header.value(), UTF_8);
    }
}