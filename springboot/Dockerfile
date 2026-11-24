# 后端 Dockerfile
FROM eclipse-temurin:21-jre-alpine AS runtime

WORKDIR /app

# 设置时区
ENV TZ=Asia/Shanghai

# 复制构建好的jar包
COPY target/*.jar app.jar

# 暴露端口
EXPOSE 8080

# 启动应用
ENTRYPOINT ["sh", "-c", "java ${JAVA_OPTS} -jar app.jar"]
