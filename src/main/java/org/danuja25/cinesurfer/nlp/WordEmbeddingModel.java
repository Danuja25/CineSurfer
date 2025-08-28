package org.danuja25.cinesurfer.nlp;

public interface WordEmbeddingModel {
    boolean contains(String word);
    double[] getVector(String word);

    static double cosineSimilarity(double[] v1, double[] v2) {
        if (v1 == null || v2 == null) return 0.0;
        int len = Math.min(v1.length, v2.length);
        double dot = 0.0;
        double norm1 = 0.0;
        double norm2 = 0.0;
        for (int i = 0; i < len; i++) {
            dot += v1[i] * v2[i];
            norm1 += v1[i] * v1[i];
            norm2 += v2[i] * v2[i];
        }
        if (norm1 == 0.0 || norm2 == 0.0) return 0.0;
        return dot / (Math.sqrt(norm1) * Math.sqrt(norm2));
    }
}
