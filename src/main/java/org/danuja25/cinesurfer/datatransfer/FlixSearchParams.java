package org.danuja25.cinesurfer.datatransfer;

import java.math.BigDecimal;

public class FlixSearchParams extends SearchParams {
    private final String name;
    private final String type;
    private final int year;
    private final String imdbId;
    private final BigDecimal size;
    private final String disk;
    private final String path;
    private final boolean isDeleted;

    public FlixSearchParams(String name, String type, int year, String imdbId, BigDecimal size, String disk,
                            String path, boolean isDeleted, int pageNo, int pageSize, String sortBy, String sortOrder) {
        super(pageNo, pageSize, sortBy, sortOrder);
        this.name = name;
        this.type = type;
        this.year = year;
        this.imdbId = imdbId;
        this.size = size;
        this.disk = disk;
        this.path = path;
        this.isDeleted = isDeleted;
    }

    public String getName() {
        return name;
    }

    public String getType() {
        return type;
    }

    public int getYear() {
        return year;
    }

    public String getImdbId() {
        return imdbId;
    }

    public BigDecimal getSize() {
        return size;
    }

    public String getDisk() {
        return disk;
    }

    public String getPath() {
        return path;
    }

    public boolean isDeleted() {
        return isDeleted;
    }
}
