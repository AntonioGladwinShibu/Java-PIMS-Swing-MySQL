# Batch 4 — Continuous Delivery

## Goal and architecture

Deliver versioned, portable JavaFX app images with a bundled Java 21 runtime and all runtime dependencies, without deploying MySQL or requiring Maven on end-user machines. Use `jpackage --type app-image` rather than creating OS-specific installers. The platform matrix builds on Windows x64, Linux x64, macOS ARM64 and macOS Intel; JavaFX native libraries cannot be shared between these platforms.

```mermaid
flowchart TD
    A[Manual preview or vMAJOR.MINOR.PATCH tag] --> B[Validate version and source]
    B --> C[Reuse Java CI: MySQL, Xvfb, JUnit, JaCoCo]
    C --> D[Build four native app images]
    D --> E[Verify dependencies, launcher and runtime]
    E --> F[Linux packaged login smoke check]
    F --> G[Upload archives and SHA-256 sidecars]
    G --> H{Version tag push?}
    H -->|No| I[Preview artifacts only]
    H -->|Yes| J[Verify all four checksums]
    J --> K[Publish GitHub Release]
```

The diagram simplifies parallel packaging; Linux smoke verification runs only on the Linux matrix job. All matrix jobs must succeed before the publish job can run.

## Design decisions

- `ci.yml` gains `workflow_call` so delivery reuses the same test implementation, including the integration-report guard. Branch pushes continue running CI; tags invoke CI through the release workflow. No test suite or database schema is changed.
- `release.yml` supports a manual preview (never publishes) and official version-tag pushes. The tag's commit must be reachable from the default branch. Only the publishing job gets `contents: write`; no personal token is needed. Failed tests or packages block publication.
- `package_release.py` copies Maven runtime dependencies (not test dependencies), checks the application JAR and JavaFX native libraries, and packages a classpath application with `Main` as launcher. The runtime includes the Java SE modules and additional crypto, charset, locale and unsupported modules. The Maven project version remains `1.0-SNAPSHOT`; the Git tag supplies the distribution version independently.
- Numeric versions use `v1.0.0` format: positive major (up to four digits), minor and patch up to two digits, no prerelease suffix. Manual preview input omits `v`.
- Linux/macOS use tar.gz to retain executable permissions and symlinks; Windows uses ZIP. The schema and quick start are included outside the native app image. SHA-256 sidecars are produced and rechecked before publication. No live database or production credentials are packaged.
- The Linux packaging step starts the native launcher under Xvfb with `--smoke-test`; the real login view is loaded, a success marker is printed, and the app exits. This does not authenticate or access the database. Windows/macOS receive structural validation but require manual launch verification on actual target machines. CI's full JavaFX/MySQL integration test remains mandatory on Linux.
- The releases are portable unsigned app images; no MSI, DMG, DEB, signing, notarization or automatic installation. Mac/Windows security warnings may occur. SonarQube remains optional, not a release gate.

## Run a preview first

1. Commit and push Batch 4 to the feature branch; check Java CI. If the delivery workflow is not visible in Actions, merge the reviewed workflow into the default branch first (manual-dispatch workflows must exist there).
2. In Actions > PIMS Continuous Delivery > Run workflow, select the branch and enter `1.0.0`. The publish job is skipped by design. Download all four `pims-distribution-*` artifacts; extract the outer GitHub artifact, then verify and extract the contained app archive.
3. Run the package for your OS using the included QUICKSTART.md and a disposable database. Check login, inventory CRUD, Member B modules and logout. Save release preview logs, package sizes and test evidence. Request teammate review before creating the official tag.

Local packaging: with JDK 21, Maven and Python 3.12 on PATH, first run `mvn clean verify` with the required DB/FX settings and `python3 scripts/check_ci_reports.py` (Linux Xvfb as in CI). Then run `python3 scripts/package_release.py --version 1.0.0` (Windows: `python`); Linux may append `--smoke` if Xvfb is available. Packaging performs a fresh build with `-DskipTests` because verification is a separate gate. A packaging-only local run is not evidence that all tests passed.

## Publish official release

After review and merge into the default branch (assumed `main` below):

```bash
git switch main
git pull --ff-only origin main
git status
git tag -a v1.0.0 -m "PIMS 1.0.0 — JavaFX release"
git push origin v1.0.0
```

The tagged commit must contain both workflows. The release workflow reruns full CI and packaging; if all four packages and checksums are present and valid, it publishes GitHub Release `v1.0.0`. A tag alone is not evidence of successful delivery. Inspect the release assets and manually test the downloaded package. Avoid force-updating tags or overwriting release assets. If release publication fails, inspect the logs; fix defects in a new commit and create a new version tag rather than silently changing a published version.

## Batch 3 evidence received

User screenshot: Java CI #8, commit `e71a63c`, `feature/batch`, success in 89 seconds. User marked all 26 manual scenarios as complete. JaCoCo screenshot: instruction coverage 45% (2256/4939), branch coverage 47% (149/312), line coverage 503/1122 = 44.83%, method coverage 133/291, class coverage 27/44. The `ui` package shows 0% instruction coverage; this screenshot may be a local report with optional tests disabled. The origin of the coverage report is not independently established. Download the CI coverage artifact to record the full verified baseline. No percentage is invented or enforced here.

## Acceptance

CI and packaging-helper tests pass; manual preview succeeds on all four runners; Linux packaged smoke marker appears; all four archives and checksums exist; at least the team's actual platform package is manually exercised; official tag publishes only after the gate succeeds. SonarQube, dormant legacy account cleanup, signing/notarization and further coverage improvements remain separate work.
