package org.danuja25.cinesurfer.datatransfer;

import java.util.List;

/**
 * Wrapper object containing a flix and the matching IMDb search results for it.
 */
public record FlixImdbSearch(Flix flix, List<ImdbSearchResult> matches) {}

