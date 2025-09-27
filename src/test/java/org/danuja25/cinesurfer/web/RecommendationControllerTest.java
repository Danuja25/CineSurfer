package org.danuja25.cinesurfer.web;

import org.danuja25.cinesurfer.config.TestSecurityConfig;
import org.danuja25.cinesurfer.dataaccess.model.tag.Tag;
import org.danuja25.cinesurfer.datatransfer.Flix;
import org.danuja25.cinesurfer.handler.RelevancyHandler;
import org.danuja25.cinesurfer.service.MapperService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(RecommendationController.class)
@Import(TestSecurityConfig.class)  // Import the test security configuration
@TestPropertySource(properties = "embeddings.glove.filename=embeddings/test.vec")
public class RecommendationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private MapperService mapperService; // Just to address the mapper in application class

    @MockBean
    private RelevancyHandler relevancyHandler;

    private Flix high;
    private Flix medium;

    @BeforeEach
    void setup() {
        high = flix(2, "B", "automobile", "race", "trex");
        medium = flix(3, "C", "car");
    }

    @Test
    void returnsSortedResults() throws Exception {
        when(relevancyHandler.getRelevantFlixes(1L, 10, 0.3))
                .thenReturn(List.of(recommendation(high, 0.9), recommendation(medium, 0.6)));

        mockMvc.perform(get("/api/recommendations/{id}/similar", 1)
                        .param("minScore", "0.3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].flix.id").value(2))
                .andExpect(jsonPath("$[1].flix.id").value(3));

        verify(relevancyHandler).getRelevantFlixes(1L, 10, 0.3);
    }

    @Test
    void honorsLimit() throws Exception {
        when(relevancyHandler.getRelevantFlixes(1L, 1, 0.0))
                .thenReturn(List.of(recommendation(high, 0.8)));

        mockMvc.perform(get("/api/recommendations/{id}/similar", 1)
                        .param("minScore", "0.0")
                        .param("limit", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].flix.id").value(2));

        verify(relevancyHandler).getRelevantFlixes(1L, 1, 0.0);
    }

    private static Flix flix(long id, String title, String... tagNames) {
        Flix f = new Flix();
        f.setId(id);
        f.setTitle(title);
        HashSet<Tag> tags = new HashSet<>();
        Arrays.stream(tagNames).forEach(n -> {
            Tag t = new Tag();
            t.setName(n);
            tags.add(t);
        });
        f.setTags(tags);
        return f;
    }

    private static RelevancyHandler.RecommendationDto recommendation(Flix flix, double score) {
        return new RelevancyHandler.RecommendationDto(flix, score);
    }
}