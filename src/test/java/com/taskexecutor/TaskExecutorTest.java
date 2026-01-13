package com.taskexecutor;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.awaitility.Awaitility.await;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for TaskExecutor class.
 */
@DisplayName("TaskExecutor")
class TaskExecutorTest {
    
    private TaskExecutor executor;
    private SimpleMeterRegistry meterRegistry;
    private TestDelayStrategy delayStrategy;
    
    @BeforeEach
    void setUp() {
        meterRegistry = new SimpleMeterRegistry();
        delayStrategy = new TestDelayStrategy();
    }
    
    @AfterEach
    void tearDown() {
        if (executor != null) {
            executor.close();
        }
    }
    
    /**
     * Test delay strategy that tracks delays without actually sleeping.
     */
    static class TestDelayStrategy implements DelayStrategy {
        private final AtomicInteger delayCount = new AtomicInteger(0);
        private long totalDelayMillis = 0;
        
        @Override
        public void delay(long delayMillis) {
            delayCount.incrementAndGet();
            totalDelayMillis += delayMillis;
        }
        
        int getDelayCount() {
            return delayCount.get();
        }
        
        long getTotalDelayMillis() {
            return totalDelayMillis;
        }
        
        void reset() {
            delayCount.set(0);
            totalDelayMillis = 0;
        }
    }
    
    @Nested
    @DisplayName("Constructor")
    class ConstructorTests {
        
        @Test
        @DisplayName("should create executor with default config")
        void shouldCreateExecutorWithDefaultConfig() {
            executor = new TaskExecutor(RetryConfig.defaultConfig());
            
            assertNotNull(executor);
            assertNotNull(executor.getConfig());
            assertNotNull(executor.getMeterRegistry());
        }
        
        @Test
        @DisplayName("should create executor with custom config")
        void shouldCreateExecutorWithCustomConfig() {
            RetryConfig config = RetryConfig.builder()
                    .maxRetries(5)
                    .initialDelay(Duration.ofMillis(100))
                    .build();
            
            executor = new TaskExecutor(config, meterRegistry, delayStrategy);
            
            assertEquals(config, executor.getConfig());
            assertEquals(meterRegistry, executor.getMeterRegistry());
        }
        
        @Test
        @DisplayName("should throw exception for null config")
        void shouldThrowExceptionForNullConfig() {
            assertThrows(NullPointerException.class, () -> 
                    new TaskExecutor(null));
        }
        
        @Test
        @DisplayName("should throw exception for null meter registry")
        void shouldThrowExceptionForNullMeterRegistry() {
            assertThrows(NullPointerException.class, () -> 
                    new TaskExecutor(RetryConfig.defaultConfig(), null, delayStrategy));
        }
        
        @Test
        @DisplayName("should throw exception for null delay strategy")
        void shouldThrowExceptionForNullDelayStrategy() {
            assertThrows(NullPointerException.class, () -> 
                    new TaskExecutor(RetryConfig.defaultConfig(), meterRegistry, null));
        }
    }
    
    @Nested
    @DisplayName("Execute - Success Scenarios")
    class ExecuteSuccessTests {
        
        @Test
        @DisplayName("should execute successful task without retries")
        void shouldExecuteSuccessfulTaskWithoutRetries() {
            RetryConfig config = RetryConfig.builder()
                    .maxRetries(3)
                    .build();
            executor = new TaskExecutor(config, meterRegistry, delayStrategy);
            
            TaskResult<String> result = executor.execute(() -> "success");
            
            assertTrue(result.isSuccess());
            assertEquals("success", result.getValue().orElse(null));
            assertEquals(1, result.getAttemptsMade());
            assertEquals(0, delayStrategy.getDelayCount());
        }
        
