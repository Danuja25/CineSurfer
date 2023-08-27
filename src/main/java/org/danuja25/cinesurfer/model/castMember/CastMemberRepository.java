package org.danuja25.cinesurfer.model.castMember;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.transaction.annotation.Transactional;

@Transactional
public interface CastMemberRepository extends JpaRepository<CastMember, Long> {


}
