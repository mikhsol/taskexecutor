package com.taskexecutor;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.io.IOException;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for RetryConfig class.
 */
@DisplayName("RetryConfig")
class RetryConfigTest {
    
    @Nested
    @DisplayName("Builder")
    class BuilderTests {
        
        @Test
        @DisplayName("should create config with default values")
        void shouldCreateConfigWithDefaultValues() {
            RetryConfig config = RetryConfig.defaultConfig();
            
            assertEquals(RetryConfig.DEFAULT_MAX_RETRIES, config.getMaxRetries());
            assertEquals(RetryConfig.DEFAULT_INITIAL_DELAY, config.getInitialDelay());
            assertEquals(RetryConfig.DEFAULT_DELAY_INCREMENT, config.getDelayIncrement());
            assertEquals(RetryConfig.DEFAULT_MAX_DELAY, config.getMaxDelay());
            assertTrue(config.getRetryableExceptions().isEmpty());
            assertTrue(config.getNonRetryableExceptions().isEmpty());
        }
        
        @Test
        @DisplayName("should create config with custom max retries")
        void shouldCreateConfigWithCustomMaxRetries() {
            RetryConfig config = RetryConfig.builder()
                    .maxRetries(5)
                    .build();
            
            assertEquals(5, config.getMaxRetries());
        }
        
        @Test
        @DisplayName("should create config with zero retries")
        void shouldCreateConfigWithZeroRetries() {
            RetryConfig config = RetryConfig.builder()
                    .maxRetries(0)
                    .build();
            
            assertEquals(0, config.getMaxRetries());
        }
        
        @Test
        @DisplayName("should throw exception for negative max retries")
        void shouldThrowExceptionForNegativeMaxRetries() {
            assertThrows(IllegalArgumentException.class, () -> 
                    RetryConfig.builder().maxRetries(-1));
        }
        
        @Test
        @DisplayName("should create config with custom initial delay")
        void shouldCreateConfigWithCustomInitialDelay() {
            Duration customDelay = Duration.ofMillis(500);
            RetryConfig config = RetryConfig.builder()
                    .initialDelay(customDelay)
                    .build();
            
            assertEquals(customDelay, config.getInitialDelay());
        }
        
        @Test
        @DisplayName("should throw exception for null initial delay")
        void shouldThrowExceptionForNullInitialDelay() {
            assertThrows(NullPointerException.class, () -> 
                    RetryConfig.builder().initialDelay(null));
        }
        
        @Test
        @DisplayName("should throw exception for negative initial delay")
        void shouldThrowExceptionForNegativeInitialDelay() {
            assertThrows(IllegalArgumentException.class, () -> 
                    RetryConfig.builder().initialDelay(Duration.ofMillis(-100)));
        }
        
        @Test
        @DisplayName("should create config with custom delay increment")
        void shouldCreateConfigWithCustomDelayIncrement() {
            Duration customIncrement = Duration.ofMillis(200);
            RetryConfig config = RetryConfig.builder()
                    .delayIncrement(customIncrement)
                    .build();
            
            assertEquals(customIncrement, config.getDelayIncrement());
        }
        
        @Test
        @DisplayName("should throw exception for null delay increment")
        void shouldThrowExceptionForNullDelayIncrement() {
            assertThrows(NullPointerException.class, () -> 
                    RetryConfig.builder().delayIncrement(null));
        }
        
        @Test
        @DisplayName("should throw exception for negative delay increment")
        void shouldThrowExceptionForNegativeDelayIncrement() {
            assertThrows(IllegalArgumentException.class, () -> 
                    RetryConfig.builder().delayIncrement(Duration.ofMillis(-50)));
        }
        
        @Test
        @DisplayName("should create config with custom max delay")
        void shouldCreateConfigWithCustomMaxDelay() {
            Duration customMaxDelay = Duration.ofMinutes(10);
            RetryConfig config = RetryConfig.builder()
                    .maxDelay(customMaxDelay)
                    .build();
            
            assertEquals(customMaxDelay, config.getMaxDelay());
        }
        
        @Test
        @DisplayName("should throw exception for null max delay")
        void shouldThrowExceptionForNullMaxDelay() {
            assertThrows(NullPointerException.class, () -> 
                    RetryConfig.builder().maxDelay(null));
        }
        
        @Test
        @DisplayName("should throw exception for negative max delay")
        void shouldThrowExceptionForNegativeMaxDelay() {
            assertThrows(IllegalArgumentException.class, () -> 
                    RetryConfig.builder().maxDelay(Duration.ofMillis(-100)));
        }
        