        @Test
        @DisplayName("should execute task returning null successfully")
        void shouldExecuteTaskReturningNullSuccessfully() {
            executor = new TaskExecutor(RetryConfig.defaultConfig(), meterRegistry, delayStrategy);
            
            TaskResult<String> result = executor.execute(() -> null);
            
            assertTrue(result.isSuccess());
            assertTrue(result.getValue().isEmpty());
        }
        
        @Test
        @DisplayName("should execute named task successfully")
        void shouldExecuteNamedTaskSuccessfully() {
            executor = new TaskExecutor(RetryConfig.defaultConfig(), meterRegistry, delayStrategy);
            
            TaskResult<Integer> result = executor.execute(() -> 42, "computation-task");
            
            assertTrue(result.isSuccess());
            assertEquals(42, result.getValue().orElse(0));
        }
    }
    
    @Nested
    @DisplayName("Execute - Retry Scenarios")
    class ExecuteRetryTests {
        
        @Test
        @DisplayName("should retry and succeed on second attempt")
        void shouldRetryAndSucceedOnSecondAttempt() {
            RetryConfig config = RetryConfig.builder()
                    .maxRetries(3)
                    .initialDelay(Duration.ofMillis(100))
                    .delayIncrement(Duration.ofMillis(100))
                    .build();
            executor = new TaskExecutor(config, meterRegistry, delayStrategy);
            
            AtomicInteger attempts = new AtomicInteger(0);
            
            TaskResult<String> result = executor.execute(() -> {
                if (attempts.incrementAndGet() < 2) {
                    throw new RuntimeException("Fail first time");
                }
                return "success";
            });
            
            assertTrue(result.isSuccess());
            assertEquals("success", result.getValue().orElse(null));
            assertEquals(2, result.getAttemptsMade());
            assertEquals(1, delayStrategy.getDelayCount());
        }
        
        @Test
        @DisplayName("should retry multiple times and succeed")
        void shouldRetryMultipleTimesAndSucceed() {
            RetryConfig config = RetryConfig.builder()
                    .maxRetries(5)
                    .initialDelay(Duration.ofMillis(50))
                    .delayIncrement(Duration.ofMillis(50))
                    .build();
            executor = new TaskExecutor(config, meterRegistry, delayStrategy);
            
            AtomicInteger attempts = new AtomicInteger(0);
            
            TaskResult<String> result = executor.execute(() -> {
                if (attempts.incrementAndGet() < 4) {
                    throw new RuntimeException("Fail");
                }
                return "finally";
            });
            
            assertTrue(result.isSuccess());
            assertEquals(4, result.getAttemptsMade());
            assertEquals(3, delayStrategy.getDelayCount());
        }
        
        @Test
        @DisplayName("should apply linear backoff delays correctly")
        void shouldApplyLinearBackoffDelaysCorrectly() {
            RetryConfig config = RetryConfig.builder()
                    .maxRetries(3)
                    .initialDelay(Duration.ofMillis(100))
                    .delayIncrement(Duration.ofMillis(100))
                    .build();
            executor = new TaskExecutor(config, meterRegistry, delayStrategy);
            
            AtomicInteger attempts = new AtomicInteger(0);
            
            executor.execute(() -> {
                if (attempts.incrementAndGet() < 4) {
                    throw new RuntimeException("Fail");
                }
                return "success";
            });
            
            // Delays should be: 100ms (1st retry), 200ms (2nd retry), 300ms (3rd retry)
            assertEquals(3, delayStrategy.getDelayCount());
            assertEquals(600, delayStrategy.getTotalDelayMillis()); // 100 + 200 + 300
        }
    }
    
    @Nested
    @DisplayName("Execute - Failure Scenarios")
    class ExecuteFailureTests {
        
