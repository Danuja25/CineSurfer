import java.util.regex.*;
import java.util.*;

public class FileNameParserTest {
    private static final List<Pattern> NOISE_PATTERNS = List.of(
            Pattern.compile("\\.(mkv|mp4|avi|mov|wmv|flv|webm|m4v|ts|srt|sub|idx|nfo|txt|jpg|png|jpeg)$", Pattern.CASE_INSENSITIVE),
            Pattern.compile("\\b(2160|1440|1080|720|576|480)[pi]?\\b", Pattern.CASE_INSENSITIVE),
            Pattern.compile("\\b4[Kk]\\b"),
            Pattern.compile("\\bUHD\\b", Pattern.CASE_INSENSITIVE),
            Pattern.compile("\\b(BluRay|Blu-Ray|BDRip|BRRip|WEBRip|WEB-DL|WEBDL|WEB|HDRip|DVDRip|HDTV|PDTV|DVDScr|CAMRip|TS|HC|R5|DVDR|PPVRip|SCR|HDR|HDR10|HDR10Plus|SDR|REMUX|AMZN|NF|HULU|DSNP|ATVP|PCOK|HMAX)\\b", Pattern.CASE_INSENSITIVE),
            Pattern.compile("\\b(x264|x265|h\\.?264|h\\.?265|HEVC|AVC|XviD|DivX|VP9|AV1|10bit|8bit)\\b", Pattern.CASE_INSENSITIVE),
            Pattern.compile("\\b(AAC|AC3|DTS|DTS-HD|DTS-HD\\.MA|TrueHD|Atmos|FLAC|MP3|DD5\\.?1|DD7\\.?1|5\\.1|7\\.1|EAC3|E-AC-3|2\\.0|LPCM)\\b", Pattern.CASE_INSENSITIVE),
            Pattern.compile("\\b[Ss]\\d{1,2}[Ee]\\d{1,3}\\b"),
            Pattern.compile("\\b[Ss]\\d{1,2}\\b"),
            Pattern.compile("\\bSeason\\s*\\d{1,2}\\b", Pattern.CASE_INSENSITIVE),
            Pattern.compile("\\bEpisode\\s*\\d{1,3}\\b", Pattern.CASE_INSENSITIVE),
            Pattern.compile("\\bComplete\\s+(Series|Season)\\b", Pattern.CASE_INSENSITIVE),
            Pattern.compile("[-\\[\\s](YTS|YIFY|RARBG|PSA|GalaxyRG|SPARKS|FGT|EVO|Joy|NTb|FLUX|ION10|NOGRP|NTG|CMRG|PECULATE|ETTV|LOL|DIMENSION|KILLERS|RMTeam|MeGusta|pahe|MX|in|AG|TBS|METCON|BONE)[\\]\\s]?", Pattern.CASE_INSENSITIVE),
            Pattern.compile("\\[([A-Za-z0-9\\-]+)\\]$"),
            Pattern.compile("\\b(REPACK|PROPER|LIMITED|EXTENDED|UNRATED|DC|IMAX|THEATRICAL|Directors\\.?Cut|Director'?s\\.?Cut|Remastered|Anniversary|Complete|MULTI|DUAL|ENG|SUBBED|Dubbed|SUB|SUBS|INTERNAL|READNFO|REAL|Criterion|Collection)\\b", Pattern.CASE_INSENSITIVE)
    );

    private static final Pattern YEAR_PATTERN = Pattern.compile("(?<!\\d)((?:19[2-9]\\d|20\\d{2}))(?!\\d)");

    public static void main(String[] args) {
        String[] cases = {
            "Physical.S02E01.1080p.WEB.x265.RMT.Sermovie.mkv",
            "Battlestar Galactica Complete Blu-Ray 1080p HEVC 10 Bit AAC 5.1",
            "Euphoria US S02 [1080px265] 10bit WEBRip PSA",
            "Hard.S01.WEB-DLRip.1080p",
            "Blade Runner 2049 1080p BluRay",
            "2001 A Space Odyssey 1968 1080p",
            "Charlotte's Web.1973.1080p.mkv"
        };
        
        for (String c : cases) {
            System.out.println(c + " -> " + parse(c));
        }
    }

    public static String parse(String fileName) {
        String working = fileName.trim();
        Integer year = extractYear(working);

        // Instead of just replacing noise patterns globally and keeping the rest,
        // we'll replace the noise patterns.
        // But what if we find the earliest position of a "structural" element?
        // Let's create a temp string where we replace noise.
        // Wait, what if we find the earliest index of ANY noise pattern from a safe subset?
        // Safe subset: resolutions, codecs, audio, season markers, tags
        // Actually, if we just truncate the 'working' string at the VERY FIRST string that gets removed by NOISE_PATTERNS?
        // Let's find the earliest index where any NOISE_PATTERN matches.
        int earliestNoiseIdx = working.length();
        for (Pattern p : NOISE_PATTERNS) {
            Matcher m = p.matcher(working);
            while (m.find()) {
                // Ignore if the match is the very beginning of the string (e.g., "[Prefix] Title")
                if (m.start() > 0) {
                    earliestNoiseIdx = Math.min(earliestNoiseIdx, m.start());
                }
                break; // only need the first match for this pattern
            }
        }
        
        // Also consider year as a cutoff
        if (year != null) {
            int yearIdx = working.lastIndexOf(String.valueOf(year));
            if (yearIdx > 0) {
                earliestNoiseIdx = Math.min(earliestNoiseIdx, yearIdx);
            }
        }
        
        System.out.println("Earliest noise index for '" + working + "' is " + earliestNoiseIdx);
        String truncated = working.substring(0, earliestNoiseIdx);
        
        return cleanTitle(truncated);
    }
    
    private static Integer extractYear(String text) {
        Matcher matcher = YEAR_PATTERN.matcher(text);
        Integer lastYear = null;
        while (matcher.find()) {
            try {
                lastYear = Integer.parseInt(matcher.group(1));
            } catch (NumberFormatException e) {}
        }
        return lastYear;
    }
    
    private static String cleanTitle(String title) {
        title = title.replaceAll("[._\\[\\]]", " ")
                .replaceAll("[^A-Za-z0-9\\s'&:,!?-]", " ")
                .replaceAll("\\s+", " ")
                .trim();
        title = title.replaceAll("[-\\s]+$", "").trim();
        return title;
    }
}
