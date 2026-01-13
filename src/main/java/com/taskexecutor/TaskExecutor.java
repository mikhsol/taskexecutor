package com.taskexecutor;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * A general-purpose task executor with retry mechanisms and linear backoff delay.
 * 
 * <p>Features:</p>
 * <ul>
 *   <li>Configurable retry count and delays</li>
 *   <li>Linear backoff delay strategy</li>
 *   <li>Exception-based retry filtering</li>
 *   <li>Metrics collection via Micrometer</li>
 *   <li>Structured logging</li>
 *   <li>Async execution support</li>
 * </ul>
 * 
 * <p>Usage example:</p>
 * <pre>{@code
 * RetryConfig config = RetryConfig.builder()
 *     .maxRetries(3)
 *     .initialDelay(Duration.ofSeconds(1))
 *     .delayIncrement(Duration.ofSeconds(1))
 *     .build();
 * 
 * TaskExecutor executor = new TaskExecutor(config);
 * TaskResult<String> result = executor.execute(() -> {
 *     return riskyOperation();
 * });
 * }</pre>
 */
public class TaskExecutor implements AutoCloseable {
    
    private static final Logger logger = LoggerFactory.getLogger(TaskExecutor.class);
    
    private final RetryConfig config;
    private final MeterRegistry meterRegistry;
    private final DelayStrategy delayStrategy;
    private final ExecutorService asyncExecutor;
    
    // Metrics
    private final Counter taskExecutionCounter;
    private final Counter taskSuccessCounter;
    private final Counter taskFailureCounter;
    private final Counter retryCounter;
    private final Timer executionTimer;
    
    /**
     * Creates a TaskExecutor with the specified retry configuration.
     *
     * @param config The retry configuration
     */
    public TaskExecutor(RetryConfig config) {
        this(config, new SimpleMeterRegistry(), DelayStrategy.defaultStrategy());
    }
    
    /**
     * Creates a TaskExecutor with custom meter registry and delay strategy.
     *
     * @param config The retry configuration
     * @param meterRegistry The meter registry for metrics
     * @param delayStrategy The delay strategy implementation
     */
    public TaskExecutor(RetryConfig config, MeterRegistry meterRegistry, DelayStrategy delayStrategy) {
        this.config = Objects.requireNonNull(config, "config must not be null");
        this.meterRegistry = Objects.requireNonNull(meterRegistry, "meterRegistry must not be null");
        this.delayStrategy = Objects.requireNonNull(delayStrategy, "delayStrategy must not be null");
        this.asyncExecutor = Executors.newVirtualThreadPerTaskExecutor();
        
        // Initialize metrics
        this.taskExecutionCounter = Counter.builder("task.executions")
                .description("Total number of task execution attempts")
                .register(meterRegistry);
        
        this.taskSuccessCounter = Counter.builder("task.success")
                .description("Number of successful task executions")
                .register(meterRegistry);
        
        this.taskFailureCounter = Counter.builder("task.failures")
                .description("Number of failed task executions after all retries")
                .register(meterRegistry);
        
        this.retryCounter = Counter.builder("task.retries")
                .description("Total number of retry attempts")
                .register(meterRegistry);
        
        this.executionTimer = Timer.builder("task.execution.time")
                .description("Time taken to execute tasks including retries")
                .register(meterRegistry);
        
        logger.info("TaskExecutor initialized with config: {}", config);
    }
    
    /**
     * Executes a task with retry support.
     *
     * @param task The task to execute
     * @param <T> The return type of the task
     * @return The result of the task execution
     */
    public <T> TaskResult<T> execute(Task<T> task) {
        return execute(task, "unnamed-task");
    }
    
