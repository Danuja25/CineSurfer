package org.danuja25.cinesurfer.nlp;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class GloveEmbeddingModelTest {

    @Test
    void loadsVectors() {
        GloveEmbeddingModel model = new GloveEmbeddingModel("embeddings/test.vec");
        model.init();
        assertTrue(model.getVocabularySize() > 0);
        assertTrue(model.contains("car"));
        double[] vec = model.getVector("car");
        assertNotNull(vec);
        assertEquals(model.getDimension(), vec.length);
    }
}