        @Test
        @DisplayName("should create config with retryable exceptions")
        void shouldCreateConfigWithRetryableExceptions() {
            RetryConfig config = RetryConfig.builder()
                    .retryOn(IOException.class)
                    .retryOn(RuntimeException.class)
                    .build();
            
            assertEquals(2, config.getRetryableExceptions().size());
            assertTrue(config.getRetryableExceptions().contains(IOException.class));
            assertTrue(config.getRetryableExceptions().contains(RuntimeException.class));
        }
        
        @Test
        @DisplayName("should throw exception for null retryable exception")
        void shouldThrowExceptionForNullRetryableException() {
            assertThrows(NullPointerException.class, () -> 
                    RetryConfig.builder().retryOn(null));
        }
        
        @Test
        @DisplayName("should create config with non-retryable exceptions")
        void shouldCreateConfigWithNonRetryableExceptions() {
            RetryConfig config = RetryConfig.builder()
                    .noRetryOn(IllegalArgumentException.class)
                    .build();
            
            assertEquals(1, config.getNonRetryableExceptions().size());
            assertTrue(config.getNonRetryableExceptions().contains(IllegalArgumentException.class));
        }
        
        @Test
        @DisplayName("should throw exception for null non-retryable exception")
        void shouldThrowExceptionForNullNonRetryableException() {
            assertThrows(NullPointerException.class, () -> 
                    RetryConfig.builder().noRetryOn(null));
        }
    }
    
    @Nested
    @DisplayName("calculateDelay")
    class CalculateDelayTests {
        
        @Test
        @DisplayName("should calculate first attempt delay correctly")
        void shouldCalculateFirstAttemptDelay() {
            RetryConfig config = RetryConfig.builder()
                    .initialDelay(Duration.ofSeconds(1))
                    .delayIncrement(Duration.ofSeconds(1))
                    .build();
            
            Duration delay = config.calculateDelay(1);
            
            assertEquals(Duration.ofSeconds(1), delay);
        }
        
        @Test
        @DisplayName("should calculate linear backoff correctly")
        void shouldCalculateLinearBackoff() {
            RetryConfig config = RetryConfig.builder()
                    .initialDelay(Duration.ofSeconds(1))
                    .delayIncrement(Duration.ofSeconds(1))
                    .build();
            
            assertEquals(Duration.ofSeconds(1), config.calculateDelay(1));
            assertEquals(Duration.ofSeconds(2), config.calculateDelay(2));
            assertEquals(Duration.ofSeconds(3), config.calculateDelay(3));
            assertEquals(Duration.ofSeconds(4), config.calculateDelay(4));
        }
        
        @Test
        @DisplayName("should calculate linear backoff with custom increment")
        void shouldCalculateLinearBackoffWithCustomIncrement() {
            RetryConfig config = RetryConfig.builder()
                    .initialDelay(Duration.ofMillis(100))
                    .delayIncrement(Duration.ofMillis(200))
                    .build();
            
            assertEquals(Duration.ofMillis(100), config.calculateDelay(1));
            assertEquals(Duration.ofMillis(300), config.calculateDelay(2));
            assertEquals(Duration.ofMillis(500), config.calculateDelay(3));
        }
        
        @Test
        @DisplayName("should cap delay at max delay")
        void shouldCapDelayAtMaxDelay() {
            RetryConfig config = RetryConfig.builder()
                    .initialDelay(Duration.ofSeconds(1))
                    .delayIncrement(Duration.ofSeconds(1))
                    .maxDelay(Duration.ofSeconds(3))
                    .build();
            
            assertEquals(Duration.ofSeconds(1), config.calculateDelay(1));
            assertEquals(Duration.ofSeconds(2), config.calculateDelay(2));
            assertEquals(Duration.ofSeconds(3), config.calculateDelay(3));
            assertEquals(Duration.ofSeconds(3), config.calculateDelay(4)); // Capped
            assertEquals(Duration.ofSeconds(3), config.calculateDelay(100)); // Capped
        }
        
        @Test
        @DisplayName("should throw exception for zero attempt number")
        void shouldThrowExceptionForZeroAttemptNumber() {
            RetryConfig config = RetryConfig.defaultConfig();
            
            assertThrows(IllegalArgumentException.class, () -> config.calculateDelay(0));
        }
        
