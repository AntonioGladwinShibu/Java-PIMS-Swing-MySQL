# Architecture and pattern evidence

## Original (AS-IS)

```mermaid
flowchart TD
 Main --> LoginFrame
 LoginFrame --> DashboardFrame
 DashboardFrame --> InventoryFrame
 DashboardFrame --> LendingFrame
 DashboardFrame --> MaintenanceFrame
 DashboardFrame --> AnalyticsFrame
 LoginFrame --> DBConnection
 SignupFrame --> DBConnection
 InventoryFrame --> DBConnection
 LendingFrame --> DBConnection
 MaintenanceFrame --> DBConnection
 AnalyticsFrame --> DBConnection
 DBConnection --> MySQL[(MySQL)]
```

The original frames combine UI and JDBC. The login frame owns shared static identity. Navigation arrows represent simplified runtime calls.

## Refactored (TO-BE)

```mermaid
flowchart TD
 Main --> PimsApplication
 PimsApplication --> Navigator
 PimsApplication --> AppContext
 Navigator --> FXML[FXML views and controllers]
 AppContext --> FXML
 FXML --> Services[Auth / Inventory / Lending / Maintenance / Analytics services]
 Services --> Contracts[Repository contracts]
 JDBC[JDBC repository implementations] --> Contracts
 JDBC --> ConnectionProvider
 DBConnection -. implements via method reference .-> ConnectionProvider
 DBConnection --> MySQL[(MySQL)]
 AppContext --> Services
 AppContext --> JDBC
 Services --> UserSession[UserSession: auth establishes identity]
 FXML --> UserSession
```

Analytics aggregates other service data rather than owning a dedicated repository. The session arrows summarize identity use, including IntSupplier injection; they do not imply every service directly depends on UserSession.

## Authentication and inventory class relationships

```mermaid
classDiagram
 AuthService --> UserRepo
 AuthService --> PasswordHasher
 AuthService --> UserSession
 JdbcUserRepo ..|> UserRepo
 Pbkdf2PasswordHasher ..|> PasswordHasher
 JdbcUserRepo --> ConnectionProvider
 UserRepo --> User
 InventoryServiceImpl ..|> InventoryService
 InventoryServiceImpl --> ItemRepo
 InventoryServiceImpl --> DataSubject
 JdbcItemRepo ..|> ItemRepo
 JdbcItemRepo --> ConnectionProvider
 ItemRepo --> Item
 DataChangeNotifier ..|> DataSubject
 DataChangeNotifier --> DataObserver
 AnalyticsFrame ..|> DataObserver
 LoginController --> AuthService
 SignupController --> AuthService
 InventoryController --> InventoryServiceImpl
 DashboardController --> Navigator
```

## Pattern register

| Pattern/principle | Actual participants | Motivation / trade-off |
|---|---|---|
| Repository | UserRepo/JdbcUserRepo, ItemRepo/JdbcItemRepo, LendingRepo/JdbcLendingRepo, MaintenanceRepo/JdbcMaintenanceRepo | Isolate SQL; extra interfaces enable test doubles |
| Strategy | PasswordHasher, Pbkdf2PasswordHasher, AuthService | Separate credential algorithm; one concrete production strategy, future algorithms require migration/dispatch |
| Observer | DataSubject, DataChangeNotifier, DataObserver, AnalyticsFrame; inventory/lending/maintenance services publish | Decouple refresh; synchronous notifications require lifecycle/thread discipline |
| Singleton | AppContext.getInstance | Central composition root; global access is a trade-off |
| Simple factory / controller factory | AppContext.createController, Navigator, FXMLLoader | Constructor injection for FXML; not necessarily GoF Factory Method |
| MVC-style presentation | FXML, controllers, domain models and services | Separate layout and orchestration from application rules |
| Dependency Injection | Service constructors, controller factory, ConnectionProvider | Substitute dependencies; technique rather than GoF pattern |

## Remaining debt

Inventory and Member B database operations can block FX thread. Observer exceptions can propagate after persistence. Source import checks are not a complete dependency graph or security audit. Existing plaintext accounts not yet upgraded need reset/migration before production use. Unsigned portable packages, external MySQL, and unverified Sonar results should be disclosed. Coordinate changes to Member B modules rather than silently redesigning them.
