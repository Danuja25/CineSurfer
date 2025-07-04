package org.danuja25.cinesurfer.common;

import org.quartz.JobDetail;
import org.quartz.Trigger;

public interface MapperTask {

    JobDetail getJobDetail();

    Trigger getTrigger();
}
