#!/bin/bash

# ==============================================================================
# Submit Flink Job Service 启动脚本
# ==============================================================================

# 应用名称
APP_NAME="submit-flink-job"
JAR_FILE="submitflinkjob-1.0.0.jar"

# 设置环境变量




export PORT=${PORT:-3000}
export SCRIPT_DIR=${SCRIPT_DIR:-/opt/app}
export TIMEOUT=${TIMEOUT:-600000}
export LOG_PATH=${LOG_PATH:-/opt/app}
export PID_FILE="/var/run/${APP_NAME}.pid"
export LOG_FILE="${LOG_PATH}/application.log"

# 确保必要目录存在
mkdir -p $SCRIPT_DIR
mkdir -p $LOG_PATH

# 检查 JAR 文件是否存在
if [ ! -f "$JAR_FILE" ]; then
    echo "ERROR: JAR 文件 $JAR_FILE 不存在！"
    exit 1
fi

# 检查脚本目录是否存在
if [ ! -d "$SCRIPT_DIR" ]; then
    echo "ERROR: 脚本目录 $SCRIPT_DIR 不存在！"
    exit 1
fi

# 获取进程状态
get_status() {
    if [ -f "$PID_FILE" ]; then
        PID=$(cat "$PID_FILE")
        if ps -p "$PID" > /dev/null 2>&1; then
            echo "running"
            return 0
        else
            echo "stopped"
            return 1
        fi
    else
        echo "stopped"
        return 1
    fi
}

# 启动服务
start_service() {
    STATUS=$(get_status)
    if [ "$STATUS" = "running" ]; then
        echo "$APP_NAME 服务已经在运行中 (PID: $(cat $PID_FILE))"
        return 1
    fi

    echo "=========================================="
    echo "启动 $APP_NAME 服务"
    echo "端口: $PORT"
    echo "脚本目录: $SCRIPT_DIR"
    echo "超时时间: $TIMEOUT 毫秒"
    echo "日志路径: $LOG_PATH"
    echo "=========================================="

    # 后台启动应用
    nohup /usr/java/jdk1.8.0_181-cloudera/bin/java -jar $JAR_FILE "$@" > "$LOG_FILE" 2>&1 &
    
    # 保存 PID
    echo $! > "$PID_FILE"
    
    # 等待一段时间检查进程是否启动成功
    sleep 2
    
    STATUS=$(get_status)
    if [ "$STATUS" = "running" ]; then
        echo "$APP_NAME 服务启动成功 (PID: $(cat $PID_FILE))"
        echo "日志文件: $LOG_FILE"
        return 0
    else
        echo "ERROR: $APP_NAME 服务启动失败，请查看日志: $LOG_FILE"
        rm -f "$PID_FILE"
        return 1
    fi
}

# 停止服务
stop_service() {
    STATUS=$(get_status)
    if [ "$STATUS" != "running" ]; then
        echo "$APP_NAME 服务未运行"
        return 1
    fi

    PID=$(cat "$PID_FILE")
    echo "正在停止 $APP_NAME 服务 (PID: $PID)..."
    
    # 发送 TERM 信号
    kill "$PID" 2>/dev/null
    
    # 等待进程结束
    for i in {1..30}; do
        if ! ps -p "$PID" > /dev/null 2>&1; then
            echo "$APP_NAME 服务已停止"
            rm -f "$PID_FILE"
            return 0
        fi
        sleep 1
    done
    
    # 如果进程仍未停止，强制杀死
    echo "进程未响应，强制停止..."
    kill -9 "$PID" 2>/dev/null
    rm -f "$PID_FILE"
    echo "$APP_NAME 服务已强制停止"
    return 0
}

# 查看状态
status_service() {
    STATUS=$(get_status)
    if [ "$STATUS" = "running" ]; then
        PID=$(cat "$PID_FILE")
        echo "$APP_NAME 服务正在运行 (PID: $PID)"
        echo "日志文件: $LOG_FILE"
        return 0
    else
        echo "$APP_NAME 服务未运行"
        return 1
    fi
}

# 显示帮助信息
show_help() {
    echo "用法: $0 {start|stop|restart|status}"
    echo ""
    echo "命令:"
    echo "  start    - 启动服务（后台运行）"
    echo "  stop     - 停止服务"
    echo "  restart  - 重启服务"
    echo "  status   - 查看服务状态"
    echo ""
    echo "环境变量:"
    echo "  PORT       - 服务端口 (默认: 3000)"
    echo "  SCRIPT_DIR - 脚本目录 (默认: /opt/scripts)"
    echo "  TIMEOUT    - 超时时间毫秒 (默认: 600000)"
    echo "  LOG_PATH   - 日志路径 (默认: /var/log/submit-flink-job)"
}

# 主逻辑
case "$1" in
    start)
        start_service "${@:2}"
        ;;
    stop)
        stop_service
        ;;
    restart)
        stop_service
        sleep 2
        start_service "${@:2}"
        ;;
    status)
        status_service
        ;;
    *)
        show_help
        exit 1
        ;;
esac

exit $?