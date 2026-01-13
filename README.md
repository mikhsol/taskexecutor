# Task Executor with Linear Backoff Retry

A general-purpose task executor for Java with retry mechanisms and linear backoff delay support.

## Features

- ✅ **Configurable Retry Count** - Set maximum retry attempts
- ✅ **Linear Backoff Delay** - Delay increases linearly with each retry
- ✅ **Exception Filtering** - Configure which exceptions trigger retries
- ✅ **Async Execution** - Execute tasks asynchronously with virtual threads
- ✅ **Metrics Collection** - Built-in Micrometer metrics for monitoring
- ✅ **Structured Logging** - SLF4J logging with configurable levels
- ✅ **Thread-Safe** - Immutable configuration, safe for concurrent use

## Requirements

- Java 21 or later
- Maven 3.8+

## Quick Start

### Basic Usage

```java
import com.taskexecutor.*;
import java.time.Duration;

// Create a retry configuration
RetryConfig config = RetryConfig.builder()
    .maxRetries(3)
    .initialDelay(Duration.ofSeconds(1))
    .delayIncrement(Duration.ofSeconds(1))
    .build();

// Create the executor
try (TaskExecutor executor = new TaskExecutor(config)) {
    // Execute a task with retries
    TaskResult<String> result = executor.execute(() -> {
        return callExternalService();
    }, "external-service-call");
    
    if (result.isSuccess()) {
        System.out.println("Result: " + result.getValue().orElse(""));
    } else {
        System.err.println("Failed after " + result.getAttemptsMade() + " attempts");
    }
}
```

### Linear Backoff Explanation

With `initialDelay=1s` and `delayIncrement=1s`:
- Attempt 1 fails → wait 1 second
- Attempt 2 fails → wait 2 seconds  
- Attempt 3 fails → wait 3 seconds
- And so on...

### Exception Filtering

```java
// Only retry on specific exceptions
RetryConfig config = RetryConfig.builder()
    .maxRetries(5)
    .retryOn(IOException.class)
    .retryOn(TimeoutException.class)
    .noRetryOn(IllegalArgumentException.class)  // Never retry these
    .build();
```

### Async Execution

```java
CompletableFuture<TaskResult<String>> future = executor.executeAsync(() -> {
    return longRunningOperation();
}, "async-operation");

// Do other work...

TaskResult<String> result = future.get();
```

### Handling Results

```java
TaskResult<Data> result = executor.execute(() -> fetchData());

// Option 1: Check success/failure
if (result.isSuccess()) {
    Data data = result.getValue().orElseThrow();
    // Use data
}

// Option 2: Get or throw
try {
    Data data = result.getOrThrow();
} catch (TaskExecutionException e) {
    // Handle failure
}

// Option 3: Get with default
Data data = result.getOrDefault(fallbackData);

// Access metadata
System.out.println("Attempts: " + result.getAttemptsMade());
System.out.println("Duration: " + result.getTotalDuration());
```

## Configuration Options

| Option | Default | Description |
|--------|---------|-------------|
| `maxRetries` | 3 | Maximum number of retry attempts |
| `initialDelay` | 1 second | Delay before first retry |
| `delayIncrement` | 1 second | How much delay increases per retry |
| `maxDelay` | 5 minutes | Maximum delay cap |
| `retryOn` | All exceptions | Exceptions that trigger retries |
| `noRetryOn` | None | Exceptions that never trigger retries |

## Metrics

The executor exposes the following metrics via Micrometer:

| Metric | Type | Description |
|--------|------|-------------|
| `task.executions` | Counter | Total execution attempts |
| `task.success` | Counter | Successful completions |
| `task.failures` | Counter | Failed after all retries |
| `task.retries` | Counter | Total retry attempts |
| `task.execution.time` | Timer | Execution duration |

### Custom MeterRegistry

```java
MeterRegistry registry = new PrometheusMeterRegistry(PrometheusConfig.DEFAULT);
TaskExecutor executor = new TaskExecutor(config, registry, DelayStrategy.defaultStrategy());
```

## Logging

Set log level via environment variable:

```bash
export TASK_EXECUTOR_LOG_LEVEL=DEBUG
```

Or in `logback.xml`:

```xml
<logger name="com.taskexecutor" level="DEBUG"/>
```

## Building

```bash
# Build the project
mvn clean compile

# Run tests
mvn test

# Run tests with coverage report
mvn verify

# Package as JAR
mvn package
```

## Project Structure

```
src/
├── main/
│   ├── java/com/taskexecutor/
│   │   ├── Task.java              # Task functional interface
│   │   ├── TaskExecutor.java      # Main executor with retry logic
│   │   ├── TaskResult.java        # Execution result wrapper
│   │   ├── RetryConfig.java       # Retry configuration
│   │   ├── DelayStrategy.java     # Delay implementation strategy
│   │   └── TaskExecutionException.java
│   └── resources/
│       └── logback.xml            # Logging configuration
└── test/
    ├── java/com/taskexecutor/     # Unit tests
    └── resources/
        └── logback-test.xml       # Test logging config
```

## Design Principles

This project follows [12-Factor App](https://12factor.net/) principles:

1. **Config** - Externalized via environment variables
2. **Dependencies** - Explicitly declared in pom.xml
3. **Logs** - Treated as event streams via SLF4J
4. **Disposability** - Fast startup/shutdown, implements AutoCloseable

## License

MIT License
