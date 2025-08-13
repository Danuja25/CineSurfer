package org.danuja25.cinesurfer.security;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

import java.util.UUID;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
public class DenyByDefaultForceBrowsingTest {

    @Autowired
    private MockMvc mockMvc;

//    @Test
//    public void redirectToLoginPageWhenViewingWithoutLogin() throws Exception {
//        mockMvc.perform(MockMvcRequestBuilders.get("/v1/cast").with(csrf()))
//                .andExpect(redirectedUrl("http://localhost/login"));
//    }
//
//    @Test
//    public void redirectToLoginPageWhenRequestingRandomUrlWithoutLogin() throws Exception {
//        mockMvc.perform(MockMvcRequestBuilders.get("/" + UUID.randomUUID()))
//                .andExpect(redirectedUrl("http://localhost/login"));
//    }
//
//    @Test
//    @WithMockUser
//    public void permitViewingWhenLoggedIn() throws Exception {
//        mockMvc.perform(MockMvcRequestBuilders.get("/v1/cast").param("id", "1"))
//                .andExpect(status().is2xxSuccessful());
//    }
}
