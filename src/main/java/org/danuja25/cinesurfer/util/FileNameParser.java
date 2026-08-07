package org.danuja25.cinesurfer.util;

import org.danuja25.cinesurfer.datatransfer.FlixType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static java.util.regex.Pattern.CASE_INSENSITIVE;

/**
 * Utility class for extracting movie/TV series title, year, and type
 * from file and directory names using multi-pass regex parsing.
 * <p>
 * Inspired by tools like parse-torrent-title, this parser applies
 * ordered regex rules to strip noise tokens before identifying the
 * core title and release year.
 */
public final class FileNameParser {

    private static final Logger LOGGER = LoggerFactory.getLogger(FileNameParser.class);

    private FileNameParser() {
        // Utility class
    }

    // ──────────────────────────────────────────────────────────────
    // Series detection patterns
    // ──────────────────────────────────────────────────────────────

    /** Matches S01E02, S1E3, s12e05, etc. */
    private static final Pattern SEASON_EPISODE_PATTERN =
            Pattern.compile("\\b[Ss](\\d{1,2})[Ee]\\d{1,3}\\b");

    /** Matches "Season 1", "Season 12", etc. */
    private static final Pattern SEASON_FOLDER_PATTERN =
            Pattern.compile("\\bSeason\\s+(\\d{1,2})\\b", CASE_INSENSITIVE);

    /** Matches S01, S02 etc. (without episode marker) */
    private static final Pattern SEASON_ONLY_PATTERN =
            Pattern.compile("\\b[Ss](\\d{1,2})\\b");

    /** Matches "Complete Series", "Complete Season", etc. */
    private static final Pattern COMPLETE_SERIES_PATTERN =
            Pattern.compile("\\bComplete\\s+(Series|Season)\\b", CASE_INSENSITIVE);

    // ──────────────────────────────────────────────────────────────
    // Noise stripping patterns — applied in order
    // ──────────────────────────────────────────────────────────────

    private static final List<Pattern> NOISE_PATTERNS = List.of(
            // File extensions
            Pattern.compile("\\.(mkv|mp4|avi|mov|wmv|flv|webm|m4v|ts|srt|sub|idx|nfo|txt|jpg|png|jpeg)$",
                    CASE_INSENSITIVE),

            // Resolution indicators (must be stripped BEFORE year extraction)
            Pattern.compile("\\b(2160|1440|1080|720|576|480)[pi]?\\b", CASE_INSENSITIVE),
            Pattern.compile("\\b4[Kk]\\b"),
            Pattern.compile("\\bUHD\\b", CASE_INSENSITIVE),

            // Source / quality tags
            Pattern.compile(
                    "\\b(BluRay|Blu-Ray|BDRip|BRRip|WEBRip|WEB-DL|WEBDL|WEB|HDRip|DVDRip|"
                            + "HDTV|PDTV|DVDScr|CAMRip|TS|HC|R5|DVDR|PPVRip|SCR|HDR|HDR10|HDR10Plus|"
                            + "SDR|REMUX|AMZN|NF|HULU|DSNP|ATVP|PCOK|HMAX)\\b",
                    CASE_INSENSITIVE),

            // Codecs
            Pattern.compile("\\b(x264|x265|h\\.?264|h\\.?265|HEVC|AVC|XviD|DivX|VP9|AV1|10bit|8bit)\\b",
                    CASE_INSENSITIVE),

            // Audio formats
            Pattern.compile(
                    "\\b(AAC|AC3|DTS|DTS-HD|DTS-HD\\.MA|TrueHD|Atmos|FLAC|MP3|DD5\\.?1|DD7\\.?1|"
                            + "5\\.1|7\\.1|EAC3|E-AC-3|2\\.0|LPCM)\\b",
                    CASE_INSENSITIVE),

            // Season/episode markers (strip after detection)
            Pattern.compile("\\b[Ss]\\d{1,2}[Ee]\\d{1,3}\\b"),
            Pattern.compile("\\b[Ss]\\d{1,2}\\b"),
            Pattern.compile("\\bSeason\\s*\\d{1,2}\\b", CASE_INSENSITIVE),
            Pattern.compile("\\bEpisode\\s*\\d{1,3}\\b", CASE_INSENSITIVE),
            Pattern.compile("\\bComplete\\s+(Series|Season)\\b", CASE_INSENSITIVE),

            // Release group tags (typically at the end, in brackets or after hyphen)
            Pattern.compile(
                    "[-\\[\\s](YTS|YIFY|RARBG|PSA|GalaxyRG|SPARKS|FGT|EVO|Joy|NTb|FLUX|"
                            + "ION10|NOGRP|NTG|CMRG|PECULATE|ETTV|LOL|DIMENSION|KILLERS|"
                            + "RMTeam|MeGusta|pahe|MX|in|AG|TBS|METCON|BONE)[\\]\\s]?",
                    CASE_INSENSITIVE),
            // Bracketed group tags at end
            Pattern.compile("\\[([A-Za-z0-9\\-]+)\\]$"),

            // Misc descriptors
            Pattern.compile(
                    "\\b(REPACK|PROPER|LIMITED|EXTENDED|UNRATED|DC|IMAX|THEATRICAL|"
                            + "Directors\\.?Cut|Director'?s\\.?Cut|Remastered|Anniversary|"
                            + "Complete|MULTI|DUAL|ENG|SUBBED|Dubbed|SUB|SUBS|"
                            + "INTERNAL|READNFO|REAL|Criterion|Collection)\\b",
                    CASE_INSENSITIVE)
    );

