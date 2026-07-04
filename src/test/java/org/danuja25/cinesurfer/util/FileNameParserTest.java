package org.danuja25.cinesurfer.util;

import org.danuja25.cinesurfer.datatransfer.FlixType;
import org.danuja25.cinesurfer.util.FileNameParser.Confidence;
import org.danuja25.cinesurfer.util.FileNameParser.ParseResult;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.*;

class FileNameParserTest {

    // ──────────────────────────────────────────────────────────────
    // Standard movie filename formats
    // ──────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("Standard Movie Filenames")
    class StandardMovies {

        @Test
        @DisplayName("Dot-separated with quality tags")
        void dotSeparatedWithQuality() {
            ParseResult result = FileNameParser.parse("The.Matrix.1999.1080p.BluRay.x264-GROUP.mkv");
            assertEquals("The Matrix", result.title());
            assertEquals(1999, result.year());
            assertEquals(Confidence.HIGH, result.confidence());
        }

        @Test
        @DisplayName("Parenthesized year format")
        void parenthesizedYear() {
            ParseResult result = FileNameParser.parse("Inception (2010).mkv");
            assertEquals("Inception", result.title());
            assertEquals(2010, result.year());
            assertEquals(Confidence.HIGH, result.confidence());
        }

        @Test
        @DisplayName("Simple name with year")
        void simpleNameWithYear() {
            ParseResult result = FileNameParser.parse("Interstellar 2014");
            assertEquals("Interstellar", result.title());
            assertEquals(2014, result.year());
        }

        @Test
        @DisplayName("Name with multiple quality indicators")
        void multipleQualityIndicators() {
            ParseResult result = FileNameParser.parse(
                    "Dune.Part.Two.2024.2160p.WEB-DL.DDP5.1.Atmos.DV.HDR.H.265-FLUX.mkv");
            assertEquals("Dune Part Two", result.title());
            assertEquals(2024, result.year());
        }

        @Test
        @DisplayName("Name with streaming service tag")
        void streamingServiceTag() {
            ParseResult result = FileNameParser.parse(
                    "The.Whale.2022.1080p.AMZN.WEBRip.DDP5.1.x264-CMRG.mkv");
            assertEquals("The Whale", result.title());
            assertEquals(2022, result.year());
        }
    }

    // ──────────────────────────────────────────────────────────────
    // Source-specific formats (YTS, RARBG, PSA)
    // ──────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("Source-Specific Formats")
    class SourceSpecific {

        @Test
        @DisplayName("YTS format with brackets")
        void ytsFormat() {
            ParseResult result = FileNameParser.parse(
                    "The Dark Knight (2008) [1080p] [YTS.MX]");
            assertEquals("The Dark Knight", result.title());
            assertEquals(2008, result.year());
        }

        @Test
        @DisplayName("RARBG format")
        void rarbgFormat() {
            ParseResult result = FileNameParser.parse(
                    "Oppenheimer.2023.1080p.WEBRip.x264.AAC-RARBG");
            assertEquals("Oppenheimer", result.title());
            assertEquals(2023, result.year());
        }

        @Test
        @DisplayName("PSA format")
        void psaFormat() {
            ParseResult result = FileNameParser.parse(
                    "Barbie.2023.720p.BluRay.x264-PSA");
            assertEquals("Barbie", result.title());
            assertEquals(2023, result.year());
        }
    }

    // ──────────────────────────────────────────────────────────────
    // Edge cases: titles with numbers/years
    // ──────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("Edge Cases - Numeric Titles")
    class NumericTitles {

        @Test
        @DisplayName("2001 A Space Odyssey — title starts with year-like number")
        void titleStartsWithYear() {
            // The LAST year (1968) should be extracted, not the title "2001"
            ParseResult result = FileNameParser.parse("2001.A.Space.Odyssey.1968.BluRay.mkv");
            assertEquals(1968, result.year());
            assertNotNull(result.title());
            assertTrue(result.title().contains("Space Odyssey"));
        }

        @Test
        @DisplayName("1917 — movie title IS a year")
        void movieTitleIsYear() {
            ParseResult result = FileNameParser.parse("1917.2019.1080p.BluRay.x264.mkv");
            assertEquals(2019, result.year());
            // Title should contain "1917"
            assertNotNull(result.title());
        }

        @Test
        @DisplayName("1984 — a title that is a year")
        void movieTitle1984() {
            ParseResult result = FileNameParser.parse("1984.1984.720p.BluRay.mkv");
            assertEquals(1984, result.year());
        }