    /**
     * Executes a named task with retry support.
     *
     * @param task The task to execute
     * @param taskName The name of the task for logging purposes
     * @param <T> The return type of the task
     * @return The result of the task execution
     */
    public <T> TaskResult<T> execute(Task<T> task, String taskName) {
        Objects.requireNonNull(task, "task must not be null");
        Objects.requireNonNull(taskName, "taskName must not be null");
        
        Instant startTime = Instant.now();
        int attempt = 0;
        Throwable lastException = null;
        
        logger.debug("Starting execution of task '{}' with max {} retries", taskName, config.getMaxRetries());
        
        while (attempt <= config.getMaxRetries()) {
            attempt++;
            taskExecutionCounter.increment();
            
            try {
                logger.debug("Task '{}' - attempt {}/{}", taskName, attempt, config.getMaxRetries() + 1);
                
                T result = task.execute();
                
                Instant endTime = Instant.now();
                Duration totalDuration = Duration.between(startTime, endTime);
                
                taskSuccessCounter.increment();
                executionTimer.record(totalDuration);
                
                logger.info("Task '{}' completed successfully on attempt {}", taskName, attempt);
                
                return TaskResult.success(result, attempt, totalDuration, startTime, endTime);
                
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                logger.warn("Task '{}' was interrupted", taskName);
                
                Instant endTime = Instant.now();
                Duration totalDuration = Duration.between(startTime, endTime);
                taskFailureCounter.increment();
                
                return TaskResult.failure(e, attempt, totalDuration, startTime, endTime);
                
            } catch (Exception e) {
                lastException = e;
                
                logger.debug("Task '{}' failed on attempt {} with exception: {}", 
                        taskName, attempt, e.getClass().getSimpleName());
                
                if (attempt <= config.getMaxRetries() && config.isRetryable(e)) {
                    retryCounter.increment();
                    
                    Duration delay = config.calculateDelay(attempt);
                    logger.debug("Task '{}' - will retry in {}ms (attempt {}/{})", 
                            taskName, delay.toMillis(), attempt, config.getMaxRetries() + 1);
                    
                    try {
                        delayStrategy.delay(delay.toMillis());
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        logger.warn("Retry delay interrupted for task '{}'", taskName);
                        
                        Instant endTime = Instant.now();
                        Duration totalDuration = Duration.between(startTime, endTime);
                        taskFailureCounter.increment();
                        
                        return TaskResult.failure(ie, attempt, totalDuration, startTime, endTime);
                    }
                } else {
                    if (!config.isRetryable(e)) {
                        logger.debug("Exception {} is not retryable for task '{}'", 
                                e.getClass().getSimpleName(), taskName);
                    }
                    break;
                }
            }
        }
        
        Instant endTime = Instant.now();
        Duration totalDuration = Duration.between(startTime, endTime);
        
        taskFailureCounter.increment();
        executionTimer.record(totalDuration);
        
        logger.error("Task '{}' failed after {} attempts. Last exception: {}", 
                taskName, attempt, lastException != null ? lastException.getMessage() : "unknown");
        
        return TaskResult.failure(lastException, attempt, totalDuration, startTime, endTime);
    }
    
    /**
     * Executes a task asynchronously with retry support.
     *
     * @param task The task to execute
     * @param <T> The return type of the task
     * @return A CompletableFuture containing the task result
     */
    public <T> CompletableFuture<TaskResult<T>> executeAsync(Task<T> task) {
        return executeAsync(task, "unnamed-async-task");
    }
    
    /**
     * Executes a named task asynchronously with retry support.
     *
     * @param task The task to execute
     * @param taskName The name of the task for logging purposes
     * @param <T> The return type of the task
     * @return A CompletableFuture containing the task result
     */
    public <T> CompletableFuture<TaskResult<T>> executeAsync(Task<T> task, String taskName) {
        return CompletableFuture.supplyAsync(() -> execute(task, taskName), asyncExecutor);
    }
    
    /**
     * Returns the retry configuration.
     *
     * @return The retry configuration
     */
    public RetryConfig getConfig() {
        return config;
    }
    
    /**
     * Returns the meter registry used for metrics.
     *
     * @return The meter registry
     */
    public MeterRegistry getMeterRegistry() {
        return meterRegistry;
    }
    
    /**
     * Returns the current count of task executions.
     *
     * @return The execution count
     */
    public double getExecutionCount() {
        return taskExecutionCounter.count();
    }
    
    /**
     * Returns the current count of successful executions.
     *
     * @return The success count
     */
    public double getSuccessCount() {
        return taskSuccessCounter.count();
    }
    
    /**
     * Returns the current count of failed executions.
     *
     * @return The failure count
     */
    public double getFailureCount() {
        return taskFailureCounter.count();
    }
    
    /**
     * Returns the current count of retry attempts.
     *
     * @return The retry count
     */
    public double getRetryCount() {
        return retryCounter.count();
    }
    
    @Override
    public void close() {
        logger.info("Shutting down TaskExecutor");
        asyncExecutor.shutdown();
    }
}
