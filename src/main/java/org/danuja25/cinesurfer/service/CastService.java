package org.danuja25.cinesurfer.service;

import org.danuja25.cinesurfer.datatransfer.CastMember;
import org.danuja25.cinesurfer.handler.CastHandler;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class CastService {
    @Autowired
    private CastHandler castHandler;

    public CastMember getCastMember(String imdbId) {
        return castHandler.getCastMember(imdbId);
    }
}
