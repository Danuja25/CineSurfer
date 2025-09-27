package org.danuja25.cinesurfer.mapper;

import org.danuja25.cinesurfer.dataaccess.model.relevancy.RelevancyEntity;
import org.danuja25.cinesurfer.datatransfer.Relevancy;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface RelevancyMapper extends BaseMapper<RelevancyEntity, Relevancy> {
}
