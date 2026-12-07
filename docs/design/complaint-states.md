# Complaint states

From the build guide: Phase S4. Complaints, support and account suspension → Step S4.1 The support module in order-service.

```mermaid
stateDiagram-v2
  [*] --> OPEN: customer reports a problem
  OPEN --> IN_PROGRESS: support assigns or replies
  IN_PROGRESS --> WAITING_ON_CUSTOMER: support asks a question
  WAITING_ON_CUSTOMER --> IN_PROGRESS: customer replies
  WAITING_ON_CUSTOMER --> RESOLVED: no reply for 7 days
  IN_PROGRESS --> RESOLVED: resolution chosen
  RESOLVED --> REOPENED: customer disagrees (within 7 days)
  REOPENED --> IN_PROGRESS
  RESOLVED --> CLOSED: 7 days after resolution
  CLOSED --> [*]
```
