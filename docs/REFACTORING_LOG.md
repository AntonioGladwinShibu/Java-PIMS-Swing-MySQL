# Batch 1: shared infrastructure and inventory backend

Baseline: supplied teammate ZIP, archive comment `ea4a72e58dcd398bef17f9c969329071272ed4db`. Original archive remains unchanged. This is an incremental hybrid build, not the final JavaFX migration.

| ID | Before | Change | Rationale | Evidence |
| --- | --- | --- | --- | --- |
| RF-A-01 | Swing dialogs, hard-coded credentials, null return on connection failure; incompatible singleton calls | DBConnection opens a fresh connection per call; environment configuration; SQLException; method-reference wiring | Separate UI from infrastructure, explicit failure, dependency injection | Java compiler, smoke checks, code diff |
| RF-A-02 | Member B repositories and integration fixture did not close acquired connections | Try-with-resources for each connection; document provider contract | Prevent leaks, clear resource ownership | Java compiler and diff; live MySQL tests pending |
| RF-A-03 | Missing implementation of shared InventoryService | ItemRepo, JdbcItemRepo, InventoryServiceImpl; shared Item and InventoryService reused | Repository, SRP, DIP, preserve Member B API | Java compiler, smoke checks, seven JUnit tests authored |
| RF-A-04 | Inventory insert/update duplicate SQL field binding and inconsistent validation | Shared bindFields, typed Item, service validation for both operations | DRY, Extract Method, Extract Class | Code diff; smoke tests |
| RF-A-05 | Inventory changes not delivered to existing Observer infrastructure | Notify existing DataSubject after successful repository operations | Observer reuse; no duplicate notification mechanism | Smoke and JUnit tests |
| RF-A-06 | Old dashboard referenced incompatible Swing constructors | Temporary LegacyFxBridge reuses existing FXML controller factory | Incremental migration; remove bridge when dashboard migrates | Code inspection; GUI not run |
| RF-A-07 | No CI workflow; Maven launch/compiler configuration incomplete | Maven compiler and JavaFX plugin, GitHub Actions verify, Windows launcher uses Maven | Reproducible build and continuous integration | Configuration authored; CI not run |

## Intentional behavior decisions

- New backend requires name, category, purchase date and nonnegative quantity; zero allowed, expiry optional. Length checks match schema. Update uses same rules as create. Missing or foreign item reports an error instead of success. No date ordering rule introduced.
- Existing Swing inventory does not yet consume the new service; the Observer notifications apply only to new backend operations. Authentication is still legacy and plaintext password handling must be replaced in a separate change.
- Existing shared `InventoryService` read interface is unchanged; `AppContext` exposes the concrete CRUD implementation to the future inventory controller. Member B receives the read interface.
- No pooling or persistent connection singleton; each operation closes its own connection. No schema changes.
- The temporary Swing/JavaFX bridge is not runtime verified. Remove it and the dev authentication bypass before release. Existing dev launcher is for local development only.
- Historical credentials in the supplied archive or upstream Git history are not erased by this change. Rotate any real exposed credentials. The setup script now imports the schema without resetting root credentials or stopping MySQL.

## Verification

JDK 21 compiler, `--release 17`: non-GUI inventory, common contracts, database provider, lending, maintenance and analytics backend compiled successfully. Standalone smoke harness: 10 checks passed (see `verification/batch1-smoke.txt`). The harness uses an in-memory fake and a simulated JDBC failure; it is not a live database test. Seven JUnit/Mockito tests and one opt-in MySQL integration test authored but not executed: Maven and JavaFX dependencies unavailable, network DNS failed. Full application compilation, GUI startup and database integration remain unverified. GitHub CI workflow authored, not executed. No release workflow yet.

## Local verification

Use JDK 21 and Maven, with `schema.sql` imported into a disposable MySQL database. Set `PIMS_DB_PASSWORD` (may be empty), optionally `PIMS_DB_USER` and `PIMS_DB_URL`.

- `mvn clean verify` — default tests, DB integration opt-in disabled.
- Set `PIMS_DB_IT=true` and use a disposable database, then `mvn clean verify` — include integration tests.
- `mvn javafx:run` — temporary hybrid application, not yet final JavaFX app.

Suggested commit: `refactor: establish inventory backend and shared JDBC infrastructure`.

## Batch 1.5 — Advanced CI

- Acceptance review: uploaded source matches Batch 1 reference ignoring whitespace, except missing ConnectionProvider contract comment (restored), heading and IDE metadata. User reports initial CI passed; actual run logs not supplied.
- CI-A-01: JaCoCo 0.8.12 agent and verify-phase reports; no arbitrary coverage threshold before baseline measurement.
- CI-A-02: MySQL 8.4 ephemeral service, schema initialization, non-root test user, integration opt-in enabled. Test credentials are disposable CI-only literals, never production credentials.
- CI-A-03: report guard rejects missing/skipped/failed repository tests and missing/empty coverage.
- CI-A-04: optional SonarQube Server analysis with quality gate on default-branch pushes, enabled only after configuring server and token. Not a required PR gate yet.
- No business logic or schema changed. Maven, Docker and MySQL unavailable in review environment; live CI and SonarQube verification pending.

