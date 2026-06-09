#!/bin/bash

APP_NAME="capmoniter"

echo "🔄 Restarting ${APP_NAME}..."
./stop.sh
sleep 2
./start.sh
