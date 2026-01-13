package com.taskexecutor;

/**
 * Strategy interface for implementing different delay mechanisms.
 * Implementations can provide various backoff strategies (linear, exponential, fixed, etc.)
 */
@FunctionalInterface
public interface DelayStrategy {
    
    /**
     * Executes the delay between retry attempts.
     *
     * @param delayMillis The duration to delay in milliseconds
     * @throws InterruptedException if the delay is interrupted
     */
    void delay(long delayMillis) throws InterruptedException;
    
    /**
     * Creates a default delay strategy using Thread.sleep().
     *
     * @return A DelayStrategy that uses Thread.sleep()
     */
    static DelayStrategy defaultStrategy() {
        return Thread::sleep;
    }
}
