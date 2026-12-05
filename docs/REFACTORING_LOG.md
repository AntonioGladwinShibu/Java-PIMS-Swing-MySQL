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
