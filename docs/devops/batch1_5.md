# Batch 1.5 — Verification instructions

1. Apply the patch or copy the changed files, preserving your existing Git history.
2. Run `mvn clean verify` using JDK 21. Open `target/site/jacoco/index.html`. Local MySQL tests are skipped unless PIMS_DB_IT=true.
3. Commit and push; open GitHub Actions > Java CI > verify. Confirm all four JdbcRepositoriesTest cases ran with no skips and inspect the coverage report.
4. Download both report artifacts; record commit SHA, workflow URL, test counts and measured coverage.
5. Enable required verify status check in branch protection, if permitted.
6. Optional SonarQube Server: configure a reachable HTTPS server, project key, token with analysis permissions, and SONAR_ENABLED=true. The scan runs on default-branch pushes only; it is not a pre-merge gate. For a local SonarQube server, run the Maven scanner locally after verify instead.

No numeric coverage threshold yet: establish the real baseline before choosing one. No release workflow yet. Never copy the CI-only passwords into a real database. The MySQL service uses the existing schema name personal_inventory, but is isolated in a disposable runner container.
