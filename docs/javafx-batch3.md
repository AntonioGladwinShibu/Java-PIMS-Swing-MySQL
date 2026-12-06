# Batch 3 — JavaFX migration and acceptance

## Architecture and rationale

```mermaid
flowchart TD
  Main --> PimsApplication --> Navigator
  Navigator -->|FXML controller factory| AppContext
  Navigator --> LoginView
  Navigator --> SignupView
  Navigator --> DashboardView
  Navigator --> InventoryView
  Navigator --> LendingFrame
  Navigator --> MaintenanceFrame
  Navigator --> AnalyticsFrame
  LoginView --> LoginController
  SignupView --> SignupController
  DashboardView --> DashboardController
  InventoryView --> InventoryController
  LoginController --> AuthService
  SignupController --> AuthService
  AuthService --> UserSession
  InventoryController --> InventoryServiceImpl --> ItemRepo
  InventoryServiceImpl --> DataSubject --> AnalyticsFrame
  DashboardController --> Navigator
```

- MVC: FXML handles layout, controllers handle UI events, domain/service/repository remain independent of UI. Inventory uses typed `Item` rows and typed `LocalDate` inputs rather than untyped Swing table data. The shared service enforces domain validation and user ownership.
- Factory and DI: `AppContext.createController(Class, Navigator)` constructs the new controllers; its existing one-argument factory still constructs Member B's controllers. `Navigator` owns FXML loading and stage lifecycle instead of scattering `new JFrame` and `new Stage` throughout controllers.
- Observer: Inventory writes use the existing service, which publishes `DataChange.INVENTORY`. Analytics stays on the JavaFX thread and receives notifications. Closing its window triggers existing observer detachment.
- Logout: close every owned module window before clearing the session and show the login view. Navigation guards reject unauthenticated dashboard/module entry. Duplicate clicks focus the existing module stage rather than creating duplicates. The existing development launcher delegates to ordinary login.
- Authentication: `AuthTaskRunner` runs JDBC and hashing in a daemon worker and dispatches success/failure through JavaFX Task handlers. The form is disabled during work and password field cleared on submission. It does not implement password reset or bulk legacy-account migration.
- Inventory: calendar-only date input deliberately avoids ambiguous or invalid text parsing; optional expiry is cleared explicitly. Add, update, delete, refresh, selection, clear and back are retained. Search is not added because it was not part of the original behavior. Deleting an item confirms the schema's cascading removal of lending/maintenance records. Inventory SQL is now only in the repository. Database work in inventory and Member B modules is still synchronous, so slow DB calls can freeze the UI. Moving these to workers requires coordinating Observer threading and session cancellation; deferred to avoid introducing new cross-module concurrency issues.
- Member B source code, FXML, CSS, database schema, Maven dependencies and security policy are unchanged.

## Run and verify

Set JDK 21 and Maven; initialize a **disposable** MySQL database with `schema.sql`, then set `PIMS_DB_URL`, `PIMS_DB_USER`, `PIMS_DB_PASSWORD` as appropriate. Never use personal/production data for test runs. `mvn clean verify` runs normal tests. To run all tests locally, also set `PIMS_DB_IT=true` and `PIMS_FX_IT=true`. A graphical display is required; Linux headless environments can use `xvfb-run -a mvn clean verify`. GitHub Actions uses Ubuntu 24.04, disposable MySQL, Xvfb and the report guard. The new GUI smoke test uses real JavaFX FXML/controller loading and disposable MySQL accounts, then deletes those accounts. A green CI run must contain `JavaFX workflow test passed` and five executed JDBC tests. Inspect actual counts/coverage; the expected source test count is 63 if no additional local tests were introduced.

## Manual acceptance

- Start with `mvn javafx:run`. Verify login and signup, short/duplicate signup rejection, correct and incorrect login, and return from signup. Verify no authentication bypass via DevLauncher.
- Open each module from the dashboard. Check each window's styling, sizing, close and reopen; opening a module twice focuses the same window.
- In inventory, add an item with no expiry, add one with expiry, select and edit, clear expiry, clear form, refresh, reject nonnumeric or negative quantity, reject missing required fields, cancel deletion and confirm deletion of a disposable item. Check that the analytics window updates while open.
- Open all modules, log out, confirm every module is closed and login is displayed; log in as another account and verify isolation. Close the main stage and confirm the process exits.
- Validate actual CI reports and preserve screenshots, run URL and commit hash. SonarQube remains optional and release packaging remains a later batch.

## Implementation scope

Base: latest supplied ZIP plus reference Batch 1.5 and 2 changes. The reported green Batch 2 commit is not independently checked out here. Review the patch against your local branch before applying or manually replacing files. No claims of full JavaFX runtime verification are made until CI/local execution passes.
