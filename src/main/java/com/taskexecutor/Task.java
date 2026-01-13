package com.taskexecutor;

/**
 * Functional interface representing a task that can be executed and may throw an exception.
 * This is the core abstraction for any work that needs to be executed with retry support.
 *
 * @param <T> The return type of the task
 */
@FunctionalInterface
public interface Task<T> {
    
    /**
     * Executes the task and returns a result.
     *
     * @return The result of the task execution
     * @throws Exception if the task execution fails
     */
    T execute() throws Exception;
}
