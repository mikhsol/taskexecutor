package com.taskexecutor;

import java.time.Duration;
import java.util.Objects;
import java.util.Set;
import java.util.HashSet;
import java.util.Collections;

/**
 * Configuration class for retry behavior with linear backoff.
 * Immutable and thread-safe.
 * 
 * <p>Linear backoff formula: delay = initialDelay + (attemptNumber * delayIncrement)</p>
 * 
 * <p>Example with initialDelay=1s, delayIncrement=1s:
 * <ul>
 *   <li>Attempt 1 fails → wait 1s</li>
 *   <li>Attempt 2 fails → wait 2s</li>
 *   <li>Attempt 3 fails → wait 3s</li>
 * </ul>
 * </p>
 */
public final class RetryConfig {
    
    /** Default maximum number of retry attempts */
    public static final int DEFAULT_MAX_RETRIES = 3;
    
    /** Default initial delay between retries */
    public static final Duration DEFAULT_INITIAL_DELAY = Duration.ofSeconds(1);
    
    /** Default delay increment for linear backoff */
    public static final Duration DEFAULT_DELAY_INCREMENT = Duration.ofSeconds(1);
    
    /** Default maximum delay cap */
    public static final Duration DEFAULT_MAX_DELAY = Duration.ofMinutes(5);
    
    private final int maxRetries;
    private final Duration initialDelay;
    private final Duration delayIncrement;
    private final Duration maxDelay;
    private final Set<Class<? extends Throwable>> retryableExceptions;
    private final Set<Class<? extends Throwable>> nonRetryableExceptions;
    
    private RetryConfig(Builder builder) {
        this.maxRetries = builder.maxRetries;
        this.initialDelay = builder.initialDelay;
        this.delayIncrement = builder.delayIncrement;
        this.maxDelay = builder.maxDelay;
        this.retryableExceptions = Collections.unmodifiableSet(new HashSet<>(builder.retryableExceptions));
        this.nonRetryableExceptions = Collections.unmodifiableSet(new HashSet<>(builder.nonRetryableExceptions));
    }
    
    /**
     * Creates a new builder with default values.
     *
     * @return A new RetryConfig builder
     */
    public static Builder builder() {
        return new Builder();
    }
    
    /**
     * Creates a default RetryConfig with standard settings.
     *
     * @return A RetryConfig with default values
     */
    public static RetryConfig defaultConfig() {
        return builder().build();
    }
    
    /**
     * Calculates the delay for a given attempt number using linear backoff.
     *
     * @param attemptNumber The current attempt number (1-based)
     * @return The calculated delay duration
     */
    public Duration calculateDelay(int attemptNumber) {
        if (attemptNumber < 1) {
            throw new IllegalArgumentException("Attempt number must be >= 1, got: " + attemptNumber);
        }
        
        long delayMillis = initialDelay.toMillis() + ((long) (attemptNumber - 1) * delayIncrement.toMillis());
        long maxDelayMillis = maxDelay.toMillis();
        
        return Duration.ofMillis(Math.min(delayMillis, maxDelayMillis));
    }
    
    /**
     * Determines if the given exception should trigger a retry.
     *
     * @param throwable The exception to check
     * @return true if the exception is retryable, false otherwise
     */
    public boolean isRetryable(Throwable throwable) {
        if (throwable == null) {
            return false;
        }
        
        Class<? extends Throwable> exceptionClass = throwable.getClass();
        
        // Check non-retryable exceptions first (explicit exclusion)
        for (Class<? extends Throwable> nonRetryable : nonRetryableExceptions) {
            if (nonRetryable.isAssignableFrom(exceptionClass)) {
                return false;
            }
        }
        
        // If retryable exceptions are specified, check if this exception matches
        if (!retryableExceptions.isEmpty()) {
            for (Class<? extends Throwable> retryable : retryableExceptions) {
                if (retryable.isAssignableFrom(exceptionClass)) {
                    return true;
                }
            }
            return false;
        }
        
        // By default, all exceptions are retryable if no specific list is provided
        return true;
    }
    
    public int getMaxRetries() {
        return maxRetries;
    }
    
    public Duration getInitialDelay() {
        return initialDelay;
    }
    
    public Duration getDelayIncrement() {
        return delayIncrement;
    }
    
