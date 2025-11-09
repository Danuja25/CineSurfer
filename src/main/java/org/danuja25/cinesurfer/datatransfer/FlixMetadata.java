package org.danuja25.cinesurfer.datatransfer;

public record FlixMetadata(String name, Integer year) {

    public boolean isValid() {
        return name != null && !name.isBlank() &&
                year != null && year >= 1900 && year <= 2099;
    }

    @Override
    public String toString() {
        return String.format("FlixMetadata{name='%s', year=%d}", name, year);
    }
}
