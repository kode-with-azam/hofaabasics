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
