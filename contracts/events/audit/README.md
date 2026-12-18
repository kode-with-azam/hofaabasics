# audit.events — owned by insights-service (audit module)

Many producers, one consumer. Key = tenantId. Envelope as every other event; payload as in AuditRecorded.v1.example.json.
Add fields only; never rename or remove one. `details` holds IDs and amounts, never personal data.