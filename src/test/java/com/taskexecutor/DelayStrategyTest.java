package com.taskexecutor;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for DelayStrategy interface.
 */
@DisplayName("DelayStrategy")
class DelayStrategyTest {
    
    @Test
    @DisplayName("should create default strategy that sleeps")
    void shouldCreateDefaultStrategyThatSleeps() throws InterruptedException {
        DelayStrategy strategy = DelayStrategy.defaultStrategy();
        
        long start = System.currentTimeMillis();
        strategy.delay(50);
        long elapsed = System.currentTimeMillis() - start;
        
        assertTrue(elapsed >= 45, "Expected at least 45ms delay, got " + elapsed);
    }
    
    @Test
    @DisplayName("should allow custom delay implementation")
    void shouldAllowCustomDelayImplementation() throws InterruptedException {
        AtomicLong capturedDelay = new AtomicLong(0);
        
        DelayStrategy customStrategy = delayMillis -> {
            capturedDelay.set(delayMillis);
            // No actual sleep - useful for testing
        };
        
        customStrategy.delay(1000);
        
        assertEquals(1000, capturedDelay.get());
    }
    
    @Test
    @DisplayName("should handle zero delay")
    void shouldHandleZeroDelay() throws InterruptedException {
        DelayStrategy strategy = DelayStrategy.defaultStrategy();
        
        assertDoesNotThrow(() -> strategy.delay(0));
    }
    
    @Test
    @DisplayName("default strategy should be interruptible")
    void defaultStrategyShouldBeInterruptible() {
        DelayStrategy strategy = DelayStrategy.defaultStrategy();
        
        Thread testThread = new Thread(() -> {
            assertThrows(InterruptedException.class, () -> strategy.delay(10000));
        });
        
        testThread.start();
        
        // Give the thread time to start sleeping
        try {
            Thread.sleep(50);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        
        testThread.interrupt();
        
        try {
            testThread.join(1000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        
        assertFalse(testThread.isAlive(), "Thread should have been interrupted");
    }
}