        @Test
        @DisplayName("Blade Runner 2049")
        void bladeRunner2049() {
            ParseResult result = FileNameParser.parse("Blade.Runner.2049.2017.1080p.BluRay.mkv");
            assertEquals(2017, result.year());
            assertTrue(result.title().contains("Blade Runner"));
        }
    }

    // ──────────────────────────────────────────────────────────────
    // TV Series detection
    // ──────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("TV Series Detection")
    class SeriesDetection {

        @Test
        @DisplayName("Standard S01E01 format")
        void standardSeasonEpisode() {
            ParseResult result = FileNameParser.parse(
                    "Breaking.Bad.S01E01.720p.BluRay.x264.mkv");
            assertEquals(FlixType.TV_SERIES, result.type());
            assertTrue(result.title().contains("Breaking Bad"));
        }

        @Test
        @DisplayName("Higher season numbers S12E05")
        void higherSeasonNumber() {
            ParseResult result = FileNameParser.parse(
                    "Supernatural.S12E05.1080p.HDTV.mkv");
            assertEquals(FlixType.TV_SERIES, result.type());
        }

        @Test
        @DisplayName("Full path with Season folder")
        void seasonFolder() {
            ParseResult result = FileNameParser.parseFromPath(
                    "D:\\TV Shows\\The Witcher\\Season 2\\The.Witcher.S02E01.720p.mkv");
            assertEquals(FlixType.TV_SERIES, result.type());
        }

        @Test
        @DisplayName("Full path with Season number folder")
        void seasonNumberFolder() {
            ParseResult result = FileNameParser.parseFromPath(
                    "D:\\TV Shows\\The.Witcher.S02.720p.mkv");
            assertEquals(FlixType.TV_SERIES, result.type());
        }

        @Test
        @DisplayName("Complete Series marker")
        void completeSeries() {
            ParseResult result = FileNameParser.parse(
                    "Friends Complete Series 1080p");
            assertEquals(FlixType.TV_SERIES, result.type());
            assertTrue(result.title().contains("Friends"));
        }
    }

    // ──────────────────────────────────────────────────────────────
    // Path-based parsing
    // ──────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("Path-Based Parsing")
    class PathParsing {

        @Test
        @DisplayName("Series name from parent directory when filename is episode")
        void seriesFromParent() {
            ParseResult result = FileNameParser.parseFromPath(
                    "D:\\Shows\\Game of Thrones\\Season 1\\Episode01.mkv");
            assertEquals(FlixType.TV_SERIES, result.type());
            assertTrue(result.title().contains("Game of Thrones"));
        }

        @Test
        @DisplayName("Simple movie in directory")
        void simpleMovieInDir() {
            ParseResult result = FileNameParser.parseFromPath(
                    "E:\\Movies\\Inception.2010.1080p.BluRay.mkv");
            assertEquals("Inception", result.title());
            assertEquals(2010, result.year());
        }

        @Test
        @DisplayName("Linux mount path")
        void linuxMountPath() {
            ParseResult result = FileNameParser.parseFromPath(
                    "/mnt/drive-d/Movies/The.Matrix.1999.mkv");
            assertEquals("The Matrix", result.title());
            assertEquals(1999, result.year());
        }
    }

    // ──────────────────────────────────────────────────────────────
    // Non-English language titles
    // ──────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("Non-English Titles")
    class NonEnglishTitles {

        @Test
        @DisplayName("Polish title")
        void polishTitle() {
            ParseResult result = FileNameParser.parse("żaklina2012.ts");
            assertEquals("żaklina", result.title());
            assertEquals(2012, result.year());
        }

        @Test
        @DisplayName("Spanish title with accents")
        void spanishTitle() {
            ParseResult result = FileNameParser.parse("Canon, Fidelidad Al Límite (2014).mp4");
            assertEquals("Canon, Fidelidad Al Límite", result.title());
            assertEquals(2014, result.year());
        }

        @Test
        @DisplayName("Cyrillic title")
        void cyrillicTitle() {
            ParseResult result = FileNameParser.parse("Райские птицы смотреть онлайн, 2008.mp4");
            assertEquals("Райские птицы смотреть онлайн", result.title());
            assertEquals(2008, result.year());
        }
    }

    // ──────────────────────────────────────────────────────────────
    // Null / empty / garbage inputs
    // ──────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("Edge Cases - Invalid Input")
    class InvalidInput {

