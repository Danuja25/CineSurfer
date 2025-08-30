package org.danuja25.cinesurfer.relevancy;

import org.danuja25.cinesurfer.datatransfer.Flix;
import org.danuja25.cinesurfer.dataaccess.model.tag.Tag;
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
        if (a == null || b == null) return 0.0;
        if (a.getId() == b.getId()) return 1.0;
        Set<Tag> tagsA = a.getTags();
        Set<Tag> tagsB = b.getTags();
        if (tagsA == null || tagsA.isEmpty() || tagsB == null || tagsB.isEmpty()) return 0.0;

        double sum = 0.0;
        for (Tag ta : tagsA) {
            double best = 0.0;
            for (Tag tb : tagsB) {
                double sim = tagSimilarityService.computeTagSimilarity(ta.getName(), tb.getName());
                if (sim > best) {
                    best = sim;
                }
            }
            sum += best;
        }
        return sum / tagsA.size();
    }

    public double calculateRelevancySymmetric(Flix a, Flix b) {
        double ab = calculateRelevancy(a, b);
        double ba = calculateRelevancy(b, a);
        return (ab + ba) / 2.0;
    }
}