    // ──────────────────────────────────────────────────────────────
    // Year extraction pattern — valid movie/TV year range
    // ──────────────────────────────────────────────────────────────

    /** Matches exactly 4 digits that form a year in range 1920–2099, not adjacent to other digits */
    private static final Pattern YEAR_PATTERN =
            Pattern.compile("(?<!\\d)((?:19[2-9]\\d|20\\d{2}))(?!\\d)");

    // ──────────────────────────────────────────────────────────────
    // Strong boundaries for early string truncation
    // ──────────────────────────────────────────────────────────────

    private static final Pattern STRONG_BOUNDARY_PATTERN = Pattern.compile(
            "\\b(?:19[2-9]\\d|20\\d{2})\\b|" + // Year
            "\\b(?:2160|1440|1080|720|576|480)[pi]?\\b|" + // Resolution
            "\\b4[Kk]\\b|" +
            "\\bUHD\\b|" +
            "\\b[Ss]\\d{1,2}[Ee]\\d{1,3}\\b|" + // S01E01
            "\\b[Ss]\\d{1,2}\\b|" + // S01
            "\\bSeason\\s*\\d{1,2}\\b|" + // Season 1
            "\\b(?:Complete\\s+(?:Series|Season))\\b|" + // Complete Series
            "\\b(?:BluRay|Blu-Ray|BDRip|BRRip|WEBRip|WEB-DL|WEBDL|HDTV|HDRip|DVDRip)\\b|" + // Source
            "\\b(?:x264|x265|HEVC)\\b", CASE_INSENSITIVE
    );

    private static final Pattern BRACKET_PATTERN = Pattern.compile("\\[.*?\\]");

    // ──────────────────────────────────────────────────────────────
    // Public API
    // ──────────────────────────────────────────────────────────────