        @Test
        @DisplayName("Null input returns empty result")
        void nullInput() {
            ParseResult result = FileNameParser.parse(null);
            assertEquals(Confidence.NONE, result.confidence());
            assertNull(result.title());
            assertNull(result.year());
        }

        @Test
        @DisplayName("Empty string returns empty result")
        void emptyInput() {
            ParseResult result = FileNameParser.parse("");
            assertEquals(Confidence.NONE, result.confidence());
        }

        @Test
        @DisplayName("Blank string returns empty result")
        void blankInput() {
            ParseResult result = FileNameParser.parse("   ");
            assertEquals(Confidence.NONE, result.confidence());
        }

        @Test
        @DisplayName("Name with no year gives MEDIUM confidence")
        void noYear() {
            ParseResult result = FileNameParser.parse("Some Random Movie");
            assertEquals("Some Random Movie", result.title());
            assertNull(result.year());
            assertEquals(Confidence.MEDIUM, result.confidence());
        }

        @Test
        @DisplayName("Year with short name gives LOW confidence")
        void yearWithShortName() {
            ParseResult result = FileNameParser.parse("A.2008.1080P.Web-DL.PSA");
            assertEquals("A", result.title());
            assertEquals(2008, result.year());
            assertEquals(Confidence.LOW, result.confidence());
        }
    }

    // ──────────────────────────────────────────────────────────────
    // Parameterized tests for broad coverage
    // ──────────────────────────────────────────────────────────────

    @ParameterizedTest(name = "[{index}] {0} → title=\"{1}\", year={2}")
    @CsvSource({
            // Standard dot-separated
            "'The.Shawshank.Redemption.1994.1080p.BluRay.mkv', 'The Shawshank Redemption', 1994",
            "'Pulp.Fiction.1994.720p.BRRip.x264-YIFY.mkv', 'Pulp Fiction', 1994",
            "'Parasite.2019.KOREAN.1080p.BluRay.x264.DTS-FGT.mkv', 'Parasite', 2019",

            // Underscore separated
            "'The_Grand_Budapest_Hotel_2014_720p.mkv', 'The Grand Budapest Hotel', 2014",

            // With extended metadata
            "'Everything.Everywhere.All.at.Once.2022.REPACK.1080p.mkv', 'Everything Everywhere All at Once', 2022",
            "'Dune.2021.IMAX.EDITION.2160p.UHD.BluRay.mkv', 'Dune', 2021",
    })
    @DisplayName("Parameterized movie filename tests")
    void parameterizedMovieTests(String filename, String expectedTitle, int expectedYear) {
        ParseResult result = FileNameParser.parse(filename);
        assertEquals(expectedTitle, result.title());
        assertEquals(expectedYear, result.year());
        assertEquals(Confidence.HIGH, result.confidence());
    }

    // ──────────────────────────────────────────────────────────────
    // Trailing Metadata Strip Tests
    // ──────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("Trailing Metadata Strip Tests")
    class TrailingMetadata {

        @Test
        @DisplayName("Test RMT Sermovie stripping")
        void testRmtSermovie() {
            ParseResult result = FileNameParser.parse("Physical.S02E01.1080p.WEB.x265.RMT.Sermovie.mkv");
            assertEquals("Physical", result.title());
            assertEquals(FlixType.TV_SERIES, result.type());
        }

        @Test
        @DisplayName("Test Battlestar Galactica Complete Blu-Ray stripping")
        void testBattlestarGalactica() {
            ParseResult result = FileNameParser.parse("Battlestar Galactica Complete Blu-Ray 1080p HEVC 10 Bit AAC 5.1");
            assertEquals("Battlestar Galactica", result.title());
        }

        @Test
        @DisplayName("Test Euphoria US WEBRip PSA")
        void testEuphoriaUs() {
            ParseResult result = FileNameParser.parse("Euphoria US S02 [1080px265] 10bit WEBRip PSA");
            assertEquals("Euphoria US", result.title());
            assertEquals(FlixType.TV_SERIES, result.type());
        }

        @Test
        @DisplayName("Test Hard DLRip")
        void testHardDlRip() {
            ParseResult result = FileNameParser.parse("Hard.S01.WEB-DLRip.1080p");
            assertEquals("Hard", result.title());
            assertEquals(FlixType.TV_SERIES, result.type());
        }
    }
}
