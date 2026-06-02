# syntax=docker/dockerfile:1.7

ARG NODE_IMAGE=docker.m.daocloud.io/library/node:22-bookworm-slim
ARG MAVEN_IMAGE=docker.m.daocloud.io/library/maven:3.9.9-eclipse-temurin-17
ARG RUNTIME_IMAGE=docker.m.daocloud.io/library/eclipse-temurin:17-jre-jammy

FROM ${NODE_IMAGE} AS frontend-build
WORKDIR /workspace/frontend
COPY frontend/package*.json ./
RUN npm config set registry https://registry.npmmirror.com \
    && npm ci --no-audit --no-fund
COPY frontend/ ./
RUN npm run build

FROM ${MAVEN_IMAGE} AS backend-build
WORKDIR /workspace/backend
COPY .docker/maven-settings.xml /root/.m2/settings.xml
COPY backend/pom.xml ./
RUN mvn -B -s /root/.m2/settings.xml dependency:go-offline
COPY backend/src ./src
COPY --from=frontend-build /workspace/frontend/dist/ ./src/main/resources/static/
RUN mvn -B -s /root/.m2/settings.xml package -DskipTests

FROM ${RUNTIME_IMAGE} AS runtime
WORKDIR /app
ENV TZ=Asia/Shanghai \
    JAVA_OPTS=""
COPY --from=backend-build /workspace/backend/target/xiuxian-game-0.1.0-SNAPSHOT.jar /app/app.jar
EXPOSE 8080
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar /app/app.jar"]
