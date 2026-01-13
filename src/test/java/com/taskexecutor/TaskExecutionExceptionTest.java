package com.taskexecutor;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for TaskExecutionException class.
 */
@DisplayName("TaskExecutionException")
class TaskExecutionExceptionTest {
    
    @Test
    @DisplayName("should create exception with message")
    void shouldCreateExceptionWithMessage() {
        TaskExecutionException exception = new TaskExecutionException("Test message");
        
        assertEquals("Test message", exception.getMessage());
        assertNull(exception.getCause());
    }
    
    @Test
    @DisplayName("should create exception with message and cause")
    void shouldCreateExceptionWithMessageAndCause() {
        RuntimeException cause = new RuntimeException("Original error");
        TaskExecutionException exception = new TaskExecutionException("Task failed", cause);
        
        assertEquals("Task failed", exception.getMessage());
        assertEquals(cause, exception.getCause());
    }
    
    @Test
    @DisplayName("should be throwable")
    void shouldBeThrowable() {
        TaskExecutionException exception = new TaskExecutionException("Error");
        
        assertThrows(TaskExecutionException.class, () -> {
            throw exception;
        });
    }
    
    @Test
    @DisplayName("should be catchable as Exception")
    void shouldBeCatchableAsException() {
        try {
            throw new TaskExecutionException("Test");
        } catch (Exception e) {
            assertTrue(e instanceof TaskExecutionException);
        }
    }
}
