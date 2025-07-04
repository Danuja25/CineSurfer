package org.danuja25.cinesurfer.security;

import java.sql.Timestamp;

public interface SessionInfo {

    String userKey();

    String sessionKey();

    Timestamp expiryTime();

    Timestamp logoutTime();
}
