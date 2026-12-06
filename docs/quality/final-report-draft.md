# PIMS refactoring — final engineering report draft

## Scope and methodology

The original Swing/MySQL application was progressively refactored into a JavaFX desktop application with separate services and JDBC repositories. Member A owns authentication, inventory and shared engineering infrastructure; Member B owns lending, maintenance and analytics. The project uses incremental batches, source control, automated verification and review. Consult REFACTORING_LOG.md for the chronological record; do not attribute team work solely to Member A.

## Traceability

| Initial issue | Refactoring / change | Evidence |
|---|---|---|
| SQL and UI mixed | Extract service and repository | AuthService, InventoryServiceImpl, JDBC repos |
| Public static login ID | Encapsulate identity | UserSession and AppContext |
| Hard-coded DB settings / resource leaks | External configuration, try-with-resources | DBConnection, JDBC repos |
| Plaintext credentials | Salted PBKDF2, legacy upgrade | Pbkdf2PasswordHasher, auth tests |
| Repeated Swing layout and navigation | FXML, Navigator, remove legacy classes | Seven FXML screens; architecture import check |
| Missing repeatable verification | Maven, JUnit, Mockito, MySQL, Xvfb, JaCoCo | CI artifacts |
| Manual distribution | Reusable CI, jpackage, matrix, checksums | Release workflow and package artifacts |

## Results — fill from real measurements

| Metric | Original | Refactored |
|---|---|---|
| Java source files | 11 (original ZIP) | 48 (reconstructed Batch 4 source) |
| Sonar code smells / maintainability issues | pending scan | pending scan |
| Cognitive complexity | pending | pending |
| Duplication | pending | pending |
| Security/reliability issues | pending | pending |
| Test execution | no automated tests in original ZIP | use quality-summary.json |
| Full CI line / branch coverage | not measured | use quality-summary.json |
| Quality gate | not measured | pending scan |

Earlier user screenshot showed 503/1122 lines (44.83%), 149/312 branches (47.76%), 2256/4939 instructions (45.68%); UI 0%. Report origin not confirmed, so do not label as full CI coverage. JaCoCo displays truncated whole percentages. Keep local and CI results separate.

CI screenshot evidence: #8 e71a63c 89s; #12 0db54eb on v1.0.0 73s; #13 PR #4 71s. Green CI is not proof of publication. Confirm the separate CD workflow, all four platform assets, checksums and actual launch before reporting release success.

## Evaluation and limitations

Discuss Repository, Strategy, Observer, Singleton, simple controller factory and MVC-style separation using architecture.md. More classes are expected from separation; class count alone is not an improvement metric. Distinguish behavior-preserving refactoring from deliberate security and validation fixes. Report actual skipped tests, quality gate outcome, unresolved issues and external MySQL prerequisite. Add screenshots and Git commit hashes from the actual repository. Include teammate review and contribution summary.

## Conclusion

The architecture supports isolated testing and repeatable delivery. Quantitative improvement claims remain conditional on the original/final Sonar scans and actual final CI metrics. Do not claim all defects resolved or every package tested until evidence is collected.
