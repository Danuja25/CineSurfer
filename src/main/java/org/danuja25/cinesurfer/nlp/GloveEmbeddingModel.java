package org.danuja25.cinesurfer.nlp;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

@Component
@ConditionalOnProperty(prefix = "embeddings.glove", name = "enabled", havingValue = "true", matchIfMissing = true)
public class GloveEmbeddingModel implements WordEmbeddingModel {
    private final String fileName;
    private final Cache<String, double[]> cache;
    private Map<String, double[]> embeddings = Collections.emptyMap();
    private int dimension = 0;

    public GloveEmbeddingModel(@Value("${embeddings.glove.filename:embeddings/glove.6B.100d.txt}") String fileName) {
        this.fileName = fileName;
        this.cache = Caffeine.newBuilder().maximumSize(10_000).build();
    }

    @PostConstruct
    public void init() {
        try {
            ClassPathResource resource = new ClassPathResource(fileName);
            if (!resource.exists()) {
                throw new IllegalStateException("Embedding file not found: " + fileName);
            }
            Map<String, double[]> map = new HashMap<>();
            try (InputStream is = resource.getInputStream();
                 BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
                String line;
                while ((line = br.readLine()) != null) {
                    line = line.trim();
                    if (line.isEmpty()) continue;
                    String[] parts = line.split("\\s+");
                    if (parts.length < 2) continue;
                    String word = parts[0];
                    int dim = parts.length - 1;
                    if (dimension == 0) {
                        dimension = dim;
                    }
                    double[] vec = new double[dim];
                    for (int i = 0; i < dim; i++) {
                        vec[i] = Double.parseDouble(parts[i + 1]);
                    }
                    map.put(word, vec);
                }
            }
            this.embeddings = Collections.unmodifiableMap(map);
        } catch (IOException e) {
            throw new IllegalStateException("Failed to load embeddings from " + fileName, e);
        }
    }

    @Override
    public boolean contains(String word) {
        return getVector(word) != null;
    }

    @Override
    public double[] getVector(String word) {
        if (word == null) return null;
        String norm = normalize(word);
        double[] cached = cache.getIfPresent(norm);
        if (cached != null) return cached;
        double[] vec = embeddings.get(norm);
        if (vec != null) cache.put(norm, vec);
        return vec;
    }

    public int getVocabularySize() {
        return embeddings.size();
    }

    public int getDimension() {
        return dimension;
    }

    private static final Pattern SPACE = Pattern.compile("\\s+");
    private static final Pattern PUNCT = Pattern.compile("[^\\w\\s-]");

    public static String normalize(String word) {
        String s = word.toLowerCase(Locale.ROOT).trim();
        s = PUNCT.matcher(s).replaceAll("");
        s = SPACE.matcher(s).replaceAll(" ");
        s = s.replace(' ', '_');
        return s;
    }
}
