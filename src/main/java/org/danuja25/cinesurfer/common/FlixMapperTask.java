package org.danuja25.cinesurfer.common;

import org.quartz.JobDetail;
import org.quartz.SimpleScheduleBuilder;
import org.quartz.Trigger;
import org.quartz.TriggerBuilder;

public class FlixMapperTask implements MapperTask{
    final int intervalInSeconds;

    public FlixMapperTask(final Integer intervalInSeconds) {
        this.intervalInSeconds = intervalInSeconds;
    }

    private Trigger createTrigger() {
        final var scheduleBuilder = SimpleScheduleBuilder.simpleSchedule()
                .withIntervalInSeconds(intervalInSeconds)
                .withMisfireHandlingInstructionNextWithRemainingCount()
                .repeatForever();
        return TriggerBuilder.newTrigger()
                .withSchedule(scheduleBuilder)
                .build();
    }

    @Override
    public JobDetail getJobDetail() {
        return null;
    }

    @Override
    public Trigger getTrigger() {
        return null;
    }
}
