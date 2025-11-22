package org.danuja25.cinesurfer.dataaccess.model.castMember;

import jakarta.persistence.LockModeType;
import jakarta.persistence.QueryHint;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Transactional
public interface CastMemberRepository extends JpaRepository<CastMemberEntity, Long> {

    CastMemberEntity findByImdbId(String imdbId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @QueryHints({@QueryHint(name = "jakarta.persistence.lock.timeout", value = "3000")})
    @Query("SELECT c FROM CastMemberEntity c WHERE c.imdbId = :imdbId")
    Optional<CastMemberEntity> findByImdbIdWithLock(@Param("imdbId") String imdbId);

    @EntityGraph(value = "castMember.withFlixes", type = EntityGraph.EntityGraphType.FETCH)
    CastMemberEntity findDetailedByImdbId(String imdbId);

    @EntityGraph(attributePaths = "photo")
    List<CastMemberEntity> findByFavouriteTrue();

    Page<CastMemberEntity> findByNameContainingIgnoreCase(String name, Pageable pageable);
}
