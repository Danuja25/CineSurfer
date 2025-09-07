package org.danuja25.cinesurfer.service;

import org.danuja25.cinesurfer.dataaccess.model.castMember.CastMemberEntity;
import org.danuja25.cinesurfer.datatransfer.CastMember;
import org.danuja25.cinesurfer.handler.CastHandler;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CastService {
    @Autowired
    private CastHandler castHandler;

    public CastMember getCastMember(String imdbId) {
        return castHandler.getCastMemberDetails(imdbId);
    }

    public List<CastMember> search(String name, int page, int size, String sortBy, String direction) {
        return castHandler.searchCastMembers(name, page, size, sortBy, direction);
    }

    public List<CastMemberEntity> getAllCastMemberEntities() {
        return castHandler.getAllCastMemberEntities();
    }

    public List<CastMember> getFavouriteCastMembers() {
        return castHandler.getFavouriteCastMembers();
    }

    public void markFavourite(String imdbId) {
        castHandler.updateFavourite(imdbId, true);
    }

    public void unmarkFavourite(String imdbId) {
        castHandler.updateFavourite(imdbId, false);
    }
}
