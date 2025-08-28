package org.danuja25.cinesurfer.nlp;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.stereotype.Service;

@Service
public class TagSimilarityService {
    private final WordEmbeddingModel model;
    private final Cache<String, Double> cache = Caffeine.newBuilder().maximumSize(10_000).build();

    public TagSimilarityService(WordEmbeddingModel model) {
        this.model = model;
    }

    public double computeTagSimilarity(String tagA, String tagB) {
        if (tagA == null || tagB == null) return 0.0;
        String key = buildKey(tagA, tagB);
        Double cached = cache.getIfPresent(key);
        if (cached != null) return cached;
        double[] v1 = model.getVector(tagA);
        double[] v2 = model.getVector(tagB);
        double sim = (v1 == null || v2 == null) ? 0.0 : WordEmbeddingModel.cosineSimilarity(v1, v2);
        cache.put(key, sim);
        return sim;
    }

    private String buildKey(String a, String b) {
        return a.compareTo(b) <= 0 ? a + "|" + b : b + "|" + a;
    }
}
