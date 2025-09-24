package org.danuja25.cinesurfer.metrics;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.springframework.stereotype.Component;

@Component
public class FlixMetrics {

    private final MeterRegistry meterRegistry;
    private final Counter flixProcessedCounter;
    private final Timer imdbLookupTimer;
    private final Gauge activeMappingJobs;
    private volatile double activeJobs;

    public FlixMetrics(MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;
        this.flixProcessedCounter = Counter.builder("flix.processed")
                .description("Number of flix items processed")
                .register(meterRegistry);
        this.imdbLookupTimer = Timer.builder("imdb.lookup.duration")
                .description("Time taken for IMDb lookups")
                .register(meterRegistry);
        this.activeMappingJobs = Gauge.builder("mapping.jobs.active", this, FlixMetrics::getActiveMappingJobs)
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
        activeJobs++;
    }

    public void decrementActiveJobs() {
        activeJobs = Math.max(0, activeJobs - 1);
    }

    private double getActiveMappingJobs() {
        return activeJobs;
    }
}
