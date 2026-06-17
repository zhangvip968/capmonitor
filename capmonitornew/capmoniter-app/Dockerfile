# 基础镜像
FROM maven:3.5.0-jdk-8-alpine

# 作者
MAINTAINER xiaofuge

# 配置
ENV PARAMS="--spring.config.location=/app/config/application.yml   --logging.config=/app/config/logback-spring.xml"

# 时区
ENV TZ=PRC
RUN ln -snf /usr/share/zoneinfo/$TZ /etc/localtime && echo $TZ > /etc/timezone

# 添加应用
ADD ./capmoniter-app.jar /capmoniter-app.jar

ENTRYPOINT ["sh","-c","java -jar $JAVA_OPTS /capmoniter-app.jar $PARAMS"]