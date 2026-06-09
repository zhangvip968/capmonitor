#!/bin/bash

APP_NAME="capmoniter"
PID_FILE="$(pwd)/${APP_NAME}.pid"

if [ ! -f "${PID_FILE}" ]; then
    # 尝试通过进程名查找
    PID=$(pgrep -f "capmoniter-app.jar" | head -n 1)
    if [ -z "${PID}" ]; then
        echo "ℹ️  ${APP_NAME} is not running"
        exit 0
    fi
else
    PID=$(cat ${PID_FILE})
fi

if ps -p ${PID} > /dev/null; then
    echo "🛑 Stopping ${APP_NAME} (PID: ${PID})..."
    kill ${PID}

    # 等待进程结束
    for i in {1..30}; do
        if ! ps -p ${PID} > /dev/null; then
            echo "✅ ${APP_NAME} stopped successfully"
            rm -f ${PID_FILE}
            exit 0
        fi
        sleep 1
    done

    # 强制终止
    echo "⚠️  Force stopping ${APP_NAME}..."
    kill -9 ${PID}
    rm -f ${PID_FILE}
    echo "✅ ${APP_NAME} force stopped"
else
    echo "ℹ️  ${APP_NAME} is not running (stale PID file)"
    rm -f ${PID_FILE}
fi
