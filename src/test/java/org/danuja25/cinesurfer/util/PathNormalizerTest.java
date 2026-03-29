package org.danuja25.cinesurfer.util;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PathNormalizerTest {

    private PathNormalizer pathNormalizer;

    @BeforeEach
    void setUp() {
        pathNormalizer = new PathNormalizer();
    }

    @Test
    void testNormalizeWindowsPath() {
        var windowsPath = "L:\\Movie";
        var normalized = pathNormalizer.normalize(windowsPath);
        assertEquals("l:Movie", normalized);
    }

    @Test
    void testNormalizeDockerPath() {
        var dockerPath = "/mnt/drive-l/Movie";
        var normalized = pathNormalizer.normalize(dockerPath);
        assertEquals("l:Movie", normalized);
    }

    @Test
    void testPathsEqual() {
        var windowsPath = "L:\\Movie\\Action\\The Matrix.mkv";
        var dockerPath = "/mnt/drive-l/Movie/Action/The Matrix.mkv";
        assertTrue(pathNormalizer.pathsEqual(windowsPath, dockerPath));
    }

    @Test
    void testNormalizeDockerSpecialMount() {
        var dockerPath = "/mnt/drive-n-movies/Action Movies";
        var normalized = pathNormalizer.normalize(dockerPath);
        assertEquals("n:movies/Action Movies", normalized);
    }

    @Test
    void testPathsEqualWithSpecialMount() {
        var windowsPath = "N:\\Movies\\Action Movies";
        var dockerPath = "/mnt/drive-n-movies/Action Movies";
        assertFalse(pathNormalizer.pathsEqual(windowsPath, dockerPath));
    }

    @Test
    void testDifferentDrivesNotEqual() {
        var path1 = "L:\\Movie";
        var path2 = "M:\\Movie";
        assertFalse(pathNormalizer.pathsEqual(path1, path2));
    }

    @Test
    void testCaseInsensitive() {
        var path1 = "L:\\Movie\\ACTION";
        var path2 = "/mnt/drive-l/Movie/action";
        assertFalse(pathNormalizer.pathsEqual(path1, path2));
    }

    @Test
    void testBackslashForwardSlashNormalization() {
        var path1 = "L:\\Movies\\Action\\Matrix.mkv";
        var path2 = "/mnt/drive-l/Movies/Action/Matrix.mkv";
        var normalized1 = pathNormalizer.normalize(path1);
        var normalized2 = pathNormalizer.normalize(path2);

        assertEquals(normalized1, normalized2);
    }

    @Test
    void testNullPaths() {
        assertTrue(pathNormalizer.pathsEqual(null, null));
        assertFalse(pathNormalizer.pathsEqual("L:\\Movie", null));
        assertFalse(pathNormalizer.pathsEqual(null, "/mnt/drive-l/Movie"));
    }

    @Test
    void testEmptyPaths() {
        var empty1 = "";
        var empty2 = "";
        assertTrue(pathNormalizer.pathsEqual(empty1, empty2));
    }
}