    public Duration getMaxDelay() {
        return maxDelay;
    }
    
    public Set<Class<? extends Throwable>> getRetryableExceptions() {
        return retryableExceptions;
    }
    
    public Set<Class<? extends Throwable>> getNonRetryableExceptions() {
        return nonRetryableExceptions;
    }
    
    @Override
    public String toString() {
        return "RetryConfig{" +
                "maxRetries=" + maxRetries +
                ", initialDelay=" + initialDelay +
                ", delayIncrement=" + delayIncrement +
                ", maxDelay=" + maxDelay +
                ", retryableExceptions=" + retryableExceptions +
                ", nonRetryableExceptions=" + nonRetryableExceptions +
                '}';
    }
    
    /**
     * Builder for creating RetryConfig instances.
     */
    public static final class Builder {
        private int maxRetries = DEFAULT_MAX_RETRIES;
        private Duration initialDelay = DEFAULT_INITIAL_DELAY;
        private Duration delayIncrement = DEFAULT_DELAY_INCREMENT;
        private Duration maxDelay = DEFAULT_MAX_DELAY;
        private Set<Class<? extends Throwable>> retryableExceptions = new HashSet<>();
        private Set<Class<? extends Throwable>> nonRetryableExceptions = new HashSet<>();
        
        private Builder() {}
        
        /**
         * Sets the maximum number of retry attempts.
         *
         * @param maxRetries Maximum retries (must be >= 0)
         * @return This builder
         */
        public Builder maxRetries(int maxRetries) {
            if (maxRetries < 0) {
                throw new IllegalArgumentException("maxRetries must be >= 0, got: " + maxRetries);
            }
            this.maxRetries = maxRetries;
            return this;
        }
        
        /**
         * Sets the initial delay before the first retry.
         *
         * @param initialDelay Initial delay duration (must not be null or negative)
         * @return This builder
         */
        public Builder initialDelay(Duration initialDelay) {
            Objects.requireNonNull(initialDelay, "initialDelay must not be null");
            if (initialDelay.isNegative()) {
                throw new IllegalArgumentException("initialDelay must not be negative");
            }
            this.initialDelay = initialDelay;
            return this;
        }
        
        /**
         * Sets the delay increment for linear backoff.
         *
         * @param delayIncrement Delay increment duration (must not be null or negative)
         * @return This builder
         */
        public Builder delayIncrement(Duration delayIncrement) {
            Objects.requireNonNull(delayIncrement, "delayIncrement must not be null");
            if (delayIncrement.isNegative()) {
                throw new IllegalArgumentException("delayIncrement must not be negative");
            }
            this.delayIncrement = delayIncrement;
            return this;
        }
        
        /**
         * Sets the maximum delay cap.
         *
         * @param maxDelay Maximum delay duration (must not be null or negative)
         * @return This builder
         */
        public Builder maxDelay(Duration maxDelay) {
            Objects.requireNonNull(maxDelay, "maxDelay must not be null");
            if (maxDelay.isNegative()) {
                throw new IllegalArgumentException("maxDelay must not be negative");
            }
            this.maxDelay = maxDelay;
            return this;
        }
        
        /**
         * Adds an exception type that should trigger retries.
         * If any retryable exceptions are specified, only those will be retried.
         *
         * @param exceptionClass The exception class to retry on
         * @return This builder
         */
        public Builder retryOn(Class<? extends Throwable> exceptionClass) {
            Objects.requireNonNull(exceptionClass, "exceptionClass must not be null");
            this.retryableExceptions.add(exceptionClass);
            return this;
        }
        
        /**
         * Adds an exception type that should NOT trigger retries.
         * Non-retryable exceptions take precedence over retryable ones.
         *
         * @param exceptionClass The exception class to not retry on
         * @return This builder
         */
        public Builder noRetryOn(Class<? extends Throwable> exceptionClass) {
            Objects.requireNonNull(exceptionClass, "exceptionClass must not be null");
            this.nonRetryableExceptions.add(exceptionClass);
            return this;
        }
        
        /**
         * Builds the RetryConfig instance.
         *
         * @return A new RetryConfig instance
         */
        public RetryConfig build() {
            return new RetryConfig(this);
        }
    }
}
