package org.danuja25.cinesurfer.security;

import java.security.Principal;

public class CineSurferPrincipal implements Principal {
    private final String userName;
    public CineSurferPrincipal(String userName) {
        this.userName = userName;
    }

    @Override
    public String getName() {
        return userName;
    }
}
