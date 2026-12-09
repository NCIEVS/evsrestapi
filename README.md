# EVSRESTAPI

Information on the build and deployment process for the EVSRESTAPI project

## Version baseline

These are the versions configured on EVSRESTAPI-742, not a statement about deployed servers.
This branch retains its loader scripts and local Fuseki image; the shared-core/operations
move on EVSRESTAPI-731 is separate.

| Component | Version | Source |
| --- | --- | --- |
| EVS REST API | 2.6.0.RELEASE | `build.gradle` |
| Java | 25 | Toolchain; API image `eclipse-temurin:25-jre-noble` |
| Gradle | 9.3.0 | Wrapper; build image `gradle:9.3.0-jdk25` |
| Spring Boot / Framework | 4.1.1 / 7.0.10 | `build.gradle` |
| Embedded Tomcat | 11.0.25 | Boot BOM override in `build.gradle` |
| HAPI FHIR / HL7 converters | 9.0.0 (released) / 6.10.3 | `build.gradle` |
| Jackson | 2.21.8 and 3.1.8 | Separate BOM overrides; application models still use Jackson 2 |
| SpringDoc | 3.0.1 | `build.gradle` |
| Spring Data OpenSearch | 3.1.4 (Spring Data 2026.0 line) | `build.gradle`; distinct from server version |
| OpenSearch deployment / local target | 1.3.20 with temporary timeout-parameter compatibility | [OpenSearch setup](OPENSEARCH.md); rewrite is always registered |
| Local Jena/Fuseki | 5.3.0 on Java 25 | [Fuseki setup](JENA.md) and `docker/fuseki/Dockerfile` |

The build files are authoritative. The client SDK has its own build and output targets;
they do not determine the server's Java requirement.

## Prerequisites

Native server installations must select Java 25 through `JAVA_HOME` in `config/setenv.sh`.
The launcher defaults to `/usr/local/jdk25`; configure the actual installation path before
starting the service. Updating this checkout does not install a JDK or replace an installed service.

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
* Download the "Unit Test Data" folder from <https://drive.google.com/drive/u/1/folders/11RcXLTsbOZ34_7ofKdVxLKHp_8aJGgTI>.  Unpack it to your `$dir` folder (so that `$dir/UnitTestData` exists)
  * run `prep.sh`

## Steps for Loading NCI Thesaurus Data and Indexes Locally

* Launch Graph DB and load NCI Thesaurus data - (see [Jena/Fuseki Resources](JENA.md))
* Launch Opensearch docker container - (see [Opensearch Resources](OPENSEARCH.md))

* Make sure to set at least the following environment variables
  * ES_SCHEME=http
  * ES_HOST=localhost
  * ES_PORT=9201
  * GRAPH_DB_HOST=localhost
  * GRAPH_DB_PORT=5820
  * GRAPH_DB=NCIT2
  * GRAPH_DB_USERNAME=admin
  * GRAPH_DB_PASSWORD=admin
  * CONFIG_BASE_URI=https://raw.githubusercontent.com/NCIEVS/evsrestapi-operations/develop/config/metadata
  * MAIL_USERNAME=<YOUR_WORK_EMAIL>
  * MAIL_PASSWORD=<YOUR_GMAIL_APP_PASSWORD>
  * MAIL_AUTH=true
  * MAIL_TLS=true
  * RECAPTCHA_KEY=<SITE_KEY_FROM_RECAPTCHA>
  * RECAPTCHA_SECRET=<SECRET_KEY_FROM_RECAPTCHA>

* Load the UnitTestData set by running `prep.sh`
  * Make sure that you can run all programs in `bash`, especially if on Mac which defaults to `zsh`

      ```
      cd evsrestapi
      make devreset
      tail -f log
    ```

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

The shared `selfContainedTestPatterns` selection in `build.gradle` defines the split. Add new self-contained test classes there unless they already match a listed package or naming pattern. Tests outside that selection run through `integrationTest` and remain included in `make test`. Reports are written to `build/reports/tests/unitTest`, `build/reports/tests/integrationTest`, or `build/reports/tests/test`, respectively.

### Run application in Eclipse
* Click "Run" -> "Run Configurations"
* Create a new "Java Application" configuration and name it "evsrestapi - local"
* Set the "Project" to the `evsrestapi` project
* Set the "Main Class" to `gov.nih.nci.evs.api.Application`
* In the "Arguments" tab, add to "VM Arguments" the value `-Dspring.profiles.active=local`
* In the Environment variables add the email credentials and settings for testing:
  * e.g. `AUTH=true;MAIL_USER=<testUserEmail@domain.com>;TLS=true;MAIL_PASSWORD=#########;RECAPTCHA_KEY=########;RECAPTCHA_SECRET=########`
* Test that it's up by looking for swagger docs: [http://localhost:8082/swagger-ui/index.html#/](http://localhost:8082/swagger-ui/index.html#/)

### Run application in IntelliJ
* Click "Run" -> "Edit Configurations"
* Create a new "Spring Boot" configuration and name it "evsrestapi - local"
* Set the "Project" to the `evsrestapi-main` project
* Set the "Main Class" to `gov.nih.nci.evs.api.Application`
* Click on "Modify options" and select "Add VM options" & "Environment Variables"
* In the "VM options" text box, add the value `-Dspring.profiles.active=local`
* In the Environment variables add the email credentials and settings for testing:
  * e.g. `AUTH=true;MAIL_USER=<testUserEmail@domain.com>;TLS=true;MAIL_PASSWORD=<#########>;RECAPTCHA_KEY:########;RECAPTCHA_SECRET=########`
* Test that it's up by looking for swagger docs: [http://localhost:8082/swagger-ui/index.html#/](http://localhost:8082/swagger-ui/index.html#/)

### Run application from command line
* Run with `java -Xmx4096 -Dspring.profiles.active=local -jar build/libs/evsrestapi*.jar`
* Test that it's up by looking for swagger docs: [http://localhost:8082/swagger-ui/index.html#/](http://localhost:8082/swagger-ui/index.html#/)


### Build, scan, and run the docker image

* `make docker` builds the WAR inside a Linux/AMD64 Docker build stage and creates `evsrestapi:<version>` without using a local Gradle installation.
* The image starts the executable WAR, which runs the REST API entry point; the executable JAR is reserved for loader and reindex operations.
* `make scandocker` prints HIGH/CRITICAL image findings, writes `report-docker.html`, and exits non-zero if any HIGH/CRITICAL findings remain or the scan cannot run. `make scan` prints HIGH/CRITICAL dependency findings and writes `report.html`. GitHub Actions enforces HIGH/CRITICAL findings in CI.
* `make rundocker` runs the image in the foreground with the `local` Spring profile. The container always listens on port 8080; it is published on host port 8082 to match local development.
* It assumes Jena/Fuseki (port 3030, `NCIT2`) and OpenSearch (port 9201) are already running on the Docker host and reaches them via `host.docker.internal` (the host-gateway mapping is added so this also works on Linux).
* Other settings intended for local runs (e.g. `MAIL_*`, `RECAPTCHA_KEY`, `CONFIG_BASE_URI`, `NCI_EVS_ADMIN_KEY`) are not passed by `make rundocker`; add `-e NAME=value` to the `docker run` command when needed.