        @Test
        @DisplayName("should fail after exhausting all retries")
        void shouldFailAfterExhaustingAllRetries() {
            RetryConfig config = RetryConfig.builder()
                    .maxRetries(2)
                    .initialDelay(Duration.ofMillis(50))
                    .build();
            executor = new TaskExecutor(config, meterRegistry, delayStrategy);
            
            TaskResult<String> result = executor.execute(() -> {
                throw new RuntimeException("Always fails");
            });
            
            assertTrue(result.isFailure());
            assertEquals(3, result.getAttemptsMade()); // 1 initial + 2 retries
            assertTrue(result.getException().isPresent());
        }
        
        @Test
        @DisplayName("should fail immediately with zero retries")
        void shouldFailImmediatelyWithZeroRetries() {
            RetryConfig config = RetryConfig.builder()
                    .maxRetries(0)
                    .build();
            executor = new TaskExecutor(config, meterRegistry, delayStrategy);
            
            TaskResult<String> result = executor.execute(() -> {
                throw new RuntimeException("Fails");
            });
            
            assertTrue(result.isFailure());
            assertEquals(1, result.getAttemptsMade());
            assertEquals(0, delayStrategy.getDelayCount());
        }
        
        @Test
        @DisplayName("should not retry non-retryable exceptions")
        void shouldNotRetryNonRetryableExceptions() {
            RetryConfig config = RetryConfig.builder()
                    .maxRetries(3)
                    .noRetryOn(IllegalArgumentException.class)
                    .build();
            executor = new TaskExecutor(config, meterRegistry, delayStrategy);
            
            TaskResult<String> result = executor.execute(() -> {
                throw new IllegalArgumentException("Non-retryable");
            });
            
            assertTrue(result.isFailure());
            assertEquals(1, result.getAttemptsMade());
            assertEquals(0, delayStrategy.getDelayCount());
        }
        
        @Test
        @DisplayName("should only retry specified exceptions")
        void shouldOnlyRetrySpecifiedExceptions() {
            RetryConfig config = RetryConfig.builder()
                    .maxRetries(3)
                    .retryOn(IOException.class)
                    .build();
            executor = new TaskExecutor(config, meterRegistry, delayStrategy);
            
            // RuntimeException should not be retried when only IOException is specified
            TaskResult<String> result = executor.execute(() -> {
                throw new RuntimeException("Not an IOException");
            });
            
            assertTrue(result.isFailure());
            assertEquals(1, result.getAttemptsMade());
        }
        
        @Test
        @DisplayName("should handle InterruptedException during task execution")
        void shouldHandleInterruptedExceptionDuringTaskExecution() {
            executor = new TaskExecutor(RetryConfig.defaultConfig(), meterRegistry, delayStrategy);
            
            TaskResult<String> result = executor.execute(() -> {
                throw new InterruptedException("Interrupted");
            });
            
            assertTrue(result.isFailure());
            assertTrue(result.getException().isPresent());
            assertTrue(result.getException().get() instanceof InterruptedException);
            assertTrue(Thread.currentThread().isInterrupted());
            
            // Clear the interrupted status
            Thread.interrupted();
        }
    }
    
    @Nested
    @DisplayName("Execute - Null Handling")
    class ExecuteNullHandlingTests {
        
        @Test
        @DisplayName("should throw exception for null task")
        void shouldThrowExceptionForNullTask() {
            executor = new TaskExecutor(RetryConfig.defaultConfig(), meterRegistry, delayStrategy);
            
            assertThrows(NullPointerException.class, () -> executor.execute(null));
        }
        
        @Test
        @DisplayName("should throw exception for null task name")
        void shouldThrowExceptionForNullTaskName() {
            executor = new TaskExecutor(RetryConfig.defaultConfig(), meterRegistry, delayStrategy);
            
            assertThrows(NullPointerException.class, () -> 
                    executor.execute(() -> "test", null));
        }
    }
    
    @Nested
    @DisplayName("Async Execution")
    class AsyncExecutionTests {
        
