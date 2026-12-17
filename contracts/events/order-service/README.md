# order-service events

Topic `orders.events`. Key: the order ID (`aggregateId`). One order's events are always in order.
Header `correlationId`: the request that caused the event (from Step 6.5).

| eventType   | version | When                       | Example                    |
|-------------|---------|----------------------------|----------------------------|
| OrderPlaced | 1       | An order was saved, PENDING | OrderPlaced.v1.example.json |

Rules: fields are only ever added. Renaming or removing one is a new version.
Consumers must ignore fields they don't know, and de-duplicate by `eventId`.
Money is always integer cents with an explicit `currency`.