package org.danuja25.cinesurfer.relevancy;

import org.danuja25.cinesurfer.datatransfer.Flix;
import org.danuja25.cinesurfer.dataaccess.model.tag.Tag;
import org.danuja25.cinesurfer.nlp.GloveEmbeddingModel;
import org.danuja25.cinesurfer.nlp.TagSimilarityService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

public class MovieRelevancyServiceTest {
    private MovieRelevancyService service;

    @BeforeEach
    void setUp() {
        GloveEmbeddingModel model = new GloveEmbeddingModel("embeddings/test.vec");
        model.init();
        TagSimilarityService tagService = new TagSimilarityService(model);
        service = new MovieRelevancyService(tagService);
    }

    @Test
    void calculatesRelevancyAndSymmetric() {
        Flix a = flix(1, "car", "chase", "dinosaur");
        Flix b = flix(2, "automobile", "race", "trex");

        double ab = service.calculateRelevancy(a, b);
        assertTrue(ab > 0.6);
        double ba = service.calculateRelevancy(b, a);
        double sym = service.calculateRelevancySymmetric(a, b);
        assertNotEquals((ab + ba) / 2.0, sym, 1e-6);
    }

    private static Flix flix(long id, String... tagNames) {
        Flix f = new Flix();
        f.setId(id);
        Set<Tag> tags = new HashSet<>();
        Arrays.stream(tagNames).forEach(n -> {
            Tag t = new Tag();
            t.setName(n);
            tags.add(t);
        });
        f.setTags(tags);
        return f;
    }
}