## Batch 2 — Authentication and session

- RF-A-08: Extract User, UserRepo, JdbcUserRepo and AuthService from Swing login/signup; prepared statements, connection ownership, duplicate-key translation and constructor injection.
- RF-A-09: PasswordHasher strategy and JDK PBKDF2-HMAC-SHA256 (600,000 iterations, 16-byte random salt, 32-byte key). New passwords hashed, old plaintext upgraded after exact verification with conditional SQL update. Malformed reserved-prefix records fail closed; dormant legacy accounts remain plaintext until migration/reset. This is an intentional security behavior change, not pure refactoring.
- RF-A-10: Encapsulate session identity in UserSession, injected into AuthService and accessed through AppContext. Member B retains IntSupplier contracts. Remove public static login ID and development bypass; legacy inventory consumes session but still uses its old SQL.
- RF-A-11: Add 14 JUnit unit tests and one JDBC integration test; extend CI report guard to require the new test. No schema, dependencies or CI workflow changes.
- User-reported Batch 1.5 CI success (screenshot: Java CI #4, commit 595c604, feature/batch, 68 seconds); individual coverage and logs not supplied.
- Batch 2 backend compiled with JDK 21 targeting Java 17; 15 standalone smoke checks passed (see verification/batch2-smoke.txt). Full Maven/JUnit, live MySQL, GUI and new CI not run in this environment.
- Temporary Swing screens continue to call auth synchronously; move blocking work off the JavaFX UI thread during migration. Logout UI, credential reset, dormant-account cleanup and full security review remain pending.


## Batch 3 — JavaFX migration

- RF-A-12: Replace Swing entry point and four legacy screens with JavaFX Application, FXML and controllers. Preserve existing module FXML and shared CSS; remove seven obsolete Swing/bridge source files. Git history preserves their original contents.
- RF-A-13: Navigator centralizes authenticated navigation and owns one window per module. Logout closes all module windows (including analytics observers) before clearing session. Reuse AppContext controller factory and Member B's original factory overload.
- RF-A-14: Connect InventoryController to InventoryServiceImpl, removing duplicate presentation-layer SQL and validation. Use typed TableView and DatePicker, keep optional expiry, preserve ownership and existing Observer. Delete confirmation warns about schema cascade.
- RF-A-15: Run authentication and registration through background JavaFX Task; disable form during execution. Inventory CRUD remains synchronous to match the existing FX-thread Observer and Member B controllers.
- CI-A-05: Add opt-in JavaFxWorkflowTest covering navigation, real login, inventory CRUD, analytics notification, logout and account isolation; execute with Xvfb and disposable MySQL in CI; require its XML report.
- Batch 2 user evidence: Java CI #5, commit e971cfd on feature/batch, successful in 54 seconds (screenshot; individual counts not supplied).
- Batch 3 base reconstructed from supplied project + Batch 1.5 and 2 reference files, not a direct checkout of e971cfd. Verification details in `verification/batch3-checks.txt`. Full JavaFX/Maven/MySQL execution pending.

## Batch 4 — Continuous Delivery

- CD-A-01: Extract reusable CI entry (`workflow_call`); preserve branch/PR verification, call the same checks from the release workflow on version tags and previews.
- CD-A-02: Build native jpackage app images on Linux x64, Windows x64, macOS ARM64 and macOS Intel; include runtime libraries, bundled Java, schema and quick start. No changes to business rules or schema.
- CD-A-03: Verify packaging inputs and output structure; add packaging-helper unit tests and Linux native launcher smoke mode. `--smoke-test` opens login and exits without authentication or database access.
- CD-A-04: Validate numeric versions and default-branch ancestry; publish only after all CI/matrix jobs pass and checksums verify. Preview workflow uploads artifacts without publishing. Only publish job gets write permission. Unsigned portable app images, not installers; OS-specific runtime testing, signing and SonarQube still outstanding.
- Batch 3 evidence: CI #8 success at e71a63c, feature/batch, 89 seconds; 26 manual scenarios marked complete. User-supplied coverage screenshot: 45% instructions, 47% branches, 503/1122 lines (44.83%), UI 0%; report origin not confirmed. See docs/devops/batch4.md.

## Batch 5 — Quality and final evidence

- QA-A-01: Add naming/import-based architecture regression check; no Swing/AWT imports in production, JDBC imports forbidden in presentation classes, JavaFX imports forbidden in named services/repositories/hashers. Lightweight heuristic, not full dependency analysis.
- QA-A-02: Export actual Surefire and JaCoCo metrics to target/quality-summary.json and upload in CI. Four Python helper tests cover success, forbidden imports, missing coverage and failed tests. No invented thresholds or exclusion of low-coverage packages.
- QA-A-03: Document local SonarQube and optional existing CI integration, original/final measurement methodology, architecture diagrams and report draft. Real Sonar results and full Maven/CI execution pending.
- Evidence: reconstructed source from latest uploaded ZIP plus reference batches 1.5–4, with Batch 3 deletions. Architecture import check and four Python tests passed. User screenshot shows CI #12 and #13 passed; CD publication not independently confirmed.
