package com.taskexecutor.example;

import com.taskexecutor.*;

import java.time.Duration;
import java.util.Random;

/**
 * Example application demonstrating the TaskExecutor with linear backoff retry.
 */
public class TaskExecutorExample {
    
    private static final Random random = new Random();
    
    public static void main(String[] args) {
        System.out.println("=== Task Executor with Linear Backoff Example ===\n");
        
        // Create retry configuration with linear backoff
        RetryConfig config = RetryConfig.builder()
                .maxRetries(3)
                .initialDelay(Duration.ofMillis(500))
                .delayIncrement(Duration.ofMillis(500))
                .maxDelay(Duration.ofSeconds(5))
                .build();
        
        System.out.println("Configuration: " + config);
        System.out.println();
        
        try (TaskExecutor executor = new TaskExecutor(config)) {
            
            // Example 1: Successful task
            System.out.println("--- Example 1: Successful Task ---");
            TaskResult<String> result1 = executor.execute(() -> {
                System.out.println("  Executing task...");
                return "Hello, World!";
            }, "greeting-task");
            
            System.out.println("  Result: " + result1.getValue().orElse("N/A"));
            System.out.println("  Attempts: " + result1.getAttemptsMade());
            System.out.println("  Duration: " + result1.getTotalDuration().toMillis() + "ms");
            System.out.println();
            
            // Example 2: Task that fails then succeeds
            System.out.println("--- Example 2: Flaky Task (fails twice, then succeeds) ---");
            final int[] attemptCounter = {0};
            
            TaskResult<Integer> result2 = executor.execute(() -> {
                attemptCounter[0]++;
                System.out.println("  Attempt " + attemptCounter[0] + "...");
                
                if (attemptCounter[0] < 3) {
                    throw new RuntimeException("Simulated failure " + attemptCounter[0]);
                }
                return 42;
            }, "flaky-task");
            
            System.out.println("  Success: " + result2.isSuccess());
            System.out.println("  Result: " + result2.getValue().orElse(0));
            System.out.println("  Total attempts: " + result2.getAttemptsMade());
            System.out.println("  Duration: " + result2.getTotalDuration().toMillis() + "ms");
            System.out.println();
            
            // Example 3: Task that always fails
            System.out.println("--- Example 3: Always Failing Task ---");
            TaskResult<String> result3 = executor.execute(() -> {
                System.out.println("  Attempting...");
                throw new RuntimeException("Always fails!");
            }, "failing-task");
            
            System.out.println("  Success: " + result3.isSuccess());
            System.out.println("  Exception: " + result3.getException()
                    .map(e -> e.getClass().getSimpleName() + ": " + e.getMessage())
                    .orElse("N/A"));
            System.out.println("  Attempts: " + result3.getAttemptsMade());
            System.out.println();
            
            // Example 4: Using getOrDefault
            System.out.println("--- Example 4: Using Default Value ---");
            String value = result3.getOrDefault("Default Value");
            System.out.println("  Value: " + value);
            System.out.println();
            
            // Print metrics
            System.out.println("=== Metrics Summary ===");
            System.out.println("  Total executions: " + (int) executor.getExecutionCount());
            System.out.println("  Successful: " + (int) executor.getSuccessCount());
            System.out.println("  Failed: " + (int) executor.getFailureCount());
            System.out.println("  Retries: " + (int) executor.getRetryCount());
            
        } catch (Exception e) {
            System.err.println("Error: " + e.getMessage());
        }
    }
}
