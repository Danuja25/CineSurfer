package org.danuja25.cinesurfer.handler;

import org.danuja25.cinesurfer.dataaccess.model.castMember.CastMemberEntity;
import org.danuja25.cinesurfer.dataaccess.model.castMember.CastMemberRepository;
import org.danuja25.cinesurfer.datatransfer.CastMember;
import org.danuja25.cinesurfer.datatransfer.CastPhoto;
import org.danuja25.cinesurfer.datatransfer.Flix;
import org.danuja25.cinesurfer.mapper.CastMapper;
import org.danuja25.cinesurfer.mapper.FlixMapper;
import org.mapstruct.factory.Mappers;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class CastHandler {
    @Autowired
    private CastMemberRepository castMemberRepository;
    private CastMapper castMapper;
    private FlixMapper flixMapper;

    public CastHandler(CastMemberRepository castMemberRepository) {
        this.castMemberRepository = castMemberRepository;
        this.castMapper = Mappers.getMapper(CastMapper.class);
        this.flixMapper = Mappers.getMapper(FlixMapper.class);
    }

    public List<CastMember> searchCastMembers(String name) {
        List<CastMemberEntity> entities;
        if (name == null || name.isBlank()) {
            entities = castMemberRepository.findAll();
        } else {
            entities = castMemberRepository.findByNameContainingIgnoreCase(name);
        }
        return entities.stream()
                .map(castMapper::daoToDto)
                .collect(Collectors.toList());
    }

    public List<CastMemberEntity> getAllCastMemberEntities() {
        return castMemberRepository.findAll().stream().toList();
    }

    public CastMember getCastMember(String imdbId) {
        return castMapper.daoToDto(castMemberRepository.findByImdbId(imdbId));
    }

    public CastMember getCastMemberDetails(String imdbId) {
        CastMemberEntity entity = castMemberRepository.findDetailedByImdbId(imdbId);
        if (entity == null) {
            return null;
        }
        CastPhoto photo = null;
        if (entity.getPhoto() != null) {
            photo = new CastPhoto(entity.getPhoto().getId(), entity.getPhoto().getImage(), null);
        }
        Set<Flix> flixSet = entity.getFlixSet().stream()
                .map(flixMapper::daoToDto)
                .collect(Collectors.toSet());
        return new CastMember(entity.getName(), entity.getImdbId(), photo, flixSet, entity.isFavourite());
    }

    public List<Flix> getFlixesForCast(String castImdbId) {
        return null;
    }

    public List<CastMember> getFavouriteCastMembers() {
        return castMemberRepository.findByFavouriteTrue()
                .stream()
                .map(castMapper::daoToDto)
                .collect(Collectors.toList());
    }

    public void updateFavourite(String imdbId, boolean favourite) {
        CastMemberEntity entity = castMemberRepository.findByImdbId(imdbId);
        if (entity != null) {
            entity.setFavourite(favourite);
            castMemberRepository.save(entity);
        }
    }

    public void save(CastMember entity) {
        castMemberRepository.save(castMapper.dtoToDao(entity));
    }
}
