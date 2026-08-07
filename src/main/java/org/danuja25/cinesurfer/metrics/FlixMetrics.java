package org.danuja25.cinesurfer.metrics;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.springframework.stereotype.Component;

import java.util.concurrent.atomic.AtomicLong;

@Component
public class FlixMetrics {

    private final MeterRegistry meterRegistry;
    private final Counter flixProcessedCounter;
    private final Timer imdbLookupTimer;
    private final AtomicLong activeJobs = new AtomicLong(0);

    public FlixMetrics(MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;
        this.flixProcessedCounter = Counter.builder("flix.processed")
                .description("Number of flix items processed")
                .register(meterRegistry);
        this.imdbLookupTimer = Timer.builder("imdb.lookup.duration")
                .description("Time taken for IMDb lookups")
                .register(meterRegistry);
        Gauge.builder("mapping.jobs.active", activeJobs, aj -> (double) aj.get())
                .description("Number of active mapping jobs")
                .register(meterRegistry);
    }

    public void incrementProcessedFlix() {
        flixProcessedCounter.increment();
    }

    public Timer.Sample startImdbLookupTimer() {
        return Timer.start(meterRegistry);
    }

    public void recordImdbLookup(Timer.Sample sample) {
        sample.stop(imdbLookupTimer);
    }

    public void incrementActiveJobs() {
        activeJobs.incrementAndGet();
    }

    public void decrementActiveJobs() {
        activeJobs.updateAndGet(current -> Math.max(0, current - 1));
    }
}
