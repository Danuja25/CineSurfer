package org.danuja25.cinesurfer.util;

import org.springframework.stereotype.Component;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Utility class to normalize file paths between Windows and Docker/Linux formats.
 * Converts paths to a normalized format for comparison.
 */
@Component
public class PathNormalizer {

    private static final Pattern DOCKER_PATH_PATTERN = Pattern.compile("^/mnt/drive-([a-z])/(.*)$", Pattern.CASE_INSENSITIVE);

    private static final Pattern DOCKER_SPECIAL_PATH_PATTERN = Pattern.compile("^/mnt/drive-([a-z])-([^/]+)/(.*)$", Pattern.CASE_INSENSITIVE);

    private static final Pattern WINDOWS_PATH_PATTERN = Pattern.compile("^([a-z]):\\\\(.*)$", Pattern.CASE_INSENSITIVE);

    /**
     * Normalizes a path to a standard format for comparison.(e.g., "c:path/to/file")
     */
    public String normalize(String path) {
        if (path == null || path.isEmpty()) {
            return path;
        }

        Matcher dockerMatcher = DOCKER_PATH_PATTERN.matcher(path);
        if (dockerMatcher.matches()) {
            String driveLetter = dockerMatcher.group(1).toLowerCase();
            String relativePath = dockerMatcher.group(2).replace('\\', '/');
            return driveLetter + ":" + relativePath;
        }

        Matcher dockerSpecialMatcher = DOCKER_SPECIAL_PATH_PATTERN.matcher(path);
        if (dockerSpecialMatcher.matches()) {
            String driveLetter = dockerSpecialMatcher.group(1).toLowerCase();
            String subfolder = dockerSpecialMatcher.group(2).toLowerCase();
            String relativePath = dockerSpecialMatcher.group(3).replace('\\', '/');
            return driveLetter + ":" + subfolder + "/" + relativePath;
        }

        Matcher windowsMatcher = WINDOWS_PATH_PATTERN.matcher(path);
        if (windowsMatcher.matches()) {
            String driveLetter = windowsMatcher.group(1).toLowerCase();
            String relativePath = windowsMatcher.group(2).replace('\\', '/');
            return driveLetter + ":" + relativePath;
        }

        return path.replace('\\', '/').toLowerCase();
    }

    public boolean pathsEqual(String path1, String path2) {
        if (path1 == null && path2 == null) {
            return true;
        }
        if (path1 == null || path2 == null) {
            return false;
        }
        return normalize(path1).equals(normalize(path2));
    }
}