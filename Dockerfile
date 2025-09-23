# Build stage uses Maven with Amazon Corretto 21
FROM maven:3.9.6-amazoncorretto-21 AS build

WORKDIR /app

# Copy only the pom first to leverage dependency caching
COPY pom.xml .
RUN mvn -B -DskipTests dependency:go-offline

# Copy the remaining project sources and build the executable jar
COPY src ./src
RUN mvn -B -DskipTests clean package

# Runtime stage with a lightweight JRE
FROM eclipse-temurin:21-jre

WORKDIR /app

# Copy the Spring Boot fat jar from the build stage
COPY --from=build /app/target/*.jar app.jar

# Expose the port configured for the application
EXPOSE 8500

# Run the application
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
