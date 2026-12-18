locals {
  event_topics = ["orders.events", "payment.events", "inventory.events", "pricing.events", "catalog.events"]
  topics       = toset(concat(local.event_topics, [for t in local.event_topics : "${t}.dlq"]))
}

resource "kafka_topic" "topic" {
  for_each           = local.topics
  name               = each.value
  partitions         = 6
  replication_factor = 1       # one local broker; 3 in a real cluster
}

# Step 6.11: many producers, one owner (insights-service). Key = tenantId, so one shop's entries stay in order.
resource "kafka_topic" "audit" {
  for_each           = toset(["audit.events", "audit.events.dlq"])
  name               = each.value
  partitions         = 6
  replication_factor = 1
  config = {
    "retention.ms" = tostring(30 * 24 * 60 * 60 * 1000)   # 30 days on Kafka; the database keeps entries for years
  }
}