package org.danuja25.cinesurfer.controller;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import org.danuja25.cinesurfer.dataaccess.model.flix.FlixEntity;
import org.danuja25.cinesurfer.dataaccess.model.flix.FlixRepository;
import org.danuja25.cinesurfer.datatransfer.FlixType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class FlixControllerIT {

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private FlixRepository flixRepository;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @BeforeEach
    void setUp() {
        flixRepository.deleteAll();
        FlixEntity first = new FlixEntity();
        first.setName("Test Movie 1");
        first.setType(FlixType.MOVIE);
        first.setYear(2020);
        first.setDisk("disk");
        first.setPath("/movies/test1");
        first.setSize(BigDecimal.ONE);

        FlixEntity second = new FlixEntity();
        second.setName("Test Movie 2");
        second.setType(FlixType.MOVIE);
        second.setYear(2021);
        second.setDisk("disk");
        second.setPath("/movies/test2");
        second.setSize(BigDecimal.TEN);

        flixRepository.save(first);
        flixRepository.save(second);
    }

    @Test
    void shouldReturnFlixesWithPagination() throws Exception {
        ResponseEntity<String> response = restTemplate.getForEntity(baseUrl() + "/v1/flix?page=0&size=1", String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode root = objectMapper.readTree(response.getBody());
        assertThat(root.get("content")).hasSize(1);
        assertThat(root.get("totalElements").asInt()).isEqualTo(2);
    }

    private String baseUrl() {
        return "http://localhost:" + port;
    }
}
