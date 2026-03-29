package org.danuja25.cinesurfer.common;

import org.quartz.JobKey;
import org.quartz.SchedulerException;
import org.springframework.scheduling.quartz.SchedulerFactoryBean;

import java.util.List;
import java.util.stream.Collectors;

public class SchedulerService {

    private final SchedulerFactoryBean scheduler;

    public SchedulerService(SchedulerFactoryBean scheduler) {
        this.scheduler = scheduler;
    }

    private List<JobKey> getCurrentlyRunningJobKeys() throws SchedulerException {
        return scheduler.getScheduler().getCurrentlyExecutingJobs().stream()
                .map(jobExecutionContext -> jobExecutionContext.getJobDetail().getKey())
                .collect(Collectors.toList());
    }

    private void scheduleTask(MapperTask task) throws SchedulerException {
        scheduler.getScheduler().scheduleJob(task.getJobDetail(), task.getTrigger());
    }

    public boolean isJobRunning(String jobName) throws SchedulerException {
        return getCurrentlyRunningJobKeys().stream().anyMatch(jobKey -> jobKey.getName().equals(jobName));
    }
}
