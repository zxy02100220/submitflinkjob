# Flink Job Submission Service (Java Spring Boot)

A REST API service for executing shell scripts on the server, designed for submitting Flink jobs to YARN cluster.

## Requirements

- JDK 1.8 or higher
- Maven 3.6+

## Quick Start

### Build

```bash
cd SubmitFlinkJob-java
mvn clean package
```

### Run

```bash
# Development mode
mvn spring-boot:run

# Production mode
java -jar target/submitflinkjob-1.0.0.jar
```

## Deployment

For production deployment instructions, see [DEPLOYMENT.md](DEPLOYMENT.md).

### Topics covered in DEPLOYMENT.md:

- Environment requirements and prerequisites
- Directory structure and file locations
- Configuration files explanation
- Step-by-step deployment guide
- Service management commands
- Log management and rotation
- Health check endpoints
- Common issues and troubleshooting
- Production deployment checklist

## Service Management

The service can be managed using the provided start script:

```bash
# Start service (background)
./scripts/start.sh start

# Stop service
./scripts/start.sh stop

# Restart service
./scripts/start.sh restart

# Check service status
./scripts/start.sh status
```

## API Endpoint

### POST /api/exec

Execute a shell script with placeholder replacement to submit Flink jobs.

#### Request Body

| Parameter | Type | Required | Description | Default |
|-----------|------|----------|-------------|---------|
| scriptName | String | Yes | Script filename to execute | - |
| dataModelIds | String | Yes | Data model IDs (comma separated) | - |
| jobName | String | No | Custom job name (defaults to dataModelIds) | dataModelIds |
| ys | String | No | YARN container count (parallelism) | 4 |
| ytm | String | No | YARN TaskManager memory | 650m |
| yjm | String | No | YARN JobManager memory | 600m |
| yqu | String | No | YARN queue name | default |

#### Request Example

```json
{
  "scriptName": "submit-flink-job.sh",
  "dataModelIds": "f5654ff9121440929affed70636e997e",
  "jobName": "my-flink-job",
  "ys": "4",
  "ytm": "650m",
  "yjm": "600m",
  "yqu": "default"
}
```

#### curl Example

```bash
curl -X POST http://localhost:3000/api/exec \
  -H "Content-Type: application/json" \
  -d '{
    "scriptName": "submit-flink-job.sh",
    "dataModelIds": "f5654ff9121440929affed70636e997e",
    "ys": "4",
    "ytm": "650m",
    "yjm": "600m",
    "yqu": "default"
  }'
```

#### Response Body

| Field | Type | Description |
|-------|------|-------------|
| success | boolean | Whether execution was successful |
| exitCode | int | Script exit code (0 = success) |
| stdout | String | Standard output from the script |
| stderr | String | Standard error output from the script |
| error | String | Error message (only set on failure) |

#### Response Example

**Success (HTTP 200)**:
```json
{
  "success": true,
  "exitCode": 0,
  "stdout": "Job submitted successfully",
  "stderr": ""
}
```

**Failure (HTTP 500)**:
```json
{
  "success": false,
  "exitCode": 1,
  "stdout": "",
  "stderr": "Error: Script execution failed",
  "error": "Script execution failed"
}
```

**Script Not Found (HTTP 404)**:
```json
{
  "success": false,
  "exitCode": 0,
  "stdout": "",
  "stderr": "",
  "error": "Script submit-flink-job.sh not found"
}
```

**Validation Error (HTTP 400)**:
```json
{
  "success": false,
  "exitCode": 0,
  "stdout": "",
  "stderr": "",
  "error": "scriptName is required"
}
```

#### Response Status Codes

| Status | Description |
|--------|-------------|
| 200 | Script executed successfully |
| 400 | Invalid request parameters |
| 404 | Script not found |
| 500 | Internal server error |

## Configuration

Environment variables:

| Variable | Description | Default |
|----------|-------------|---------|
| PORT | Server port | 3000 |
| SCRIPT_DIR | Script directory | ./scripts |
| TIMEOUT | Execution timeout (ms) | 300000 (5 minutes) |
| LOG_PATH | Log file path | /var/log/submit-flink-job |

## Project Structure

```
SubmitFlinkJob-java/
├── src/main/java/com/example/submitflinkjob/
│   ├── Application.java          # Main entry
│   ├── controller/
│   │   └── ScriptExecutorController.java
│   ├── service/
│   │   └── ScriptExecutorService.java
│   ├── config/
│   │   └── ScriptExecutorConfig.java
│   └── dto/
│       ├── ScriptExecuteRequest.java
│       └── ScriptExecuteResponse.java
├── src/main/resources/
│   └── application.yml
├── scripts/
│   ├── start.sh                  # Service management script
│   ├── submit-flink-job.sh        # Flink job submission script
│   └── API.md                     # Detailed API documentation
├── DEPLOYMENT.md                  # Production deployment guide
└── pom.xml
```

## License

ISC