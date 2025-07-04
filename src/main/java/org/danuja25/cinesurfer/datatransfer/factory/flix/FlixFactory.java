package org.danuja25.cinesurfer.datatransfer.factory.flix;

import org.danuja25.cinesurfer.datatransfer.Flix;
import org.danuja25.cinesurfer.datatransfer.FlixType;

public class FlixFactory {
    Flix createFlix(FlixType type) {
        Flix flix = new Flix();
        flix.setType(type);
        return flix;
    };
}
