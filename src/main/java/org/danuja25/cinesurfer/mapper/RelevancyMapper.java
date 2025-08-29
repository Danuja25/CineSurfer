package org.danuja25.cinesurfer.mapper;

import org.danuja25.cinesurfer.dataaccess.model.relevancy.RelevancyEntity;
import org.danuja25.cinesurfer.datatransfer.Relevancy;
import org.mapstruct.Mapper;

@Mapper
public interface RelevancyMapper extends BaseMapper<RelevancyEntity, Relevancy> {
}
