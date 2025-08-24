package org.danuja25.cinesurfer.handler;

import org.danuja25.cinesurfer.dataaccess.model.castMember.CastMemberEntity;
import org.danuja25.cinesurfer.dataaccess.model.castMember.CastMemberRepository;
import org.danuja25.cinesurfer.datatransfer.CastMember;
import org.danuja25.cinesurfer.datatransfer.Flix;
import org.danuja25.cinesurfer.mapper.CastMapper;
import org.mapstruct.factory.Mappers;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CastHandler {
    @Autowired
    private CastMemberRepository castMemberRepository;
    private CastMapper castMapper;

    public CastHandler(CastMemberRepository castMemberRepository) {
        this.castMemberRepository = castMemberRepository;
        this.castMapper = Mappers.getMapper(CastMapper.class);
    }

    public List<CastMemberEntity> getAllCastMemberEntities() {
        return castMemberRepository.findAll().stream().toList();
    }

    public CastMember getCastMember(String imdbId) {
        return castMapper.daoToDto(castMemberRepository.findByImdbId(imdbId));
    }

    public List<Flix> getFlixesForCast(String castImdbId) {
        return null;
    }


    public void save(CastMember entity) {
        castMemberRepository.save(castMapper.dtoToDao(entity));
    }
}
