# Flink 任务脚本执行接口文档

## 基本信息

| 项目 | 说明 |
|------|------|
| **接口名称** | Script Executor |
| **基础路径** | `/api` |
| **描述** | 用于执行 Flink 作业脚本提交的 API |

---

## 1. 执行脚本接口

**端点**: `POST /api/exec`

**描述**: 执行指定的脚本，使用提供的参数提交 Flink 作业

### 请求参数

**Content-Type**: `application/json`

**请求体 (ScriptExecuteRequest)**:

| 字段名 | 类型 | 必填 | 描述 | 示例值 |
|--------|------|------|------|--------|
| `scriptName` | String | ✅ 是 | 要执行的脚本名称 | `submit-flink-job.sh` |
| `dataModelIds` | String | ✅ 是 | 数据模型 ID 列表（逗号分隔） | `model1,model2,model3` |
| `jobName` | String | 否 | 自定义作业名称（默认使用 dataModelIds） | `my-flink-job` |
| `ys` | String | 否 | 并行度参数（默认: 4） | `4` |
| `ytm` | String | 否 | Task Manager 内存（默认: 650m） | `650m` |
| `yjm` | String | 否 | Job Manager 内存（默认: 600m） | `600m` |
| `yqu` | String | 否 | 队列名称（默认: default） | `default` |

### 请求示例

```json
{
  "scriptName": "submit-flink-job.sh",
  "dataModelIds": "model1,model2,model3",
  "jobName": "my-flink-job",
  "ys": "4",
  "ytm": "650m",
  "yjm": "600m",
  "yqu": "default"
}
```

### curl 示例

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

### 响应参数

**响应体 (ScriptExecuteResponse)**:

| 字段名 | 类型 | 描述 | 示例值 |
|--------|------|------|--------|
| `success` | boolean | 执行是否成功 | `true` |
| `exitCode` | int | 脚本退出码（成功为 0） | `0` |
| `stdout` | String | 脚本标准输出 | `Job submitted successfully` |
| `stderr` | String | 脚本标准错误输出 | `""` |
| `error` | String | 错误信息（仅在失败时有值） | `Script not found` |

### 响应示例

**成功响应 (HTTP 200)**:
```json
{
  "success": true,
  "exitCode": 0,
  "stdout": "Job submitted successfully\nJob ID: abc123",
  "stderr": "",
  "error": null
}
```

**失败响应 (HTTP 500)**:
```json
{
  "success": false,
  "exitCode": 1,
  "stdout": "",
  "stderr": "Error: Script execution failed",
  "error": "Script execution failed"
}
```

**脚本未找到 (HTTP 404)**:
```json
{
  "success": false,
  "exitCode": 0,
  "stdout": "",
  "stderr": "",
  "error": "Script submit-flink-job.sh not found"
}
```

**参数校验失败 (HTTP 400)**:
```json
{
  "success": false,
  "exitCode": 0,
  "stdout": "",
  "stderr": "",
  "error": "scriptName is required"
}
```

---

## 响应状态码

| 状态码 | 描述 |
|--------|------|
| `200` | 脚本执行成功 |
| `400` | 请求参数无效 |
| `404` | 脚本未找到 |
| `500` | 服务器内部错误 |

---

## 日志追踪

接口会在日志中输出详细的请求和响应信息，每个请求都有一个唯一的 requestId 用于追踪：

```
[abcd1234efgh5678] ====== Script Execution Request Started ======
[abcd1234efgh5678] Request Details: scriptName=submit-flink-job.sh, jobName=my-flink-job...
[abcd1234efgh5678] ====== Script Execution Completed Successfully ======
[abcd1234efgh5678] Execution Summary: scriptName=submit-flink-job.sh, exitCode=0, duration=5000ms
```

---

## 服务管理命令

在 `scripts/start.sh` 目录下提供了服务管理脚本：

```bash
# 后台启动服务
./start.sh start

# 停止服务
./start.sh stop

# 重启服务
./start.sh restart

# 查看服务状态
./start.sh status
```

### 环境变量

| 变量名 | 描述 | 默认值 |
|--------|------|--------|
| `PORT` | 服务端口 | `3000` |
| `SCRIPT_DIR` | 脚本目录 | `/opt/scripts` |
| `TIMEOUT` | 执行超时时间（毫秒） | `600000` |
| `LOG_PATH` | 日志路径 | `/var/log/submit-flink-job` |