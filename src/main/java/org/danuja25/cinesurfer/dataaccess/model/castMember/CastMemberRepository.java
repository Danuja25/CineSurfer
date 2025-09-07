package org.danuja25.cinesurfer.dataaccess.model.castMember;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Transactional
public interface CastMemberRepository extends JpaRepository<CastMemberEntity, Long> {

    CastMemberEntity findByImdbId(String imdbId);

    @EntityGraph(value = "castMember.withFlixes", type = EntityGraph.EntityGraphType.FETCH)
    CastMemberEntity findDetailedByImdbId(String imdbId);

    @EntityGraph(attributePaths = "photo")
    List<CastMemberEntity> findByFavouriteTrue();

    Page<CastMemberEntity> findByNameContainingIgnoreCase(String name, Pageable pageable);
}
