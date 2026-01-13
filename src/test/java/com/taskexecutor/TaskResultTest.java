package com.taskexecutor;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for TaskResult class.
 */
@DisplayName("TaskResult")
class TaskResultTest {
    
    @Nested
    @DisplayName("Success Result")
    class SuccessResultTests {
        
        @Test
        @DisplayName("should create successful result with value")
        void shouldCreateSuccessfulResultWithValue() {
            Instant start = Instant.now();
            Instant end = start.plusSeconds(1);
            Duration duration = Duration.between(start, end);
            
            TaskResult<String> result = TaskResult.success("test-value", 1, duration, start, end);
            
            assertTrue(result.isSuccess());
            assertFalse(result.isFailure());
            assertTrue(result.getValue().isPresent());
            assertEquals("test-value", result.getValue().get());
            assertTrue(result.getException().isEmpty());
        }
        
        @Test
        @DisplayName("should create successful result with null value")
        void shouldCreateSuccessfulResultWithNullValue() {
            Instant start = Instant.now();
            Instant end = start.plusSeconds(1);
            Duration duration = Duration.between(start, end);
            
            TaskResult<String> result = TaskResult.success(null, 1, duration, start, end);
            
            assertTrue(result.isSuccess());
            assertTrue(result.getValue().isEmpty());
        }
        
        @Test
        @DisplayName("should store attempt count correctly")
        void shouldStoreAttemptCountCorrectly() {
            Instant start = Instant.now();
            Instant end = start.plusSeconds(1);
            Duration duration = Duration.between(start, end);
            
            TaskResult<Integer> result = TaskResult.success(42, 3, duration, start, end);
            
            assertEquals(3, result.getAttemptsMade());
        }
        
        @Test
        @DisplayName("should store duration correctly")
        void shouldStoreDurationCorrectly() {
            Instant start = Instant.now();
            Instant end = start.plusSeconds(5);
            Duration duration = Duration.between(start, end);
            
            TaskResult<String> result = TaskResult.success("value", 1, duration, start, end);
            
            assertEquals(duration, result.getTotalDuration());
            assertEquals(start, result.getStartTime());
            assertEquals(end, result.getEndTime());
        }
        
        @Test
        @DisplayName("getOrThrow should return value for success")
        void getOrThrowShouldReturnValueForSuccess() throws TaskExecutionException {
            Instant start = Instant.now();
            Instant end = start.plusSeconds(1);
            Duration duration = Duration.between(start, end);
            
            TaskResult<String> result = TaskResult.success("success-value", 1, duration, start, end);
            
            assertEquals("success-value", result.getOrThrow());
        }
        
        @Test
        @DisplayName("getOrDefault should return value for success")
        void getOrDefaultShouldReturnValueForSuccess() {
            Instant start = Instant.now();
            Instant end = start.plusSeconds(1);
            Duration duration = Duration.between(start, end);
            
            TaskResult<String> result = TaskResult.success("actual-value", 1, duration, start, end);
            
            assertEquals("actual-value", result.getOrDefault("default"));
        }
    }
    
    @Nested
    @DisplayName("Failure Result")
    class FailureResultTests {
        
        @Test
        @DisplayName("should create failed result with exception")
        void shouldCreateFailedResultWithException() {
            Instant start = Instant.now();
            Instant end = start.plusSeconds(1);
            Duration duration = Duration.between(start, end);
            RuntimeException exception = new RuntimeException("test error");
            
            TaskResult<String> result = TaskResult.failure(exception, 3, duration, start, end);
            
            assertFalse(result.isSuccess());
            assertTrue(result.isFailure());
            assertTrue(result.getValue().isEmpty());
            assertTrue(result.getException().isPresent());
            assertEquals(exception, result.getException().get());
        }
        
        @Test
        @DisplayName("should store attempt count for failure")
        void shouldStoreAttemptCountForFailure() {
            Instant start = Instant.now();
            Instant end = start.plusSeconds(1);
            Duration duration = Duration.between(start, end);
            
            TaskResult<String> result = TaskResult.failure(new RuntimeException(), 5, duration, start, end);
            
            assertEquals(5, result.getAttemptsMade());
        }
        
        @Test
        @DisplayName("getOrThrow should throw TaskExecutionException for failure")
        void getOrThrowShouldThrowTaskExecutionExceptionForFailure() {
            Instant start = Instant.now();
            Instant end = start.plusSeconds(1);
            Duration duration = Duration.between(start, end);
            RuntimeException cause = new RuntimeException("original error");
            
            TaskResult<String> result = TaskResult.failure(cause, 3, duration, start, end);
            
            TaskExecutionException thrown = assertThrows(TaskExecutionException.class, result::getOrThrow);
            assertEquals(cause, thrown.getCause());
            assertTrue(thrown.getMessage().contains("3 attempts"));
        }
        
        @Test
        @DisplayName("getOrDefault should return default for failure")
        void getOrDefaultShouldReturnDefaultForFailure() {
            Instant start = Instant.now();
            Instant end = start.plusSeconds(1);
            Duration duration = Duration.between(start, end);
            
            TaskResult<String> result = TaskResult.failure(new RuntimeException(), 1, duration, start, end);
            
            assertEquals("default-value", result.getOrDefault("default-value"));
        }
    }
    
    @Nested
    @DisplayName("toString")
    class ToStringTests {
        
        @Test
        @DisplayName("should return meaningful string for success")
        void shouldReturnMeaningfulStringForSuccess() {
            Instant start = Instant.now();
            Instant end = start.plusSeconds(1);
            Duration duration = Duration.between(start, end);
            
            TaskResult<String> result = TaskResult.success("test", 2, duration, start, end);
            
            String str = result.toString();
            assertTrue(str.contains("success=true"));
            assertTrue(str.contains("attemptsMade=2"));
            assertTrue(str.contains("test"));
        }
        
        @Test
        @DisplayName("should return meaningful string for failure")
        void shouldReturnMeaningfulStringForFailure() {
            Instant start = Instant.now();
            Instant end = start.plusSeconds(1);
            Duration duration = Duration.between(start, end);
            
            TaskResult<String> result = TaskResult.failure(new IllegalStateException(), 3, duration, start, end);
            
            String str = result.toString();
            assertTrue(str.contains("success=false"));
            assertTrue(str.contains("attemptsMade=3"));
            assertTrue(str.contains("IllegalStateException"));
        }
    }
}
