NEW_FILE_CODE
#!/bin/bash

SERVER_IP="192.168.117.222"
SERVER_USER="nari"
DEPLOY_DIR="/opt/demo"

case "$1" in
    logs)
        echo "📄 Viewing application logs..."
        ssh ${SERVER_USER}@${SERVER_IP} "tail -f /var/log/demo/app.log"
        ;;
    console)
        echo "📄 Viewing console logs..."
        ssh ${SERVER_USER}@${SERVER_IP} "tail -f /opt/demo/console.log"
        ;;
    status)
        echo "📊 Service status:"
        ssh ${SERVER_USER}@${SERVER_IP} "ps aux | grep demo-0.0.1-SNAPSHOT.jar | grep -v grep"
        ;;
    restart)
        echo "🔄 Restarting service..."
        ssh ${SERVER_USER}@${SERVER_IP} "cd ${DEPLOY_DIR} && ./restart.sh"
        ;;
    stop)
        echo "🛑 Stopping service..."
        ssh ${SERVER_USER}@${SERVER_IP} "cd ${DEPLOY_DIR} && ./stop.sh"
        ;;
    ssh)
        echo "🔗 Connecting to server..."
        ssh ${SERVER_USER}@${SERVER_IP}
        ;;
    *)
        echo "Usage: $0 {logs|console|status|restart|stop|ssh}"
        echo ""
        echo "Commands:"
        echo "  logs     - View application logs"
        echo "  console  - View console logs"
        echo "  status   - Check service status"
        echo "  restart  - Restart service"
        echo "  stop     - Stop service"
        echo "  ssh      - SSH to server"
        exit 1
        ;;
esac
