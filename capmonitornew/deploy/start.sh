#!/bin/bash

APP_NAME="capmoniter"
APP_JAR="capmoniter-app.jar"
LOG_DIR="/var/log/${APP_NAME}"
PID_FILE="$(pwd)/${APP_NAME}.pid"
APP_PORT=8091

# 接收传入的profile参数，默认为dev
PROFILE=${1:-dev}

# 创建日志目录
mkdir -p ${LOG_DIR}

# 检查应用是否已经在运行
if [ -f "${PID_FILE}" ]; then
    PID=$(cat ${PID_FILE})
    if ps -p ${PID} > /dev/null; then
        echo "⚠️  ${APP_NAME} is already running (PID: ${PID})"
        exit 1
    else
        rm -f ${PID_FILE}
    fi
fi

# 检查 JAR 文件是否存在
if [ ! -f "${APP_JAR}" ]; then
    echo "❌ ${APP_JAR} not found"
    exit 1
fi

# 启动应用
echo "🚀 Starting ${APP_NAME} with profile: ${PROFILE}..."
nohup java -jar \
    -Xms6G \
    -Xmx6G \
    -XX:+UseG1GC \
    -XX:MaxGCPauseMillis=200 \
    -XX:LargePageSizeInBytes=128m \
    -Dspring.profiles.active=${PROFILE} \
    -XX:+DisableExplicitGC \
    -XX:+HeapDumpOnOutOfMemoryError \
    -XX:HeapDumpPath=${LOG_DIR} \
    -Xloggc:${LOG_DIR}/gc.log \
    -XX:+PrintGCDetails \
    -XX:+PrintGCDateStamps \
    ${APP_JAR} > ${LOG_DIR}/console.log 2>&1 &

PID=$!
echo ${PID} > ${PID_FILE}

# 等待几秒检查是否启动成功
sleep 3
if ps -p ${PID} > /dev/null; then
    echo "✅ ${APP_NAME} started successfully (PID: ${PID})"
    echo "📄 Log file: ${LOG_DIR}/console.log"
    echo "🌐 Application will be available on port ${APP_PORT}"
else
    echo "❌ ${APP_NAME} failed to start"
    echo "Check logs: tail -f ${LOG_DIR}/console.log"
    exit 1
fi
