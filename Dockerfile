FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
COPY src ./src
RUN mvn -q clean package -DskipTests

FROM eclipse-temurin:21-jre-noble
WORKDIR /app
# Install the latest security fixes for the OS packages (openssl, busybox...) that
# were released after the base image was built. This is what clears Trivy's OS findings.
RUN apk upgrade --no-cache \
    && addgroup -S app && adduser -S app -G app
COPY --from=build /app/target/*.jar app.jar
USER app
EXPOSE 8080
ENTRYPOINT ["java","-jar","app.jar"]
