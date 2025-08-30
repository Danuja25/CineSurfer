package org.danuja25.cinesurfer.dataaccess.model.relevancy;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RelevancyRepository extends JpaRepository<RelevancyEntity, Long> {
    List<RelevancyEntity> findByFirst_Id(long flixId);
}
