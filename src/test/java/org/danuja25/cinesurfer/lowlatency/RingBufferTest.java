package org.danuja25.cinesurfer.lowlatency;

import org.junit.jupiter.api.Test;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for the lock-free RingBuffer.
 */
class RingBufferTest {

    @Test
    void shouldCreateBufferWithPowerOfTwoCapacity() {
        RingBuffer<TestEvent> buffer = new RingBuffer<>(16, TestEvent::new);
        assertEquals(16, buffer.getCapacity());
    }

    @Test
    void shouldRejectNonPowerOfTwoCapacity() {
        assertThrows(IllegalArgumentException.class, () -> new RingBuffer<>(10, TestEvent::new));
    }

    @Test
    void shouldPublishAndConsumeEvents() {
        RingBuffer<TestEvent> buffer = new RingBuffer<>(8, TestEvent::new);

        // Publish 3 events
        for (int i = 0; i < 3; i++) {
            long seq = buffer.claim();
            buffer.get(seq).setValue(i * 10);
            buffer.publish(seq);
        }

        // Consume them
        for (int expected = 0; expected < 3; expected++) {
            assertTrue(buffer.hasAvailable());
            long seq = buffer.nextConsumerSequence();
            assertEquals(expected * 10, buffer.get(seq).getValue());
            buffer.markConsumed(seq);
        }

        assertFalse(buffer.hasAvailable());
    }

    @Test
    void shouldWrapAround() {
        int capacity = 4;
        RingBuffer<TestEvent> buffer = new RingBuffer<>(capacity, TestEvent::new);

        // Fill and drain multiple times
        for (int round = 0; round < 3; round++) {
            for (int i = 0; i < capacity; i++) {
                long seq = buffer.claim();
                buffer.get(seq).setValue(round * 100 + i);
                buffer.publish(seq);
            }

            for (int i = 0; i < capacity; i++) {
                assertTrue(buffer.hasAvailable());
                long seq = buffer.nextConsumerSequence();
                assertEquals(round * 100 + i, buffer.get(seq).getValue());
                buffer.markConsumed(seq);
            }
        }
    }

    @Test
    void shouldHandleConcurrentProducerConsumer() throws InterruptedException {
        int capacity = 1024;
        int eventCount = 10000;
        RingBuffer<TestEvent> buffer = new RingBuffer<>(capacity, TestEvent::new);
        AtomicInteger consumed = new AtomicInteger(0);
        CountDownLatch latch = new CountDownLatch(1);

        // Consumer thread
        Thread consumer = new Thread(() -> {
            int lastValue = -1;
            while (consumed.get() < eventCount) {
                if (buffer.hasAvailable()) {
                    long seq = buffer.nextConsumerSequence();
                    int value = buffer.get(seq).getValue();
                    assertTrue(value > lastValue, "Events must be in order");
                    lastValue = value;
                    buffer.markConsumed(seq);
                    consumed.incrementAndGet();
                }
            }
            latch.countDown();
        });
        consumer.start();

        // Producer (main thread)
        for (int i = 0; i < eventCount; i++) {
            long seq = buffer.claim();
            buffer.get(seq).setValue(i);
            buffer.publish(seq);
        }

        assertTrue(latch.await(5, TimeUnit.SECONDS), "Consumer should complete within timeout");
        assertEquals(eventCount, consumed.get());
    }

    // Simple test event
    static class TestEvent {
        private int value;

        public int getValue() {
            return value;
        }

        public void setValue(int value) {
            this.value = value;
        }
    }
}
