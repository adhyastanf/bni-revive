# Tahap 1: build jar di dalam Docker, jadi nggak butuh target/ di repo
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /src
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src ./src
# Test udah jalan di stage Unit Test Jenkins
RUN mvn -B -q package -DskipTests && cp target/*.jar /app.jar

# Tahap 2: image akhir cuma JRE + jar, jalan sebagai user non-root
FROM eclipse-temurin:17-jre-jammy
WORKDIR /app
RUN useradd --system --uid 10001 app
COPY --from=build /app.jar app.jar
USER 10001
ENV TZ=Asia/Jakarta
EXPOSE 8080
ENTRYPOINT ["java", "-Duser.timezone=Asia/Jakarta", "-jar", "app.jar"]
