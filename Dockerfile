# One image with the backend and the website: the frontend is built first and served by Spring Boot.

FROM node:22-bookworm-slim AS web
WORKDIR /web
COPY FrontendQuizLive/package.json FrontendQuizLive/package-lock.json ./
RUN npm ci --no-audit --no-fund
COPY FrontendQuizLive/ ./
RUN npm run build

FROM maven:3.9-eclipse-temurin-21 AS app
WORKDIR /build
COPY pom.xml ./
RUN mvn -B -q dependency:go-offline
COPY src src
COPY --from=web /web/dist src/main/resources/static
RUN mvn -B -q package -DskipTests && cp target/*.jar app.jar

FROM eclipse-temurin:21-jre
WORKDIR /app
RUN useradd --system --uid 10001 quizlive
COPY --from=app /build/app.jar app.jar
USER quizlive
ENV SPRING_PROFILES_ACTIVE=prod
EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "/app/app.jar"]
