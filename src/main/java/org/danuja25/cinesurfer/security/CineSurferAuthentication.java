package org.danuja25.cinesurfer.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.security.Principal;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.Collection;
import java.util.Date;
import java.util.List;

import static com.google.common.collect.Lists.newArrayList;

public class CineSurferAuthentication implements Authentication {

    private static final String USER_AUTHORITY = "USER";
    private Collection<GrantedAuthority> grantedAuthorities;
    private String credentials;
    private Object details;
    private Principal principal;
    private boolean isAuthenticated;

    public CineSurferAuthentication(final String userName) {
        this.principal = new CineSurferPrincipal(userName);
        this.grantedAuthorities = newArrayList();
    }

    void createAuthentication(final String userKey, final String sessionKey, final List<String> userPermissions) {
        this.principal = new CineSurferPrincipal(userKey);
        this.grantedAuthorities.add(new SimpleGrantedAuthority(USER_AUTHORITY));
        this.credentials = userKey + ":" + sessionKey;

        this.details = new CineSurferSession(userKey, sessionKey, userPermissions, new Timestamp(System.currentTimeMillis() + 3600 * 1000), null);
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return grantedAuthorities;
    }

    @Override
    public Object getCredentials() {
        return credentials;
    }

    @Override
    public Object getDetails() {
        return details;
    }

    @Override
    public Object getPrincipal() {
        return principal;
    }

    @Override
    public boolean isAuthenticated() {
        return isAuthenticated;
    }

    @Override
    public void setAuthenticated(boolean isAuthenticated) throws IllegalArgumentException {
        this.isAuthenticated = isAuthenticated;
    }

    @Override
    public String getName() {
        return principal.getName();
    }
}
