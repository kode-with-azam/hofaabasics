services/order-service/src/main/java/com/hofaabasics/order/
├── OrderServiceApplication.java
└── ordering/                           the first module; orderquery (Phase 9) and support (Phase S4) sit beside it
    ├── OrderQueries.java               the module's public API for other modules (Step 1.11)
    ├── domain/                         pure Java, no framework imports
    │   ├── Order.java
    │   ├── OrderLine.java
    │   ├── OrderStatus.java
    │   └── port/
    │       ├── in/PlaceOrderUseCase.java
    │       └── out/OrderRepository.java, PriceLookup.java, EventPublisher.java
    ├── application/
    │   └── PlaceOrderService.java      implements PlaceOrderUseCase
    └── adapter/
        ├── in/web/OrderController.java              the REST API: the only way in from outside besides Kafka
        ├── in/messaging/PaymentEventsListener.java
        └── out/
            ├── persistence/OrderEntity.java      JPA entity, never leaves this package
            ├── persistence/OrderJpaRepository.java
            ├── persistence/OrderRepositoryAdapter.java   implements OrderRepository
            ├── messaging/OutboxEventPublisher.java       implements EventPublisher (Phase 6)
            └── pricing/PricingRestClient.java            implements PriceLookup by calling storefront-service