        @Test
        @DisplayName("should execute task asynchronously")
        void shouldExecuteTaskAsynchronously() throws Exception {
            executor = new TaskExecutor(RetryConfig.defaultConfig(), meterRegistry, delayStrategy);
            
            CompletableFuture<TaskResult<String>> future = executor.executeAsync(() -> {
                return "async-result";
            });
            
            TaskResult<String> result = future.get(5, TimeUnit.SECONDS);
            
            assertTrue(result.isSuccess());
            assertEquals("async-result", result.getValue().orElse(null));
        }
        
        @Test
        @DisplayName("should execute named task asynchronously")
        void shouldExecuteNamedTaskAsynchronously() throws Exception {
            executor = new TaskExecutor(RetryConfig.defaultConfig(), meterRegistry, delayStrategy);
            
            CompletableFuture<TaskResult<Integer>> future = 
                    executor.executeAsync(() -> 123, "async-computation");
            
            TaskResult<Integer> result = future.get(5, TimeUnit.SECONDS);
            
            assertTrue(result.isSuccess());
            assertEquals(123, result.getValue().orElse(0));
        }
        
        @Test
        @DisplayName("should handle async failures with retries")
        void shouldHandleAsyncFailuresWithRetries() throws Exception {
            RetryConfig config = RetryConfig.builder()
                    .maxRetries(2)
                    .initialDelay(Duration.ofMillis(10))
                    .build();
            executor = new TaskExecutor(config, meterRegistry, delayStrategy);
            
            AtomicInteger attempts = new AtomicInteger(0);
            
            CompletableFuture<TaskResult<String>> future = executor.executeAsync(() -> {
                if (attempts.incrementAndGet() < 2) {
                    throw new RuntimeException("Async fail");
                }
                return "async-success";
            });
            
            TaskResult<String> result = future.get(5, TimeUnit.SECONDS);
            
            assertTrue(result.isSuccess());
            assertEquals(2, result.getAttemptsMade());
        }
        
        @Test
        @DisplayName("should handle async failure after retries exhausted")
        void shouldHandleAsyncFailureAfterRetriesExhausted() throws Exception {
            RetryConfig config = RetryConfig.builder()
                    .maxRetries(1)
                    .initialDelay(Duration.ofMillis(10))
                    .build();
            executor = new TaskExecutor(config, meterRegistry, delayStrategy);
            
            CompletableFuture<TaskResult<String>> future = executor.executeAsync(() -> {
                throw new RuntimeException("Always fails async");
            });
            
            TaskResult<String> result = future.get(5, TimeUnit.SECONDS);
            
            assertTrue(result.isFailure());
            assertEquals(2, result.getAttemptsMade());
        }
        
        @Test
        @DisplayName("should execute multiple async tasks concurrently")
        void shouldExecuteMultipleAsyncTasksConcurrently() {
            executor = new TaskExecutor(RetryConfig.defaultConfig(), meterRegistry, delayStrategy);
            
            CompletableFuture<TaskResult<Integer>> future1 = executor.executeAsync(() -> 1);
            CompletableFuture<TaskResult<Integer>> future2 = executor.executeAsync(() -> 2);
            CompletableFuture<TaskResult<Integer>> future3 = executor.executeAsync(() -> 3);
            
            await().atMost(5, TimeUnit.SECONDS).until(() -> 
                    future1.isDone() && future2.isDone() && future3.isDone());
            
            try {
                assertEquals(1, future1.get().getValue().orElse(0));
                assertEquals(2, future2.get().getValue().orElse(0));
                assertEquals(3, future3.get().getValue().orElse(0));
            } catch (InterruptedException | ExecutionException e) {
                fail("Unexpected exception: " + e.getMessage());
            }
        }
    }
    
    @Nested
    @DisplayName("Metrics")
    class MetricsTests {
        
        @Test
        @DisplayName("should track execution count")
        void shouldTrackExecutionCount() {
            executor = new TaskExecutor(RetryConfig.defaultConfig(), meterRegistry, delayStrategy);
            
            executor.execute(() -> "test");
            executor.execute(() -> "test2");
            
            assertEquals(2, executor.getExecutionCount());
        }
        
