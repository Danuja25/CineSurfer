# Use Maven 3.6.3 with OpenJDK 21 as the base image
FROM maven:3.9.6-amazoncorretto-21 as build

# Metadata indicating the authors of the image
LABEL authors="DJ"

# Set the working directory in the container to /app
WORKDIR /app

# Copy the pom.xml file from your source code into the /app directory in the container
COPY pom.xml .

# Download project dependencies. This layer is recreated only when pom.xml changes which helps to cache dependencies
RUN mvn dependency:go-offline -B

# Copy the rest of your source code into the /app directory in the container
COPY src /app/src

# Build the project and clean up Maven cache
RUN mvn package

# Use Tomcat 9.0.50 as the base image for the runtime stage
FROM tomcat:10.1.24-jre21-temurin-jammy

# Remove the default Tomcat applications
RUN rm -rf /usr/local/tomcat/webapps/*

# Copy the WAR file from the build stage into the Tomcat webapps directory
COPY --from=build /app/target/*.war /usr/local/tomcat/webapps/ROOT.war

# Expose port 8080 for the application
EXPOSE 8080

# Start Tomcat
CMD ["catalina.sh", "run"]