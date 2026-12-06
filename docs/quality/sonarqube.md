# SonarQube quality analysis

Use JDK 21, Maven and Docker. The existing Maven configuration imports JaCoCo XML and the existing CI step uses Maven scanner 5.0.0.4389. No sonar-project.properties is required for this Maven project.

## Local evaluation

Start a local-only evaluation server (not a production deployment):

```sh
docker run -d --name pims-sonar -p 127.0.0.1:9000:9000 -e SONAR_ES_BOOTSTRAP_CHECKS_DISABLE=true -v pims-sonar-data:/opt/sonarqube/data sonarqube:community
```

Open http://localhost:9000 when ready; use the initial admin/admin credentials and change the password. Create a local project with key `pims-final`, generate a project analysis token, and set `SONAR_TOKEN` in your shell (never commit it). Record the actual server version and image digest. This floating image tag is for local evaluation only. See the official installation documentation for host requirements, including Elasticsearch settings.

Run `mvn clean verify` first. For full coverage, enable both `PIMS_DB_IT=true` and `PIMS_FX_IT=true` with a disposable initialized MySQL database and a working graphical display (on Linux use Xvfb as in CI). Otherwise document skipped tests and label coverage as local/partial. Then run:

```sh
mvn org.sonarsource.scanner.maven:sonar-maven-plugin:5.0.0.4389:sonar -Dsonar.projectKey=pims-final -Dsonar.host.url=http://localhost:9000 -Dsonar.qualitygate.wait=true
```

In PowerShell quote each `-D...` argument. Use a shell environment variable for the token, not a command-line argument. A failed quality gate is a result to investigate, not a reason to suppress findings. Capture Overview, Issues and Quality Gate screenshots, scan date, commit, rule profile, server version, and test scope. Do not record secrets.

## Original baseline comparison

Extract the original ZIP in a separate directory. Its Java files are flat and it has no Maven build. For a comparable Java scan, create a temporary measurement-only Maven wrapper with the original Java files under src/main/java, the same Java release and JDBC dependency. Do not change original Java logic. Scan with separate project key `pims-original` on the same server, same quality profile and source scope. Keep the wrapper outside production history. Original coverage is unavailable unless measured; no tests is not itself a measured 0% result. Compare main-code metrics, not generated/test files. Record actual metrics rather than estimates.

## Optional GitHub analysis

The existing CI step runs on default-branch pushes only when repository variable `SONAR_ENABLED=true`. Configure `SONAR_HOST_URL`, `SONAR_PROJECT_KEY` variables and `SONAR_TOKEN` secret only if a server is reachable from hosted runners. localhost is not reachable. Community Build local analysis is sufficient for the academic report; do not claim PR decoration or mandatory Sonar gate if not configured. Ordinary CI import checks and executed-test guards are independent of Sonar.

References: https://docs.sonarsource.com/sonarqube-community-build/try-out-sonarqube and https://docs.sonarsource.com/sonarqube-community-build/analyzing-source-code/scanners/sonarscanner-for-maven
