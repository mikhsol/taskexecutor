package com.taskexecutor;

/**
 * Exception thrown when a task execution fails after all retry attempts.
 */
public class TaskExecutionException extends Exception {
    
    private static final long serialVersionUID = 1L;
    
    /**
     * Creates a new TaskExecutionException with a message.
     *
     * @param message The error message
     */
    public TaskExecutionException(String message) {
        super(message);
    }
    
    /**
     * Creates a new TaskExecutionException with a message and cause.
     *
     * @param message The error message
     * @param cause The underlying cause
     */
    public TaskExecutionException(String message, Throwable cause) {
        super(message, cause);
    }
}
