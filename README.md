# Config Client Test Application

A minimal Spring Boot application to debug Spring Cloud Config Server label resolution issues.

## Purpose

This app tests whether the Config Server properly handles requests without an explicit label (Git branch), which is the suspected issue with java-buildpack 4.77.

## Quick Start

### 1. Build the Application

```bash
cd ~/work/genesis-community/java-app
./mvnw clean package -DskipTests
```

Or if Maven wrapper doesn't exist:
```bash
mvn clean package -DskipTests
```

### 2. Update manifest.yml

Edit `manifest.yml` and change the service name to your config server:
```yaml
services:
- your-config-server-service-name
```

### 3. Deploy to Cloud Foundry

```bash
cf push
```

### 4. Check the Logs

```bash
# View startup logs (look for config fetching)
cf logs config-client-test --recent

# Filter for label-related messages
cf logs config-client-test --recent | grep -iE "(label|branch|config|fetching)"
```

### 5. Test the Endpoints

```bash
# Get the app URL
APP_URL=$(cf app config-client-test | grep routes | awk '{print $2}')

# Check config status
curl https://$APP_URL/

# Get detailed config info
curl https://$APP_URL/config

# Check which label/branch was used
curl https://$APP_URL/debug/label
```

---

## Testing Strategy

### Test 1: Without Explicit Label (Default Behavior)

This tests what happens when no label is specified - the suspected problem case.

```bash
# Deploy without SPRING_CLOUD_CONFIG_LABEL set
cf push

# Check logs for errors
cf logs config-client-test --recent | grep -iE "(error|fail|401|404|label)"

# Check if config was fetched
curl https://$APP_URL/
```

**Expected Result with 4.76:** App starts, config is fetched from default branch
**Expected Result with 4.77 (if broken):** App fails or config is empty

### Test 2: With Explicit Label (Workaround)

This tests the workaround - explicitly setting the label.

```bash
# Set the label explicitly
cf set-env config-client-test SPRING_CLOUD_CONFIG_LABEL master
cf restage config-client-test

# Check logs
cf logs config-client-test --recent | grep -iE "(label|branch|config)"

# Verify config was fetched
curl https://$APP_URL/debug/label
```

**Expected Result:** App starts successfully, config is fetched from specified branch

### Test 3: Compare Buildpack Versions

```bash
# Test with buildpack 4.76
cf update-buildpack java_buildpack_system --disable
cf restage config-client-test
cf logs config-client-test --recent > logs-476.txt

# Test with buildpack 4.77
cf update-buildpack java_buildpack_system --enable
cf restage config-client-test
cf logs config-client-test --recent > logs-477.txt

# Compare
diff logs-476.txt logs-477.txt
```

---

## Endpoints

| Endpoint | Description |
|----------|-------------|
| `GET /` | Basic status and config message |
| `GET /config` | Detailed config server settings |
| `GET /debug/label` | Shows label info and detected branch |
| `GET /health` | Health check |
| `GET /actuator/env` | Full environment (if enabled) |

---

## Expected Log Output

### Successful Config Fetch
```
INFO  ConfigClientTestApplication - CONFIG FROM SERVER - message: MASTER Success
DEBUG ConfigServicePropertySourceLocator - Fetching config from server at : https://config-server...
DEBUG ConfigServicePropertySourceLocator - Located environment: name=testapp, profiles=[default], label=master
```

### Failed Config Fetch (The Problem)
```
WARN  ConfigClientTestApplication - WARNING: 'message' property NOT FOUND in config!
ERROR ConfigServicePropertySourceLocator - Could not locate PropertySource
WARN  ... - Could not locate config server: 401 Unauthorized
```

---

## Config Server Git Repository Setup

Your config Git repo should have these files:

```
config-repo/
├── testapp.properties           # Default config
├── testapp-default.properties   # Profile-specific config
└── (on each branch: master, main, custom-branch)
```

Content for `testapp-default.properties` on each branch:
```properties
# On master branch:
message=MASTER Success

# On main branch:
message=MAIN Success

# On custom-branch:
message=CUSTOM-BRANCH Success
```

---

## Troubleshooting

### No config received
1. Check if config server service is bound: `cf services`
2. Check VCAP_SERVICES: `cf env config-client-test`
3. Check config server logs: `cf logs <config-server-app> --recent`

### 401 Unauthorized
1. OAuth token might have expired
2. Service binding might be incorrect
3. Config server might require explicit label

### Connection refused
1. Config server might not be running
2. Network policy might be blocking access

---

## Key Files

| File | Purpose |
|------|---------|
| `pom.xml` | Maven dependencies (Spring Cloud Config Client) |
| `bootstrap.yml` | Config client settings (loaded first) |
| `application.yml` | Application settings + verbose logging |
| `manifest.yml` | CF deployment config |
| `ConfigClientTestApplication.java` | Main class + startup logging |
| `ConfigInfoController.java` | REST endpoints to check config |
