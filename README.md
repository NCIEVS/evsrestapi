# EVSRESTAPI

Information on the build and deployment process for the EVSRESTAPI project

## Version baseline

These are the versions configured in this checkout, not a statement about deployed servers.

| Component | Version | Source |
| --- | --- | --- |
| EVS REST API / shared core | 2.6.0.RELEASE | `build.gradle` |
| Server and operations Java | 25 | Java toolchains; API runtime image `eclipse-temurin:25-jre-noble` |
| Gradle | 9.3.0 | Wrapper; API build image `gradle:9.3.0-jdk25` |
| Spring Boot | 4.1.1 | API and operations `web/build.gradle` |
| Spring Framework | 7.0.10 | `evsrestapi-core/dependency-versions.gradle` |
| Embedded Tomcat | 11.0.25 | Shared dependency versions |
| HAPI FHIR | 9.0.0 (released) | `hapiFhirVersion` in `build.gradle`; API only |
| HL7 FHIR core / converters | 6.10.3 | HAPI baseline and explicit converter dependency |
| Jackson | 2.21.8 and 3.1.8 | Shared dependency versions; EVS models use Jackson 2, HAPI uses Jackson 3 |
| SpringDoc | 3.0.1 | `build.gradle` |
| Spring Data OpenSearch | 3.1.4 (Spring Data 2026.0 line) | Shared dependency versions; compatible with Boot 4.1 |
| Local OpenSearch server | 1.3.20 | [OpenSearch setup](OPENSEARCH.md); temporary compatibility interceptor, distinct from the Java client version |
| Local Jena/Fuseki | 5.3.0 on Java 25 | Operations `docker/fuseki/Dockerfile`; separate service runtime |

The build files are authoritative. Shared Spring/Jackson and library versions are maintained in
`evsrestapi-core/dependency-versions.gradle` and consumed by both the API and operations.
The client SDK builds and tests on Java 25 while producing Java 17-compatible output.

## Data loading has moved to evsrestapi-operations

