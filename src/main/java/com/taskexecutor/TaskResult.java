package com.taskexecutor;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

/**
 * Represents the result of a task execution, including success/failure status,
 * execution metadata, and retry information.
 *
 * @param <T> The type of the result value
 */
public final class TaskResult<T> {
    
    private final T value;
    private final Throwable exception;
    private final boolean success;
    private final int attemptsMade;
    private final Duration totalDuration;
    private final Instant startTime;
    private final Instant endTime;
    
    private TaskResult(Builder<T> builder) {
        this.value = builder.value;
        this.exception = builder.exception;
        this.success = builder.success;
        this.attemptsMade = builder.attemptsMade;
        this.totalDuration = builder.totalDuration;
        this.startTime = builder.startTime;
        this.endTime = builder.endTime;
    }
    
    /**
     * Creates a successful result.
     *
     * @param value The result value
     * @param attemptsMade Number of attempts made
     * @param totalDuration Total execution duration
     * @param startTime Start time of execution
     * @param endTime End time of execution
     * @param <T> The type of the result
     * @return A successful TaskResult
     */
    public static <T> TaskResult<T> success(T value, int attemptsMade, Duration totalDuration,
                                             Instant startTime, Instant endTime) {
        return new Builder<T>()
                .value(value)
                .success(true)
                .attemptsMade(attemptsMade)
                .totalDuration(totalDuration)
                .startTime(startTime)
                .endTime(endTime)
                .build();
    }
    
    /**
     * Creates a failed result.
     *
     * @param exception The exception that caused the failure
     * @param attemptsMade Number of attempts made
     * @param totalDuration Total execution duration
     * @param startTime Start time of execution
     * @param endTime End time of execution
     * @param <T> The type of the result
     * @return A failed TaskResult
     */
    public static <T> TaskResult<T> failure(Throwable exception, int attemptsMade, Duration totalDuration,
                                             Instant startTime, Instant endTime) {
        return new Builder<T>()
                .exception(exception)
                .success(false)
                .attemptsMade(attemptsMade)
                .totalDuration(totalDuration)
                .startTime(startTime)
                .endTime(endTime)
                .build();
    }
    
    /**
     * Returns the result value if successful.
     *
     * @return Optional containing the value if successful, empty otherwise
     */
    public Optional<T> getValue() {
        return Optional.ofNullable(value);
    }
    
    /**
     * Returns the exception if failed.
     *
     * @return Optional containing the exception if failed, empty otherwise
     */
    public Optional<Throwable> getException() {
        return Optional.ofNullable(exception);
    }
    
    /**
     * @return true if the task completed successfully
     */
    public boolean isSuccess() {
        return success;
    }
    
    /**
     * @return true if the task failed
     */
    public boolean isFailure() {
        return !success;
    }
    
    /**
     * @return The number of attempts made (including the final attempt)
     */
    public int getAttemptsMade() {
        return attemptsMade;
    }
    
    /**
     * @return The total duration of all attempts including delays
     */
    public Duration getTotalDuration() {
        return totalDuration;
    }
    
    /**
     * @return The start time of the first attempt
     */
    public Instant getStartTime() {
        return startTime;
    }
    
    /**
     * @return The end time of the last attempt
     */
    public Instant getEndTime() {
        return endTime;
    }
    
    /**
     * Gets the value or throws the exception if failed.
     *
     * @return The result value
     * @throws TaskExecutionException if the task failed
     */
    public T getOrThrow() throws TaskExecutionException {
        if (success) {
            return value;
        }
        throw new TaskExecutionException("Task failed after " + attemptsMade + " attempts", exception);
    }
    
    /**
     * Gets the value or returns a default if failed.
     *
     * @param defaultValue The default value to return on failure
     * @return The result value or default
     */
    public T getOrDefault(T defaultValue) {
        return success ? value : defaultValue;
    }
    
    @Override
    public String toString() {
        return "TaskResult{" +
                "success=" + success +
                ", attemptsMade=" + attemptsMade +
                ", totalDuration=" + totalDuration +
                ", value=" + (success ? value : "N/A") +
                ", exception=" + (exception != null ? exception.getClass().getSimpleName() : "N/A") +
                '}';
    }
    
    private static final class Builder<T> {
        private T value;
        private Throwable exception;
        private boolean success;
        private int attemptsMade;
        private Duration totalDuration;
        private Instant startTime;
        private Instant endTime;
        
        Builder<T> value(T value) {
            this.value = value;
            return this;
        }
        
        Builder<T> exception(Throwable exception) {
            this.exception = exception;
            return this;
        }
        
        Builder<T> success(boolean success) {
            this.success = success;
            return this;
        }
        
        Builder<T> attemptsMade(int attemptsMade) {
            this.attemptsMade = attemptsMade;
            return this;
        }
        
        Builder<T> totalDuration(Duration totalDuration) {
            this.totalDuration = totalDuration;
            return this;
        }
        
        Builder<T> startTime(Instant startTime) {
            this.startTime = startTime;
            return this;
        }
        
        Builder<T> endTime(Instant endTime) {
            this.endTime = endTime;
            return this;
        }
        
        TaskResult<T> build() {
            return new TaskResult<>(this);
        }
    }
}
