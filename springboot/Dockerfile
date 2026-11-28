# 后端 Dockerfile —— 多阶段构建，无需先在本地 mvn package
FROM maven:3.9-eclipse-temurin-21-alpine AS build

WORKDIR /build

# 先复制 pom.xml 利用 Docker 缓存下载依赖
COPY pom.xml .
RUN mvn -B -q dependency:go-offline

# 再复制源码构建
COPY src ./src
RUN mvn -B -q -DskipTests package

FROM eclipse-temurin:21-jre-alpine AS runtime

WORKDIR /app

ENV TZ=Asia/Shanghai

COPY --from=build /build/target/*.jar app.jar

EXPOSE 8080

ENTRYPOINT ["sh", "-c", "java ${JAVA_OPTS} -jar app.jar"]
