package org.danuja25.cinesurfer.nlp;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class TagSimilarityServiceTest {
    private TagSimilarityService service;

    @BeforeEach
    void setUp() {
        GloveEmbeddingModel model = new GloveEmbeddingModel("embeddings/test.vec");
        model.init();
        service = new TagSimilarityService(model);
    }

    @Test
    void positiveSimilarityForSynonyms() {
        double sim = service.computeTagSimilarity("car", "automobile");
        assertTrue(sim > 0.6);
    }

    @Test
    void zeroForOov() {
        double sim = service.computeTagSimilarity("car", "unknown");
        assertEquals(0.0, sim);
    }
}
