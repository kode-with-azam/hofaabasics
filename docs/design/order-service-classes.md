# order-service low-level design

From the build guide: Phase 1. Six services, one platform starter, hexagonal inside each → Step 1.2 The platform starter and the hexagonal layout.

```mermaid
classDiagram
  direction LR
  class OrderController {
    +place(PlaceOrderRequest, Jwt) ResponseEntity
    +cancel(UUID, Jwt) ResponseEntity
  }
  class PlaceOrderUseCase {
    <<interface>>
    +place(PlaceOrderCommand) OrderId
  }
  class PlaceOrderService
  class Order {
    -OrderId id
    -CustomerId customerId
    -List~OrderLine~ lines
    -OrderStatus status
    +place(CustomerId, List~OrderLine~)$ Order
    +confirm()
    +cancel(String)
    +total() Money
  }
  class OrderLine {
    +String sku
    +int quantity
    +Money unitPrice
    +subtotal() Money
  }
  class OrderRepository {
    <<interface>>
    +save(Order)
    +findById(OrderId) Optional~Order~
  }
  class PriceLookup {
    <<interface>>
    +currentPrices(Set~String~) Map~String,Money~
  }
  class EventPublisher {
    <<interface>>
    +publish(DomainEvent)
  }
  class OrderRepositoryAdapter
  class PricingRestClient
  class OutboxEventPublisher
  OrderController --> PlaceOrderUseCase
  PlaceOrderService ..|> PlaceOrderUseCase
  PlaceOrderService --> Order
  PlaceOrderService --> OrderRepository
  PlaceOrderService --> PriceLookup
  PlaceOrderService --> EventPublisher
  Order "1" *-- "1..*" OrderLine
  OrderRepositoryAdapter ..|> OrderRepository
  PricingRestClient ..|> PriceLookup
  OutboxEventPublisher ..|> EventPublisher
```