Indexing and other data-management scripts now live in
[evsrestapi-operations](https://github.com/NCIEVS/evsrestapi-operations).
Run reindexing, data loading, resets, and sampling there; see its
[migration guide](https://github.com/NCIEVS/evsrestapi-operations/blob/develop/docs/switching-from-evsrestapi.md).

Shared model and data-access code is in the `evsrestapi-core` subproject.
`make library` builds it as a plain JAR in `evsrestapi-core/build/libs`. The operations
loader compiles core from this checkout, so rebuild the loader after changing core.

## Prerequisites

Native server installations must select a Java 25 JDK through `JAVA_HOME` in the shared
`config/setenv.sh`. The launcher defaults to `/usr/local/jdk25` if `JAVA_HOME` is unset;
change the configuration to match the installed location. Updating this checkout does not
replace an already-installed service or install a JDK on deployment servers.

* Install Docker and ensure it is configured to allow (Docker -> Settings -> Resources)
  * **NOTE**: For Macs, you may want to adjust the CPU & memory settings.
* Before cloning the repo, make sure that the command `git config core.autocrlf` returns `false`. Change it to `false` using `git config --global core.autocrlf false` if necessary
* Clone the project - [https://github.com/NCIEVS/evsrestapi](https://github.com/NCIEVS/evsrestapi)
* Create a local data directory and set a `$dir` variable in your terminal. This `$dir` variable will be referenced multiple times in upcoming steps.
  * Bash (Git Bash / WSL): `export dir="/c/Users/carlsenbr/eclipse-workspace/data"`
  * Windows CMD: `set dir=C:\Users\carlsenbr\eclipse-workspace\data`
* Execute `mkdir -p $dir/opensearch/data`
- Set `$OS_DIR` to this directory for the commands in `OPENSEARCH.md`.
  * Bash: `export OS_DIR="$dir/opensearch/data"`
  * Windows CMD: `set OS_DIR=%dir%\\opensearch\\data`

## Steps for Loading NCI Thesaurus Data and Indexes Locally

Use [evsrestapi-operations](https://github.com/NCIEVS/evsrestapi-operations#loading-test-data-locally)
to obtain and load test data. The local Jena/Fuseki image and its setup are in evsrestapi-operations
([docs/jena-fuseki.md](https://github.com/NCIEVS/evsrestapi-operations/blob/develop/docs/jena-fuseki.md));
OpenSearch setup is in [OPENSEARCH.md](OPENSEARCH.md).

## Steps for Building and Running EVSRESTAPI locally

Form email tests mock captcha and use local form fixtures. They mock SMTP delivery when mail
credentials are missing or placeholders, or `TEST_EMAIL_DISABLED=true`; the test log identifies
the selected mode. With configured credentials and delivery enabled, they send real email.
To force mocked delivery for a test run, use `TEST_EMAIL_DISABLED=true make test` in Bash.

* Launch Jena/fuseki and Opensearch (as described above)
  * If loaded properly, the loaded artifacts should be persistent and you can take down and restart the docker processes and the data will still be there.
  * NOTE: both services must be loaded and running for the application tests to run properly
* Configure application
  * see `src/main/resources/application-local.yml` file for local setup (these settings should be suitable for local deployment)
* Build the application (MUST DO BEFORE RUNNING if using "external tools configuration")
  * make clean build
  * Executable war file present in build/libs

### Test suites

* `make test` runs the full normal suite locally, including integration tests. It requires the prepared graph and OpenSearch test data. Performance tests remain separate.
* `make unit-test` runs self-contained tests with bundled fixtures, mocks, temporary files, and in-process HTTP servers. No external graph service, OpenSearch instance, or UnitTestData download is required. Form email delivery is always mocked in this task.
* `make integration-test` runs the remaining normal tests against the prepared external services and data. Use `TEST_EMAIL_DISABLED=true make integration-test` to force mocked form email delivery.
* GitHub Actions currently runs `make unit-test` while the full integration environment is not provisioned on runners.

`make test-unit` and `make test-integration` remain aliases for `make unit-test` and
`make integration-test`. CI also runs `:evsrestapi-core:check` for the shared library.
For selected terminology checks, use `./gradlew :integrationTest --tests '*SampleTest'`.

The shared `selfContainedTestPatterns` selection in `build.gradle` defines the split. Add new self-contained test classes there unless they already match a listed package or naming pattern. Tests outside that selection run through `integrationTest` and remain included in `make test`. Reports are written to `build/reports/tests/unitTest`, `build/reports/tests/integrationTest`, or `build/reports/tests/test`, respectively.

Mapping and FHIR ConceptMap tests expect the final `UnitTestData/mappings2` fixture set:
`ICD10_to_MedDRA_Mapping` is July2021 and `MA_to_NCIt_Mapping` is absent. Operations
`devreset.sh` loads these fixtures last. Reindexing mappings with the normal operations
metadata can replace the fixture versions and requires preparing the test fixtures again.

### Run application in Eclipse
* Click "Run" -> "Run Configurations"
* Create a new "Java Application" configuration and name it "evsrestapi - local"
* Set the "Project" to the `evsrestapi` project
* Set the "Main Class" to `gov.nih.nci.evs.api.Application`
* In the "Arguments" tab, add to "VM Arguments" the value `-Dspring.profiles.active=local`
* In the Environment variables add the email credentials and settings for testing:
  * e.g. `MAIL_AUTH=true;MAIL_USER=<testUserEmail@domain.com>;MAIL_TLS=true;MAIL_PASSWORD=#########;RECAPTCHA_KEY=########;RECAPTCHA_SECRET=########`
* Test that it's up by looking for swagger docs: [http://localhost:8082/swagger-ui/index.html#/](http://localhost:8082/swagger-ui/index.html#/)

### Run application in IntelliJ
* Click "Run" -> "Edit Configurations"
* Create a new "Spring Boot" configuration and name it "evsrestapi - local"
* Set the "Project" to the `evsrestapi-main` project
* Set the "Main Class" to `gov.nih.nci.evs.api.Application`
* Click on "Modify options" and select "Add VM options" & "Environment Variables"
* In the "VM options" text box, add the value `-Dspring.profiles.active=local`
* In the Environment variables add the email credentials and settings for testing:
  * e.g. `MAIL_AUTH=true;MAIL_USER=<testUserEmail@domain.com>;MAIL_TLS=true;MAIL_PASSWORD=<#########>;RECAPTCHA_KEY=########;RECAPTCHA_SECRET=########`
* Test that it's up by looking for swagger docs: [http://localhost:8082/swagger-ui/index.html#/](http://localhost:8082/swagger-ui/index.html#/)

### Run application from command line
* Run with `java -Xmx4096m -Dspring.profiles.active=local -jar build/libs/evsrestapi*.war`

### Build, scan, and run the docker image

* `make docker` builds the WAR inside a Linux/AMD64 Docker build stage and creates `evsrestapi:<version>` without using a local Gradle installation.
* The image starts the executable server WAR. Loader and reindex executables are built in [evsrestapi-operations](https://github.com/NCIEVS/evsrestapi-operations).
* `make scandocker` prints HIGH/CRITICAL image findings, writes `report-docker.html`, and exits non-zero if any HIGH/CRITICAL findings remain or the scan cannot run. `make scan` prints HIGH/CRITICAL dependency findings and writes `report.html`. GitHub Actions enforces HIGH/CRITICAL findings in CI.
* `make rundocker` runs the image in the foreground with the `local` Spring profile. The container always listens on port 8080; it is published on host port 8082 to match local development.
* It assumes Jena/Fuseki (port 3030, `NCIT2`) and OpenSearch (port 9201) are already running on the Docker host and reaches them via `host.docker.internal` (the host-gateway mapping is added so this also works on Linux).
* Other settings intended for local runs (e.g. `MAIL_*`, `RECAPTCHA_KEY`, `CONFIG_BASE_URI`, `NCI_EVS_ADMIN_KEY`) are not passed by `make rundocker`; add `-e NAME=value` to the `docker run` command when needed.

For different ports, backend settings, or credentials, use a direct `docker run`
with the equivalent profile and service configuration. Non-sensitive values can
be supplied with `-e`.

#### Container credentials

Create the ignored `.docker-secrets` directory and store each secret in a file
named for its setting, such as `NCI_EVS_ADMIN_KEY`, `MAIL_USER`, `MAIL_PASSWORD`, or
`RECAPTCHA_SECRET`. Write values without a trailing newline and grant read access
to the container's `evsapi` user. Mount the directory read-only and import it as a
[Spring configuration tree](https://docs.spring.io/spring-boot/reference/features/external-config.html#features.external-config.files.configtree).
For example, after creating the secret files and building image `evsrestapi:2.6.0`:

```bash
docker run --rm --name evsrestapi -p 8082:8080 \
  --add-host host.docker.internal:host-gateway \
  -e SPRING_PROFILES_ACTIVE=local \
  -e ES_HOST=host.docker.internal -e "ES_PORT=${ES_PORT:-9201}" \
  -e "ES_SCHEME=${ES_SCHEME:-http}" \
  -e GRAPH_DB_HOST=host.docker.internal \
  -e "GRAPH_DB_PORT=${GRAPH_DB_PORT:-3030}" -e "GRAPH_DB=${GRAPH_DB:-NCIT2}" \
  --mount "type=bind,src=$(pwd)/.docker-secrets,dst=/run/secrets,readonly" \
  -e 'SPRING_CONFIG_IMPORT=optional:configtree:/run/secrets/' \
  evsrestapi:2.6.0
```

Pass other applicable settings, such as `MAIL_HOST`, `MAIL_PORT`, and
`RECAPTCHA_KEY`, with additional `-e` options. Secret values supplied through files
are not included in the container environment shown by `docker inspect`;
Docker daemon administrators can still access the running container.