    /**
     * Parse a file or directory name to extract movie/TV metadata.
     *
     * @param fileName the raw file or directory name (not the full path)
     * @return a ParseResult containing extracted title, year, type, and confidence
     */
    public static ParseResult parse(String fileName) {
        if (fileName == null || fileName.isBlank()) {
            return ParseResult.empty();
        }

        String working = fileName.trim();

        // Step 1: Detect series markers BEFORE stripping noise
        FlixType detectedType = detectType(working);

        // Step 2: Extract year from the original string
        Integer year = extractYear(working);

        // EXTRA STEP: Truncate trailing junk starting from earliest strong boundary
        Matcher matcher = STRONG_BOUNDARY_PATTERN.matcher(working);
        int earliestIndex = working.length();

        while (matcher.find()) {
            String match = matcher.group();
            // If the matched boundary is a year, it MUST be the extracted year,
            // otherwise it might be part of the title (e.g. Blade Runner 2049)
            if (match.matches("\\b(?:19[2-9]\\d|20\\d{2})\\b")) {
                if (year != null && Integer.parseInt(match) != year) {
                    continue; // Skip this boundary, it's a year in the title
                }
            }
            if (matcher.start() > 2) { // Allow boundaries not at index 0-2
                earliestIndex = Math.min(earliestIndex, matcher.start());
            }
        }

        Matcher bracketMatcher = BRACKET_PATTERN.matcher(working);
        while (bracketMatcher.find()) {
            if (bracketMatcher.start() > 2) {
                earliestIndex = Math.min(earliestIndex, bracketMatcher.start());
            }
        }

        // Only truncate if we aren't completely erasing the title
        if (earliestIndex < working.length() && earliestIndex > 0) {
            working = working.substring(0, earliestIndex);
        }

        // Step 3: Strip remaining noise tokens
        for (Pattern pattern : NOISE_PATTERNS) {
            working = pattern.matcher(working).replaceAll(" ");
        }

        // Step 4: Extract title (everything before the year, if it's still in the string)
        String title = extractTitle(working, year);

        // Step 5: Determine confidence
        Confidence confidence = determineConfidence(title, year);

        LOGGER.debug("Parsed '{}' → title='{}', year={}, type={}, confidence={}",
                fileName, title, year, detectedType, confidence);

        return new ParseResult(title, year, detectedType, confidence);
    }

    /**
     * Parse a full file path, using the file/directory name and optionally the
     * parent directory for series detection.
     *
     * @param filePath the full file path
     * @return a ParseResult containing extracted title, year, type, and confidence
     */
    public static ParseResult parseFromPath(String filePath) {
        if (filePath == null || filePath.isBlank()) {
            return ParseResult.empty();
        }

        // Normalize path separators
        String normalizedPath = filePath.replace('/', File.separatorChar)
                .replace('\\', File.separatorChar);

        // Check parent directories for series markers
        FlixType typeFromPath = detectTypeFromPath(normalizedPath);

        // Get just the filename
        Path path = Path.of(normalizedPath);
        String fileName = path.getFileName().toString();

        ParseResult fileResult = parse(fileName);

        // If path-level detection found a series, override file-level detection
        FlixType finalType = typeFromPath != null ? typeFromPath :
                (fileResult.type() != null ? fileResult.type() : null);

        // If the file-level title is poor (e.g. "Season 1") but we detected series from path,
        // try extracting title from parent directory
        String finalTitle = fileResult.title();
        Integer finalYear = fileResult.year();

        if ((finalTitle == null || finalTitle.isBlank() || finalTitle.length() < 2)
                && path.getParent() != null) {
            // Walk up directories to find a meaningful title
            Path parent = path.getParent();
            while (parent != null && parent.getFileName() != null) {
                String parentName = parent.getFileName().toString();
                // Skip typical folder noise: "Season X", drive roots, mount points
                if (!parentName.matches("(?i)Season\\s*\\d+")
                        && !parentName.matches("[A-Z]:?")
                        && !parentName.startsWith("mnt")) {
                    ParseResult parentResult = parse(parentName);
                    if (parentResult.title() != null && !parentResult.title().isBlank()) {
                        finalTitle = parentResult.title();
                        if (finalYear == null && parentResult.year() != null) {
                            finalYear = parentResult.year();
                        }
                        break;
                    }
                }
                parent = parent.getParent();
            }
        }

        Confidence confidence = determineConfidence(finalTitle, finalYear);

        return new ParseResult(finalTitle, finalYear, finalType, confidence);
    }

