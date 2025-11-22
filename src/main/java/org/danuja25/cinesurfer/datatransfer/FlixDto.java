package org.danuja25.cinesurfer.datatransfer;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.danuja25.cinesurfer.datatransfer.validation.OnCreate;

import java.math.BigDecimal;

public class FlixDto {

    @NotBlank(message = "Name is required")
    @Size(max = 255, message = "Name must not exceed 255 characters")
    private String name;

    @Min(value = 1900, message = "Year must be after 1900")
    @Max(value = 2100, message = "Year must be before 2100")
    private Integer year;

    @Pattern(regexp = "^(MOVIE|TV_SERIES|DOCUMENTARY)$", message = "Type must be MOVIE, TV_SERIES, or DOCUMENTARY", groups = OnCreate.class)
    private String type;

    @DecimalMin(value = "0.0", message = "Size cannot be negative")
    @DecimalMax(value = "1000.0", message = "Size seems unrealistic")
    private BigDecimal sizeInGB;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Integer getYear() {
        return year;
    }

    public void setYear(Integer year) {
        this.year = year;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public BigDecimal getSizeInGB() {
        return sizeInGB;
    }

    public void setSizeInGB(BigDecimal sizeInGB) {
        this.sizeInGB = sizeInGB;
    }
}
