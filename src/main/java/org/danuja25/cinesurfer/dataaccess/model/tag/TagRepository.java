package org.danuja25.cinesurfer.dataaccess.model.tag;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TagRepository extends JpaRepository<Tag, String> {

    List<Tag> findByNameContainingIgnoreCase(String name);

    List<Tag> findByFavouriteTrue();

    @EntityGraph(attributePaths = {"flixSet", "flixSet.poster"})
    Tag findDetailedByName(String name);
}
