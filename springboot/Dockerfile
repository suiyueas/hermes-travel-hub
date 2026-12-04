# 后端 Dockerfile —— 多阶段构建，无需先在本地 mvn package
FROM maven:3.9-eclipse-temurin-21-alpine AS build

WORKDIR /build

# 先复制 pom.xml 利用 Docker 缓存下载依赖
COPY pom.xml .
RUN mvn -B -q dependency:go-offline

# 再复制源码构建
COPY src ./src
# 纵深防御：即使 .dockerignore 失效，也不让本地明文配置进入 jar
RUN rm -f src/main/resources/application-local.yml \
    && mvn -B -q -DskipTests package

FROM eclipse-temurin:21-jre-alpine AS runtime

WORKDIR /app

ENV TZ=Asia/Shanghai

COPY --from=build /build/target/*.jar app.jar

EXPOSE 8080

ENTRYPOINT ["sh", "-c", "java ${JAVA_OPTS} -jar app.jar"]
