# Flink Job Submission Service - 生产部署指南

## 目录

- [环境要求](#环境要求)
- [目录结构](#目录结构)
- [配置文件说明](#配置文件说明)
- [生产环境部署步骤](#生产环境部署步骤)
- [服务管理](#服务管理)
- [日志管理](#日志管理)
- [健康检查](#健康检查)
- [常见问题](#常见问题)

---

## 环境要求

| 组件 | 版本要求 | 说明 |
|------|----------|------|
| JDK | 1.8+ | 推荐使用 Cloudera 版本的 JDK |
| Maven | 3.6+ | 用于构建项目 |
| Linux | CentOS 7+ / RHEL 7+ | 脚本仅支持 Linux 环境 |

### JDK 安装路径

生产环境使用 Cloudera JDK：
```
/usr/java/jdk1.8.0_181-cloudera/bin/java
```

---

## 目录结构

```
/opt/app/
├── submitflinkjob-1.0.0.jar    # 应用程序 JAR 包
├── scripts/                     # Flink 作业脚本目录
│   ├── submit-flink-job.sh     # Flink 作业提交脚本
│   └── submit-flink-job copy.sh
├── logs/                        # 应用日志目录
└── application.log              # 应用日志文件

/var/run/
└── submit-flink-job.pid        # 进程 PID 文件

/var/log/submit-flink-job/
└── application.log              # 日志文件（可配置）
```

---

## 配置文件说明

### application.yml

Spring Boot 应用配置文件（[src/main/resources/application.yml](file:///d:/work/code/SubmitFlinkJob-java/src/main/resources/application.yml)）：

```yaml
server:
  port: ${PORT:3000}              # 服务端口

script:
  script-dir: ${SCRIPT_DIR:./scripts}  # 脚本目录
  timeout: ${TIMEOUT:300000}      # 脚本执行超时时间（毫秒）
  default-params:
    ys: "1"                       # 默认并行度
    ytm: "1024m"                  # 默认 TaskManager 内存
    yjm: "512m"                   # 默认 JobManager 内存
    yqu: "root.default"           # 默认 YARN 队列

logging:
  config: classpath:logback-spring.xml
  file.path: ${LOG_PATH:./logs}   # 日志路径
```

### 环境变量

| 变量名 | 默认值 | 说明 |
|--------|--------|------|
| `PORT` | 3000 | 服务监听端口 |
| `SCRIPT_DIR` | /opt/app/scripts | Flink 脚本存放目录 |
| `TIMEOUT` | 300000 | 脚本执行超时时间（毫秒） |
| `LOG_PATH` | /opt/app/logs | 日志输出目录 |

### start.sh

服务启动管理脚本（[scripts/start.sh](file:///d:/work/code/SubmitFlinkJob-java/scripts/start.sh)）：

```bash
# 关键配置
APP_NAME="submit-flink-job"
JAR_FILE="submitflinkjob-1.0.0.jar"
PID_FILE="/var/run/${APP_NAME}.pid"
LOG_FILE="${LOG_PATH}/application.log"

# Java 路径（生产环境使用 Cloudera JDK）
JAVA_BIN="/usr/java/jdk1.8.0_181-cloudera/bin/java"
```

---

## 生产环境部署步骤

### 1. 构建项目

```bash
# 在有 Maven 环境的机器上执行构建
cd SubmitFlinkJob-java
mvn clean package -DskipTests
```

构建成功后，JAR 包位于：`target/submitflinkjob-1.0.0.jar`

### 2. 准备部署环境

```bash
# 创建应用目录
mkdir -p /opt/app
mkdir -p /opt/app/scripts
mkdir -p /var/log/submit-flink-job

# 复制 JAR 包
cp target/submitflinkjob-1.0.0.jar /opt/app/

# 复制脚本文件
cp scripts/submit-flink-job.sh /opt/app/scripts/

# 复制启动脚本
cp scripts/start.sh /opt/app/
chmod +x /opt/app/start.sh
```

### 3. 配置环境变量

创建 `/etc/profile.d/submit-flink-job.sh`：

```bash
export PORT=3000
export SCRIPT_DIR=/opt/app/scripts
export TIMEOUT=600000
export LOG_PATH=/var/log/submit-flink-job
```

然后执行：
```bash
source /etc/profile.d/submit-flink-job.sh
```

### 4. 验证部署

```bash
# 检查文件是否存在
ls -la /opt/app/submitflinkjob-1.0.0.jar
ls -la /opt/app/scripts/submit-flink-job.sh
ls -la /opt/app/start.sh

# 检查 JDK 路径
/usr/java/jdk1.8.0_181-cloudera/bin/java -version
```

### 5. 启动服务

```bash
cd /opt/app
./start.sh start
```

### 6. 验证服务运行

```bash
# 检查服务状态
./start.sh status

# 检查端口监听
netstat -tlnp | grep 3000

# 检查进程
ps -ef | grep submitflinkjob

# 测试 API
curl -X POST http://localhost:3000/api/exec \
  -H "Content-Type: application/json" \
  -d '{
    "scriptName": "submit-flink-job.sh",
    "dataModelIds": "test-model-id"
  }'
```

---

## 服务管理

### 基本命令

```bash
# 启动服务（后台运行）
./start.sh start

# 停止服务（优雅停止，等待最多 30 秒）
./start.sh stop

# 重启服务
./start.sh restart

# 查看服务状态
./start.sh status

# 查看帮助
./start.sh
```

### 启动参数传递

```bash
# 启动时传递额外参数
./start.sh start --spring.profiles.active=prod
```

### 环境变量启动

```bash
# 使用自定义端口启动
PORT=8080 ./start.sh start

# 使用自定义脚本目录
SCRIPT_DIR=/data/scripts ./start.sh start

# 使用自定义超时时间（10 分钟）
TIMEOUT=600000 ./start.sh start

# 使用自定义日志路径
LOG_PATH=/data/logs ./start.sh start
```

---

## 日志管理

### 日志位置

| 类型 | 路径 |
|------|------|
| 应用日志 | `/var/log/submit-flink-job/application.log` |
| PID 文件 | `/var/run/submit-flink-job.pid` |

### 日志轮转

建议配置 logrotate 进行日志轮转。创建 `/etc/logrotate.d/submit-flink-job`：

```
/var/log/submit-flink-job/*.log {
    daily
    rotate 30
    missingok
    notifempty
    compress
    delaycompress
    create 0644 root root
    postrotate
        kill -USR1 $(cat /var/run/submit-flink-job.pid 2>/dev/null) 2>/dev/null || true
    endscript
}
```

### 查看日志

```bash
# 实时查看日志
tail -f /var/log/submit-flink-job/application.log

# 查看最后 100 行
tail -n 100 /var/log/submit-flink-job/application.log

# 搜索错误信息
grep -i error /var/log/submit-flink-job/application.log

# 搜索特定请求
grep "requestId" /var/log/submit-flink-job/application.log
```

---

## 健康检查

### HTTP 健康检查

```bash
# 检查服务是否响应
curl -s -o /dev/null -w "%{http_code}" http://localhost:3000/api/exec -X POST -H "Content-Type: application/json" -d '{"scriptName":"test.sh","dataModelIds":"test"}'

# 返回 200 或 500 表示服务正常（脚本执行失败返回 500 但服务正常）
```

### 进程健康检查

```bash
# 检查进程是否存在
ps -ef | grep submitflinkjob | grep -v grep

# 检查 PID 文件是否存在且进程存活
test -f /var/run/submit-flink-job.pid && ps -p $(cat /var/run/submit-flink-job.pid) > /dev/null
```

### 端口检查

```bash
# 检查端口是否监听
netstat -tlnp | grep :3000

# 或使用 ss
ss -tlnp | grep :3000
```

---

## 常见问题

### 1. 启动失败：JAR 文件不存在

**问题**：`ERROR: JAR 文件 submitflinkjob-1.0.0.jar 不存在！`

**解决**：
```bash
# 确认 JAR 文件位置
ls -la /opt/app/submitflinkjob-1.0.0.jar

# 如果在其他位置，复制到 /opt/app 或修改 start.sh 中的 JAR_FILE 路径
```

### 2. 启动失败：端口已被占用

**问题**：服务无法启动，提示端口被占用

**解决**：
```bash
# 查看占用端口的进程
netstat -tlnp | grep 3000

# 停止占用进程或更改 PORT 环境变量
PORT=3001 ./start.sh start
```

### 3. 启动失败：脚本目录不存在

**问题**：`ERROR: 脚本目录 /opt/app/scripts 不存在！`

**解决**：
```bash
# 创建目录
mkdir -p /opt/app/scripts

# 确认 SCRIPT_DIR 环境变量
echo $SCRIPT_DIR
```

### 4. 脚本执行超时

**问题**：API 返回超时错误

**解决**：
```bash
# 增加超时时间
TIMEOUT=600000 ./start.sh start

# 或修改 application.yml 中的默认超时时间
```

### 5. 服务无法停止

**问题**：`stop` 命令无法停止服务

**解决**：
```bash
# 手动强制停止
kill -9 $(cat /var/run/submit-flink-job.pid)
rm -f /var/run/submit-flink-job.pid

# 检查是否有残留进程
ps -ef | grep submitflinkjob
```

### 6. 日志文件权限问题

**问题**：无法写入日志文件

**解决**：
```bash
# 检查日志目录权限
ls -la /var/log/submit-flink-job/

# 创建日志目录（如果不存在）
mkdir -p /var/log/submit-flink-job
chmod 755 /var/log/submit-flink-job
```

### 7. JDK 路径错误

**问题**：`nohup: can't execute 'java': No such file or directory`

**解决**：
```bash
# 检查 JDK 安装路径
ls -la /usr/java/jdk1.8.0_181-cloudera/bin/java

# 如果路径不同，修改 start.sh 中的 JAVA_BIN 变量
```

---

## 生产环境检查清单

部署前请确认以下项目：

- [ ] JDK 1.8 已安装且路径正确
- [ ] JAR 包已放置在 `/opt/app/` 目录
- [ ] Flink 脚本已放置在 `/opt/app/scripts/` 目录
- [ ] 日志目录已创建且权限正确
- [ ] PID 文件目录 `/var/run/` 存在且可写
- [ ] 端口 3000 未被占用（或已配置其他端口）
- [ ] 防火墙已开放相应端口
- [ ] 服务启动脚本有执行权限
- [ ] 已配置 logrotate 进行日志轮转
- [ ] 已配置监控告警（可选）

---

## 相关文件

- [README.md](file:///d:/work/code/SubmitFlinkJob-java/README.md) - 项目主文档
- [API.md](file:///d:/work/code/SubmitFlinkJob-java/scripts/API.md) - API 接口文档
- [start.sh](file:///d:/work/code/SubmitFlinkJob-java/scripts/start.sh) - 服务管理脚本
- [application.yml](file:///d:/work/code/SubmitFlinkJob-java/src/main/resources/application.yml) - Spring Boot 配置