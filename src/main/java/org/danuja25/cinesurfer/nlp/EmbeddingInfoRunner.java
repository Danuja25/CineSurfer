package org.danuja25.cinesurfer.nlp;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(prefix = "embeddings", name = "info", havingValue = "true")
public class EmbeddingInfoRunner implements CommandLineRunner {
    private static final Logger LOGGER = LoggerFactory.getLogger(EmbeddingInfoRunner.class);
    private final GloveEmbeddingModel model;

    public EmbeddingInfoRunner(GloveEmbeddingModel model) {
        this.model = model;
    }

    @Override
    public void run(String... args) {
        LOGGER.info("Embeddings loaded: vocab={} dim={}", model.getVocabularySize(), model.getDimension());
    }
}