        @Test
        @DisplayName("should throw exception for negative attempt number")
        void shouldThrowExceptionForNegativeAttemptNumber() {
            RetryConfig config = RetryConfig.defaultConfig();
            
            assertThrows(IllegalArgumentException.class, () -> config.calculateDelay(-1));
        }
        
        @Test
        @DisplayName("should handle zero increment (fixed delay)")
        void shouldHandleZeroIncrement() {
            RetryConfig config = RetryConfig.builder()
                    .initialDelay(Duration.ofSeconds(2))
                    .delayIncrement(Duration.ZERO)
                    .build();
            
            assertEquals(Duration.ofSeconds(2), config.calculateDelay(1));
            assertEquals(Duration.ofSeconds(2), config.calculateDelay(2));
            assertEquals(Duration.ofSeconds(2), config.calculateDelay(5));
        }
    }
    
    @Nested
    @DisplayName("isRetryable")
    class IsRetryableTests {
        
        @Test
        @DisplayName("should return false for null throwable")
        void shouldReturnFalseForNullThrowable() {
            RetryConfig config = RetryConfig.defaultConfig();
            
            assertFalse(config.isRetryable(null));
        }
        
        @Test
        @DisplayName("should return true for any exception when no exceptions specified")
        void shouldReturnTrueForAnyExceptionWhenNoExceptionsSpecified() {
            RetryConfig config = RetryConfig.defaultConfig();
            
            assertTrue(config.isRetryable(new RuntimeException()));
            assertTrue(config.isRetryable(new IOException()));
            assertTrue(config.isRetryable(new IllegalArgumentException()));
        }
        
        @Test
        @DisplayName("should return true only for specified retryable exceptions")
        void shouldReturnTrueOnlyForSpecifiedRetryableExceptions() {
            RetryConfig config = RetryConfig.builder()
                    .retryOn(IOException.class)
                    .build();
            
            assertTrue(config.isRetryable(new IOException()));
            assertFalse(config.isRetryable(new RuntimeException()));
        }
        
        @Test
        @DisplayName("should return true for subclasses of retryable exceptions")
        void shouldReturnTrueForSubclassesOfRetryableExceptions() {
            RetryConfig config = RetryConfig.builder()
                    .retryOn(RuntimeException.class)
                    .build();
            
            assertTrue(config.isRetryable(new RuntimeException()));
            assertTrue(config.isRetryable(new IllegalArgumentException())); // Subclass
            assertTrue(config.isRetryable(new NullPointerException())); // Subclass
        }
        
        @Test
        @DisplayName("should return false for non-retryable exceptions")
        void shouldReturnFalseForNonRetryableExceptions() {
            RetryConfig config = RetryConfig.builder()
                    .noRetryOn(IllegalArgumentException.class)
                    .build();
            
            assertFalse(config.isRetryable(new IllegalArgumentException()));
            assertTrue(config.isRetryable(new RuntimeException()));
        }
        
        @Test
        @DisplayName("non-retryable should take precedence over retryable")
        void nonRetryableShouldTakePrecedenceOverRetryable() {
            RetryConfig config = RetryConfig.builder()
                    .retryOn(RuntimeException.class)
                    .noRetryOn(IllegalArgumentException.class)
                    .build();
            
            assertTrue(config.isRetryable(new RuntimeException()));
            assertFalse(config.isRetryable(new IllegalArgumentException())); // Non-retryable wins
        }
        
        @Test
        @DisplayName("should handle exception hierarchy for non-retryable")
        void shouldHandleExceptionHierarchyForNonRetryable() {
            RetryConfig config = RetryConfig.builder()
                    .noRetryOn(RuntimeException.class)
                    .build();
            
            assertFalse(config.isRetryable(new RuntimeException()));
            assertFalse(config.isRetryable(new IllegalArgumentException())); // Subclass excluded
            assertTrue(config.isRetryable(new IOException())); // Not a RuntimeException
        }
    }
    
    @Nested
    @DisplayName("toString")
    class ToStringTests {
        
        @Test
        @DisplayName("should return meaningful string representation")
        void shouldReturnMeaningfulStringRepresentation() {
            RetryConfig config = RetryConfig.builder()
                    .maxRetries(5)
                    .initialDelay(Duration.ofSeconds(2))
                    .build();
            
            String result = config.toString();
            
            assertTrue(result.contains("maxRetries=5"));
            assertTrue(result.contains("RetryConfig"));
        }
    }
}
