# global service name
SERVICE                 := evsrestapi

#######################################################################
#                 OVERRIDE THIS TO MATCH YOUR PROJECT                 #
#######################################################################
APP_VERSION             := $(shell echo `grep "^version =" build.gradle | sed 's/version = //'`)
VERSION                 := $(shell echo `grep "^version =" build.gradle | sed 's/version = //; s/.RELEASE//'`)

# Builds should be repeatable, therefore we need a method to reference the git
# sha where a version came from.
GIT_VERSION          	?= $(shell echo `git describe --match=NeVeRmAtCh --always --dirty`)
GIT_COMMIT          	?= $(shell echo `git log | grep -m1 -oE '[^ ]+$'`)
GIT_COMMITTED_AT        ?= $(shell echo `git log -1 --format=%ct`)
GIT_BRANCH				?=
FULL_VERSION            := v$(APP_VERSION)-g$(GIT_VERSION)
DOCKER_TAG              := $(shell grep "^version =" build.gradle | sed 's/version = //; s/"//g; s/.RELEASE//')
DOCKER_IMAGE            ?= $(SERVICE):$(DOCKER_TAG)

ifeq ($(OS),Windows_NT)
DOCKER                  ?= docker.exe
else
DOCKER                  ?= docker
endif

GRADLEW                 ?= ./gradlew

.PHONY: build docker scandocker rundocker scan

# consider also "docker save..." and "docker load..." to avoid registry.
clean:
	$(GRADLEW) clean

# Build the library without tests
# On Windows use: git config core.eol lf
build:
	$(GRADLEW) clean spotlessApply build spotbugsMain spotbugsTest -x test -x zipFile

run: build
	java -Dspring.profiles.active=local -jar build/libs/evsrestapi*.war

# Build the application and image in an isolated Linux/AMD64 Docker build environment.
docker:
	@$(DOCKER) image inspect "$(DOCKER_IMAGE)" > /dev/null 2>&1 && $(DOCKER) rmi -f "$(DOCKER_IMAGE)" || true
	$(DOCKER) build --platform linux/amd64 --no-cache-filter=gradle-build --file Dockerfile --tag "$(DOCKER_IMAGE)" .

# Scan the image: prints HIGH and CRITICAL findings and writes the full HTML report to report-docker.html.
# Fails if HIGH or CRITICAL vulnerabilities are found (.trivyignore applies) or if the scan could not run.
scandocker:
	@/bin/rm -f report-docker.html; \
	trap '/bin/rm -f scan.tar' EXIT; \
	$(DOCKER) save -o scan.tar "$(DOCKER_IMAGE)" || { echo "FAILED: could not export $(DOCKER_IMAGE) - run make docker first"; exit 1; }; \
	trivy image --input scan.tar --scanners vuln --format template -o report-docker.html --template "@config/trivy/html.tpl" || { echo "FAILED: image scan could not run"; exit 1; }; \
	trivy image --input scan.tar --scanners vuln --severity HIGH,CRITICAL --exit-code 2 --format table; rc=$$?; \
	if [ $$rc -eq 2 ]; then echo "FAILED: HIGH or CRITICAL vulnerabilities found - see report-docker.html"; \
	elif [ $$rc -ne 0 ]; then echo "FAILED: image scan could not run"; \
	else echo "PASSED: no HIGH or CRITICAL vulnerabilities found"; fi; \
	exit $$rc

# Run against Jena/Fuseki and OpenSearch services exposed on the Docker host.
# Some env is not represented here which is intended to run locally (e.g. MAIL_*, RECAPTCHA_KEY, CONFIG_BASE_URI
# The container always listens on 8080; it is published on host port 8082 to match local development.
# This runs in the foreground, add -d to run in the background
rundocker:
	$(DOCKER) run --rm --name "$(SERVICE)" -p "8082:8080" \
		--add-host host.docker.internal:host-gateway \
		-e SPRING_PROFILES_ACTIVE=local \
		-e ES_HOST="host.docker.internal" \
		-e ES_PORT="9201" \
		-e ES_SCHEME="http" \
		-e GRAPH_DB_HOST="host.docker.internal" \
		-e GRAPH_DB_PORT="3030" \
		-e GRAPH_DB="NCIT2" \
		"$(DOCKER_IMAGE)"

test:
	$(GRADLEW) spotlessCheck test

# PR checks run without graph/OpenSearch services or loaded terminology data.
unit-test:
	$(GRADLEW) spotlessCheck unitTest

integration-test:
	$(GRADLEW) spotlessCheck :integrationTest

# Preserve the existing migration-branch command names.
test-unit: unit-test

test-integration: integration-test

releasetag:
	git tag -a "${VERSION}-RC-`/bin/date +%Y-%m-%d`" -m "Release ${VERSION}-RC-`/bin/date +%Y-%m-%d`"
	git push origin "${VERSION}-RC-`/bin/date +%Y-%m-%d`"

rmreleasetag:
	git tag -d "${VERSION}-RC-`/bin/date +%Y-%m-%d`"
	git push origin --delete "${VERSION}-RC-`/bin/date +%Y-%m-%d`"

tag:
	git tag -a "v`/bin/date +%Y-%m-%d`-${APP_VERSION}" -m "Release `/bin/date +%Y-%m-%d`"
	git push origin "v`/bin/date +%Y-%m-%d`-${APP_VERSION}"

rmtag:
	git tag -d "v`/bin/date +%Y-%m-%d`-${APP_VERSION}"
	git push origin --delete "v`/bin/date +%Y-%m-%d`-${APP_VERSION}"

version:
	@echo $(APP_VERSION)

library:
	$(GRADLEW) :evsrestapi-core:jar :evsrestapi-core:spotlessCheck

# Report all HIGH and CRITICAL dependency vulnerabilities with installed and fixed versions.
# The complete HTML report is written to report.html. Generated dependency locks are always removed.
scan:
	@set -e; \
	trap 'rm -rf gradle/dependency-locks gradle.lockfile' EXIT; \
	$(GRADLEW) dependencies --write-locks; \
	trivy fs gradle.lockfile --scanners vuln --severity HIGH,CRITICAL --format table; \
	trivy fs gradle.lockfile --scanners vuln --format template -o report.html --template "@config/trivy/html.tpl"