        @Test
        @DisplayName("should track success count")
        void shouldTrackSuccessCount() {
            executor = new TaskExecutor(RetryConfig.defaultConfig(), meterRegistry, delayStrategy);
            
            executor.execute(() -> "success1");
            executor.execute(() -> "success2");
            
            assertEquals(2, executor.getSuccessCount());
        }
        
        @Test
        @DisplayName("should track failure count")
        void shouldTrackFailureCount() {
            RetryConfig config = RetryConfig.builder().maxRetries(0).build();
            executor = new TaskExecutor(config, meterRegistry, delayStrategy);
            
            executor.execute(() -> { throw new RuntimeException("fail1"); });
            executor.execute(() -> { throw new RuntimeException("fail2"); });
            
            assertEquals(2, executor.getFailureCount());
        }
        
        @Test
        @DisplayName("should track retry count")
        void shouldTrackRetryCount() {
            RetryConfig config = RetryConfig.builder()
                    .maxRetries(2)
                    .initialDelay(Duration.ofMillis(10))
                    .build();
            executor = new TaskExecutor(config, meterRegistry, delayStrategy);
            
            AtomicInteger attempts = new AtomicInteger(0);
            executor.execute(() -> {
                if (attempts.incrementAndGet() < 3) {
                    throw new RuntimeException("retry");
                }
                return "done";
            });
            
            assertEquals(2, executor.getRetryCount());
        }
        
        @Test
        @DisplayName("should count executions including retries")
        void shouldCountExecutionsIncludingRetries() {
            RetryConfig config = RetryConfig.builder()
                    .maxRetries(2)
                    .initialDelay(Duration.ofMillis(10))
                    .build();
            executor = new TaskExecutor(config, meterRegistry, delayStrategy);
            
            executor.execute(() -> { throw new RuntimeException("always fail"); });
            
            // Initial attempt + 2 retries = 3 executions
            assertEquals(3, executor.getExecutionCount());
        }
    }
    
    @Nested
    @DisplayName("Close")
    class CloseTests {
        
        @Test
        @DisplayName("should close executor without error")
        void shouldCloseExecutorWithoutError() {
            executor = new TaskExecutor(RetryConfig.defaultConfig(), meterRegistry, delayStrategy);
            
            assertDoesNotThrow(() -> executor.close());
        }
        
        @Test
        @DisplayName("should be usable as try-with-resources")
        void shouldBeUsableAsTryWithResources() {
            assertDoesNotThrow(() -> {
                try (TaskExecutor autoClosingExecutor = 
                        new TaskExecutor(RetryConfig.defaultConfig(), meterRegistry, delayStrategy)) {
                    autoClosingExecutor.execute(() -> "test");
                }
            });
        }
    }
    
    @Nested
    @DisplayName("Delay Strategy Interruption")
    class DelayInterruptionTests {
        
        @Test
        @DisplayName("should handle interruption during delay")
        void shouldHandleInterruptionDuringDelay() {
            DelayStrategy interruptingDelay = delayMillis -> {
                throw new InterruptedException("Delay interrupted");
            };
            
            RetryConfig config = RetryConfig.builder()
                    .maxRetries(3)
                    .initialDelay(Duration.ofMillis(100))
                    .build();
            executor = new TaskExecutor(config, meterRegistry, interruptingDelay);
            
            AtomicInteger attempts = new AtomicInteger(0);
            
            TaskResult<String> result = executor.execute(() -> {
                attempts.incrementAndGet();
                throw new RuntimeException("Fail to trigger retry");
            });
            
            assertTrue(result.isFailure());
            assertTrue(result.getException().isPresent());
            assertTrue(result.getException().get() instanceof InterruptedException);
            
            // Clear the interrupted status
            Thread.interrupted();
        }
    }
}
