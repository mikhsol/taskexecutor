# Build stage
FROM eclipse-temurin:21-jdk-alpine AS build

WORKDIR /app

# Copy Maven wrapper and pom.xml first for dependency caching
COPY pom.xml .

# Download dependencies (cached layer)
RUN apk add --no-cache maven && \
    mvn dependency:go-offline -B

# Copy source code
COPY src ./src

# Build the application
RUN mvn clean package -DskipTests -q

# Runtime stage
FROM eclipse-temurin:21-jre-alpine

WORKDIR /app

# Create non-root user for security
RUN addgroup -g 1001 appgroup && \
    adduser -u 1001 -G appgroup -D appuser

# Copy the built JAR
COPY --from=build /app/target/task-executor-*.jar ./task-executor.jar

# Set ownership
RUN chown -R appuser:appgroup /app

USER appuser

# Environment variables for logging
ENV TASK_EXECUTOR_LOG_LEVEL=INFO

# Run the example
ENTRYPOINT ["java", "-jar", "task-executor.jar"]
