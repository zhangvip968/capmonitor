#!/bin/bash

set -e

# 接收命令行参数，默认为dev
PROFILE=${1:-dev}
APP_NAME="capmoniter"
APP_VERSION="1.0-SNAPSHOT"
APP_JAR="capmoniter-app.jar"
DEPLOY_DIR="/opt/${APP_NAME}"
BACKUP_DIR="${DEPLOY_DIR}/backup"
SERVER_IP="192.168.117.222"
SERVER_USER="nari"
LOCAL_DEPLOY_DIR="$(cd "$(dirname "$0")" && pwd)"
APP_PORT=8091

echo "=========================================="
echo "  🚀 Start deploying ${APP_NAME}"
echo "  📋 Profile: ${PROFILE}"
echo "=========================================="
echo ""

# 验证profile参数
if [[ ! "${PROFILE}" =~ ^(dev|test|prod)$ ]]; then
    echo "❌ Invalid profile: ${PROFILE}"
    echo "Usage: $0 [dev|test|prod]"
    echo "Example: $0 dev"
    exit 1
fi

# 检查网络连接
echo "📡 Checking server connection..."
if ! ssh -o ConnectTimeout=5 ${SERVER_USER}@${SERVER_IP} "echo 'connected'" > /dev/null 2>&1; then
    echo "❌ Cannot connect to server ${SERVER_IP}"
    exit 1
fi
echo "✅ Server connection OK"
echo ""

# 1. 本地打包应用
echo "📦 [1/5] Building application with profile: ${PROFILE}..."
START_TIME=$(date +%s)
mvn clean package -P${PROFILE} -DskipTests -q
END_TIME=$(date +%s)
BUILD_TIME=$((END_TIME - START_TIME))
echo "✅ Build completed in ${BUILD_TIME}s"
echo ""

# 检查 JAR 文件是否存在
if [ ! -f "capmoniter-app/target/${APP_JAR}" ]; then
    echo "❌ Build failed: ${APP_JAR} not found"
    exit 1
fi

# 2. 上传到服务器
echo "📤 [2/5] Uploading to server..."
ssh ${SERVER_USER}@${SERVER_IP} << EOF
    mkdir -p ${DEPLOY_DIR}
    mkdir -p ${BACKUP_DIR}
    mkdir -p /var/log/${APP_NAME}
EOF

scp -q capmoniter-app/target/${APP_JAR} ${SERVER_USER}@${SERVER_IP}:${DEPLOY_DIR}/
scp -q ${LOCAL_DEPLOY_DIR}/start.sh ${SERVER_USER}@${SERVER_IP}:${DEPLOY_DIR}/
scp -q ${LOCAL_DEPLOY_DIR}/stop.sh ${SERVER_USER}@${SERVER_IP}:${DEPLOY_DIR}/
scp -q ${LOCAL_DEPLOY_DIR}/restart.sh ${SERVER_USER}@${SERVER_IP}:${DEPLOY_DIR}/
echo "✅ Files uploaded"
echo ""

# 3. 备份旧版本
echo "💾 [3/5] Backing up old version..."
ssh ${SERVER_USER}@${SERVER_IP} << EOF
    cd ${DEPLOY_DIR}
    if [ -f ${APP_JAR} ]; then
        cp ${APP_JAR} ${BACKUP_DIR}/${APP_JAR}.bak.\$(date +%Y%m%d_%H%M%S)
        echo "Old version backed up"
    else
        echo "No old version to backup"
    fi
    # 只保留最近5个备份
    BACKUP_COUNT=\$(ls -t ${BACKUP_DIR}/*.bak.* 2>/dev/null | wc -l)
    if [ \$BACKUP_COUNT -gt 5 ]; then
        ls -t ${BACKUP_DIR}/*.bak.* | tail -n +6 | xargs rm
        echo "Cleaned old backups (kept latest 5)"
    fi
EOF
echo "✅ Backup completed"
echo ""

# 4. 停止旧服务
echo "🛑 [4/5] Stopping old service..."
ssh ${SERVER_USER}@${SERVER_IP} << EOF
    cd ${DEPLOY_DIR}
    chmod +x *.sh
    if bash stop.sh 2>&1; then
        echo "Service stopped"
    else
        echo "Service was not running"
    fi
EOF
echo "✅ Old service stopped"
echo ""

# 5. 启动新服务
echo "🎬 [5/5] Starting new service with profile: ${PROFILE}..."
ssh ${SERVER_USER}@${SERVER_IP} << EOF
    cd ${DEPLOY_DIR}
    bash start.sh ${PROFILE}
    sleep 3

    # 检查进程是否启动
    if pgrep -f "${APP_JAR}" > /dev/null; then
        PID=\$(pgrep -f "${APP_JAR}")
        echo "✅ Service started (PID: \$PID)"

        # 等待服务完全启动
        for i in {1..15}; do
            if curl -s http://localhost:${APP_PORT} > /dev/null 2>&1; then
                echo "✅ Service is healthy and responding on port ${APP_PORT}"
                exit 0
            fi
            sleep 1
        done
        echo "⚠️  Service started but may not be fully ready yet"
    else
        echo "❌ Service failed to start"
        echo "Check logs: tail -f /var/log/${APP_NAME}/console.log"
        exit 1
    fi
EOF

echo ""
echo "=========================================="
echo "  ✅ Deployment completed successfully!"
echo "=========================================="
echo ""
echo "📊 Quick commands:"
echo "  View logs:     ssh ${SERVER_USER}@${SERVER_IP} 'tail -f /var/log/${APP_NAME}/console.log'"
echo "  Check status:  ssh ${SERVER_USER}@${SERVER_IP} 'ps aux | grep ${APP_JAR}'"
echo "  Restart:       ssh ${SERVER_USER}@${SERVER_IP} 'cd ${DEPLOY_DIR} && ./restart.sh'"
echo "  Stop:          ssh ${SERVER_USER}@${SERVER_IP} 'cd ${DEPLOY_DIR} && ./stop.sh'"
echo "  Access app:    http://${SERVER_IP}:${APP_PORT}"
echo ""
