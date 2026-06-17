CONTAINER_NAME=capmoniter
IMAGE_NAME=system/capmoniter-app:1.0-SNAPSHOT
PORT=10991
CON_PORT=8091

echo "容器部署开始 ${CONTAINER_NAME}"

# 停止容器
docker stop ${CONTAINER_NAME}

# 删除容器
docker rm ${CONTAINER_NAME}

# 启动容器
# 启动容器（关键修改：补充配置文件、日志、JVM参数、时区）
docker run -d \
  --name ${CONTAINER_NAME} \
  --restart unless-stopped \
  -p ${PORT}:${CON_PORT} \
  -e TZ=Asia/Shanghai \
  -v /data/center/back/config/application.yml:/app/config/application.yml:ro \
  -v /data/center/back/config/logback-spring.xml:/app/config/logback-spring.xml:ro \
  -v /data/center/back/logs:/var/log/capmoniter \
  ${IMAGE_NAME} \
  --spring.config.location=/app/config/application.yml \
  --logging.config=/app/config/logback-spring.xml

echo "容器部署成功 ${CONTAINER_NAME}"

docker logs -f ${CONTAINER_NAME}
