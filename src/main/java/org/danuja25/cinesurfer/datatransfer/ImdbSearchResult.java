package org.danuja25.cinesurfer.datatransfer;

/**
 * Represents a single search result from IMDb.
 *
 * @param imdbId    IMDb identifier (e.g. tt1234567)
 * @param title     Title of the entry
 * @param year      Release year of the entry
 * @param posterUrl URL of the poster image
 */
public record ImdbSearchResult(String imdbId, String title, int year, String posterUrl) {}