    // ──────────────────────────────────────────────────────────────
    // Internal methods
    // ──────────────────────────────────────────────────────────────

    private static FlixType detectType(String name) {
        if (SEASON_EPISODE_PATTERN.matcher(name).find()) {
            return FlixType.TV_SERIES;
        }
        if (SEASON_FOLDER_PATTERN.matcher(name).find()) {
            return FlixType.TV_SERIES;
        }
        if (SEASON_ONLY_PATTERN.matcher(name).find()) {
            return FlixType.TV_SERIES;
        }
        if (COMPLETE_SERIES_PATTERN.matcher(name).find()) {
            return FlixType.TV_SERIES;
        }
        return null; // Cannot determine — could be movie or series
    }

    private static FlixType detectTypeFromPath(String fullPath) {
        if (SEASON_EPISODE_PATTERN.matcher(fullPath).find()) {
            return FlixType.TV_SERIES;
        }
        if (SEASON_FOLDER_PATTERN.matcher(fullPath).find()) {
            return FlixType.TV_SERIES;
        }
        return null;
    }

    /**
     * Extract the last valid year from the working string.
     * Using the LAST year avoids false positives from titles like
     * "2001 A Space Odyssey" where 2001 is part of the title.
     */
    private static Integer extractYear(String text) {
        Matcher matcher = YEAR_PATTERN.matcher(text);
        Integer lastYear = null;
        while (matcher.find()) {
            try {
                lastYear = Integer.parseInt(matcher.group(1));
            } catch (NumberFormatException e) {
                // Skip
            }
        }
        return lastYear;
    }

    /**
     * Extract the title from the working string.
     * Takes everything before the extracted year, or the entire cleaned string
     * if no year was found.
     */
    private static String extractTitle(String text, Integer year) {
        String title;
        if (year != null) {
            // Find the LAST occurrence of the year and take everything before it
            String yearStr = String.valueOf(year);
            int lastIndex = text.lastIndexOf(yearStr);
            if (lastIndex > 0) {
                title = text.substring(0, lastIndex);
            } else {
                title = text;
            }
        } else {
            title = text;
        }

        // Clean up: replace dots/underscores with spaces, remove non-alphanumeric except spaces
        title = title.replaceAll("[._]", " ")
                .replaceAll("[^\\p{L}\\p{N}\\s'&:,!?-]", " ")
                .replaceAll("\\s+", " ")
                .trim();

        // Remove trailing hyphens and commas (from group tag separators and formatting)
        title = title.replaceAll("[,\\s-]+$", "").trim();

        return title.isEmpty() ? null : title;
    }

    private static Confidence determineConfidence(String title, Integer year) {
        if (title != null && !title.isBlank() && title.length() >= 2 && year != null) {
            return Confidence.HIGH;
        }
        if (title != null && !title.isBlank() && title.length() >= 2) {
            return Confidence.MEDIUM; // Title found but no year
        }
        if (year != null) {
            return Confidence.LOW; // Year found but no meaningful title
        }
        return Confidence.NONE;
    }

    // ──────────────────────────────────────────────────────────────
    // Result types
    // ──────────────────────────────────────────────────────────────

    public record ParseResult(String title, Integer year, FlixType type, Confidence confidence) {

        public static ParseResult empty() {
            return new ParseResult(null, null, null, Confidence.NONE);
        }

        public boolean hasTitle() {
            return title != null && !title.isBlank();
        }

        public boolean hasYear() {
            return year != null;
        }

        public boolean isHighConfidence() {
            return confidence == Confidence.HIGH;
        }
    }

    public enum Confidence {
        /** Both title and year extracted successfully */
        HIGH,
        /** Title found but year missing */
        MEDIUM,
        /** Year found but title missing or too short */
        LOW,
        /** Nothing useful extracted */
        NONE
    }
}
