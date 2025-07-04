package org.danuja25.cinesurfer.dataaccess.model;

import jakarta.validation.constraints.NotEmpty;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.PropertySource;
import org.springframework.stereotype.Component;

@Data
@Component
@PropertySource("classpath:cineSurfer.properties")
@ConfigurationProperties(prefix = "cinesurfer.mapper")
public class SurferProps {
    @NotEmpty
    private String startDrive;
    @NotEmpty
    private String endDrive;

    private String omitDrives;
    private String otherLocations;
    private boolean includeIncompleteRecords;

    public String getStartDrive() {
        return startDrive;
    }

    public String getEndDrive() {
        return endDrive;
    }

    public String getOmitDrives() {
        return omitDrives;
    }

    public String getOtherLocations() {
        return otherLocations;
    }

    public boolean isIncludeIncompleteRecords() {
        return includeIncompleteRecords;
    }

    public void setStartDrive(String startDrive) {
        this.startDrive = startDrive;
    }

    public void setEndDrive(String endDrive) {
        this.endDrive = endDrive;
    }

    public void setOmitDrives(String omitDrives) {
        this.omitDrives = omitDrives;
    }

    public void setOtherLocations(String otherLocations) {
        this.otherLocations = otherLocations;
    }

    public void setIncludeIncompleteRecords(boolean includeIncompleteRecords) {
        this.includeIncompleteRecords = includeIncompleteRecords;
    }
}
