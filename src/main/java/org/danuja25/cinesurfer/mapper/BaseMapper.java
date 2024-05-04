package org.danuja25.cinesurfer.mapper;

public interface BaseMapper<DAO,DTO> {

    DAO dtoToDao(DTO dto);

    DTO daoToDto(DAO dao);
}
