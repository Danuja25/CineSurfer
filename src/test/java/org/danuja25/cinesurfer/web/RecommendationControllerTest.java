package org.danuja25.cinesurfer.web;

import org.danuja25.cinesurfer.datatransfer.Flix;
import org.danuja25.cinesurfer.dataaccess.model.tag.Tag;
import org.danuja25.cinesurfer.relevancy.MovieRelevancyService;
import org.danuja25.cinesurfer.nlp.GloveEmbeddingModel;
import org.danuja25.cinesurfer.nlp.TagSimilarityService;
import org.danuja25.cinesurfer.service.FlixService;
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
import java.util.Set;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(RecommendationController.class)
@TestPropertySource(properties = "embeddings.glove.filename=embeddings/test.vec")
@Import({GloveEmbeddingModel.class, TagSimilarityService.class, MovieRelevancyService.class})
public class RecommendationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private FlixService flixService;

    @MockBean
    private MapperService mapperService; // Just to address the mapper in application class

    private Flix target;
    private Flix high;
    private Flix medium;
    private Flix none;

    @BeforeEach
    void setup() {
        target = flix(1, "A", "car", "chase", "dinosaur");
        high = flix(2, "B", "automobile", "race", "trex");
        medium = flix(3, "C", "car");
        none = flix(4, "D", "tree");
        when(flixService.getAllFlixes()).thenReturn(List.of(target, high, medium, none));
    }

    @Test
    void returnsSortedResults() throws Exception {
        mockMvc.perform(get("/api/recommendations/{id}/similar", 1)
                        .param("sym", "true")
                        .param("minScore", "0.3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].flixId").value(2))
                .andExpect(jsonPath("$[1].flixId").value(3));
    }

    @Test
    void honorsLimit() throws Exception {
        mockMvc.perform(get("/api/recommendations/{id}/similar", 1)
                        .param("sym", "true")
                        .param("minScore", "0.0")
                        .param("limit", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].flixId").value(2));
    }

    private static Flix flix(long id, String title, String... tagNames) {
        Flix f = new Flix();
        f.setId(id);
        f.setTitle(title);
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
