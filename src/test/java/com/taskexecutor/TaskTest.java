package com.taskexecutor;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for Task interface.
 */
@DisplayName("Task")
class TaskTest {
    
    @Test
    @DisplayName("should execute task and return result")
    void shouldExecuteTaskAndReturnResult() throws Exception {
        Task<String> task = () -> "Hello, World!";
        
        String result = task.execute();
        
        assertEquals("Hello, World!", result);
    }
    
    @Test
    @DisplayName("should execute task returning null")
    void shouldExecuteTaskReturningNull() throws Exception {
        Task<String> task = () -> null;
        
        String result = task.execute();
        
        assertNull(result);
    }
    
    @Test
    @DisplayName("should execute task with computation")
    void shouldExecuteTaskWithComputation() throws Exception {
        Task<Integer> task = () -> {
            int sum = 0;
            for (int i = 1; i <= 10; i++) {
                sum += i;
            }
            return sum;
        };
        
        Integer result = task.execute();
        
        assertEquals(55, result);
    }
    
    @Test
    @DisplayName("should propagate exceptions")
    void shouldPropagateExceptions() {
        Task<String> task = () -> {
            throw new IllegalStateException("Task failed");
        };
        
        assertThrows(IllegalStateException.class, task::execute);
    }
    
    @Test
    @DisplayName("should propagate checked exceptions")
    void shouldPropagateCheckedExceptions() {
        Task<String> task = () -> {
            throw new Exception("Checked exception");
        };
        
        assertThrows(Exception.class, task::execute);
    }
    
    @Test
    @DisplayName("should be usable as lambda")
    void shouldBeUsableAsLambda() throws Exception {
        Task<String> task = String::new;
        
        assertNotNull(task.execute());
    }
    
    @Test
    @DisplayName("should capture variables in closure")
    void shouldCaptureVariablesInClosure() throws Exception {
        String prefix = "Result: ";
        int value = 42;
        
        Task<String> task = () -> prefix + value;
        
        assertEquals("Result: 42", task.execute());
    }
}
