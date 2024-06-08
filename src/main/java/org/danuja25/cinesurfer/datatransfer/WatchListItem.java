package org.danuja25.cinesurfer.datatransfer;

import org.danuja25.cinesurfer.dataaccess.model.flix.FlixEntity;

public record WatchListItem(long id, FlixEntity flix, long watchOrder) {
}
