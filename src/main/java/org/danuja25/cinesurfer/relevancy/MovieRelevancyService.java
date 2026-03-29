package org.danuja25.cinesurfer.relevancy;

import org.danuja25.cinesurfer.datatransfer.Flix;
import org.danuja25.cinesurfer.datatransfer.Tag;
import org.danuja25.cinesurfer.nlp.TagSimilarityService;
import org.springframework.stereotype.Service;

import java.util.Set;

@Service
public class MovieRelevancyService {
    private final TagSimilarityService tagSimilarityService;

    public MovieRelevancyService(TagSimilarityService tagSimilarityService) {
        this.tagSimilarityService = tagSimilarityService;
    }

    public double calculateRelevancy(Flix a, Flix b) {
        if (a == null || b == null)
            return 0.0;
        if (a.getId() == b.getId())
            return 1.0;
        Set<Tag> tagsA = a.getTags();
        Set<Tag> tagsB = b.getTags();
        if (tagsA == null || tagsA.isEmpty() || tagsB == null || tagsB.isEmpty())
            return 0.0;

        double sum = 0.0;
        for (Tag ta : tagsA) {
            double best = 0.0;
            for (Tag tb : tagsB) {
                double sim = tagSimilarityService.computeTagSimilarity(ta.name(), tb.name());
                if (sim > best) {
                    best = sim;
                }
            }
            sum += best;
        }
        return sum / tagsA.size();
    }

    public double calculateTagEquality(Flix a, Flix b) {
        if (a == null || b == null)
            return 0.0;
        if (a.getId() == b.getId())
            return 1.0;
        Set<Tag> tagsA = a.getTags();
        Set<Tag> tagsB = b.getTags();
        if (tagsA == null || tagsA.isEmpty() || tagsB == null || tagsB.isEmpty())
            return 0.0;

        double count = 0;
        for (Tag ta : tagsA) {
            for (Tag tb : tagsB) {
                if (ta.name().equalsIgnoreCase(tb.name())) {
                    count++;
                    break;
                }
            }
        }
        return count / tagsA.size() * 100;
    }

    public double calculateRelevancySymmetric(Flix a, Flix b) {
        double ab = calculateRelevancy(a, b);
        double ba = calculateRelevancy(b, a);
        double relevancyScore = (ab + ba) / 2.0;
        double equalityScore = calculateTagEquality(a, b);
        return (equalityScore * 2 / 3) + (relevancyScore / 3);
    }

    public double calculateEqualityWithExistingScore(Flix a, Flix b, double score) {
        double equalityScore = calculateTagEquality(a, b);
        return (equalityScore * 2 / 3) + (score / 3);
    }
}
