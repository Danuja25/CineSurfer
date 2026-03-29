FROM amazoncorretto:25-alpine

# Create app user (Alpine uses adduser, not useradd)
RUN adduser -D -u 1001 appuser

# Set working directory
WORKDIR /app

# Create directories if they don't exist
RUN mkdir -p ./drivers ./extensions /var/log/cinesurfer

# Copy application files
COPY target/*.jar app.jar
COPY drivers/ ./drivers/
COPY extensions/ ./extensions/

# Change ownership
RUN chown -R appuser:appuser /app

# Switch to non-root user
USER appuser

# Health check (Alpine uses wget, not curl)
HEALTHCHECK --interval=30s --timeout=10s --start-period=120s --retries=3 \
    CMD wget -qO- http://localhost:8080/actuator/health || exit 1

# Expose port
EXPOSE 8080

# Run the application with proper memory settings
ENTRYPOINT ["sh", "-c", "java ${JAVA_OPTS} -XX:+UseContainerSupport -XX:MaxRAMPercentage=75.0 -jar app.jar"]