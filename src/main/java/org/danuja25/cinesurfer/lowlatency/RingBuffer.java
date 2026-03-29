package org.danuja25.cinesurfer.lowlatency;

import java.lang.invoke.MethodHandles;
import java.lang.invoke.VarHandle;
import java.util.function.Supplier;

/**
 * A lock-free, GC-free RingBuffer for single-producer, single-consumer
 * scenarios.
 * Uses VarHandle for low-latency memory visibility.
 *
 * @param <T> The type of event stored in the buffer. Must be a mutable,
 *            reusable object.
 */
public class RingBuffer<T> {

    private final T[] buffer;
    private final int capacity;
    private final int mask;

    // Sequence counters
    private volatile long producerSequence = -1;
    private volatile long consumerSequence = -1;

    // VarHandles for memory fences
    private static final VarHandle PRODUCER_SEQUENCE;
    private static final VarHandle CONSUMER_SEQUENCE;

    static {
        try {
            MethodHandles.Lookup lookup = MethodHandles.lookup();
            PRODUCER_SEQUENCE = lookup.findVarHandle(RingBuffer.class, "producerSequence", long.class);
            CONSUMER_SEQUENCE = lookup.findVarHandle(RingBuffer.class, "consumerSequence", long.class);
        } catch (ReflectiveOperationException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    /**
     * Creates a RingBuffer with a fixed capacity.
     *
     * @param capacity     Must be a power of 2.
     * @param eventFactory Factory to pre-allocate events.
     */
    @SuppressWarnings("unchecked")
    public RingBuffer(int capacity, Supplier<T> eventFactory) {
        if (Integer.bitCount(capacity) != 1) {
            throw new IllegalArgumentException("Capacity must be a power of 2");
        }
        this.capacity = capacity;
        this.mask = capacity - 1;
        this.buffer = (T[]) new Object[capacity];

        // Pre-allocate all events (GC-free)
        for (int i = 0; i < capacity; i++) {
            buffer[i] = eventFactory.get();
        }
    }

    /**
     * Claims the next slot for the producer. Blocks if buffer is full.
     *
     * @return The sequence number of the claimed slot.
     */
    public long claim() {
        long nextSequence = producerSequence + 1;
        long wrapPoint = nextSequence - capacity;

        // Spin-wait if the buffer is full (consumer hasn't caught up)
        while (wrapPoint > (long) CONSUMER_SEQUENCE.getAcquire(this)) {
            Thread.onSpinWait();
        }
        return nextSequence;
    }

    /**
     * Gets the event at the given sequence for in-place modification.
     *
     * @param sequence The sequence number.
     * @return The event at the sequence.
     */
    public T get(long sequence) {
        return buffer[(int) (sequence & mask)];
    }

    /**
     * Publishes the event at the given sequence, making it visible to the consumer.
     *
     * @param sequence The sequence number to publish.
     */
    public void publish(long sequence) {
        // Store-release: ensures all writes to the event are visible before the
        // sequence is updated.
        PRODUCER_SEQUENCE.setRelease(this, sequence);
    }

    /**
     * Checks if there are available events for the consumer.
     *
     * @return true if at least one event is available.
     */
    public boolean hasAvailable() {
        return (long) PRODUCER_SEQUENCE.getAcquire(this) > consumerSequence;
    }

    /**
     * Gets the next available sequence for the consumer.
     * Call this only after hasAvailable() returns true.
     *
     * @return The next sequence to consume.
     */
    public long nextConsumerSequence() {
        return consumerSequence + 1;
    }

    /**
     * Marks a sequence as consumed, freeing the slot for the producer.
     *
     * @param sequence The sequence that has been consumed.
     */
    public void markConsumed(long sequence) {
        CONSUMER_SEQUENCE.setRelease(this, sequence);
    }

    public int getCapacity() {
        return capacity;
    }
}
