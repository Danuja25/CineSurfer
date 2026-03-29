//package org.danuja25.cinesurfer.llm;
//
//import java.util.Map;
//import org.junit.jupiter.api.Test;
//import org.springframework.ai.chat.client.ChatClient;
//import org.springframework.ai.chat.model.ChatResponse;
//import org.springframework.boot.test.context.SpringBootTest;
//import org.springframework.boot.test.context.TestConfiguration;
//import org.springframework.context.annotation.Bean;
//import org.springframework.http.MediaType;
//import org.springframework.test.web.reactive.server.WebTestClient;
//import org.springframework.beans.factory.annotation.Autowired;
//import reactor.core.publisher.Flux;
//
//@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
//class ChatControllerTest {
//
//  @Autowired
//  WebTestClient web;
//
////  @Test
////  void chatEndpointWorks() {
////    var req = Map.of("message","What’s new about Dune Part Two cast?");
////    web.post().uri("/api/chat")
////      .contentType(MediaType.APPLICATION_JSON)
////      .bodyValue(req)
////      .exchange()
////      .expectStatus().isOk()
////      .expectBody()
////      .jsonPath("$.answer").exists();
////  }
////
////  @TestConfiguration
////  static class StubConfig {
////    @Bean
////    ChatClient chatClient() {
////      return new ChatClient() {
////        @Override
////        public ChatClientRequestSpec prompt() {
////          return new Builder() {
////            @Override public Builder system(String message) { return this; }
////            @Override public Builder user(String message) { return this; }
////            @Override public ChatResponse call() { return () -> "{\"answer\":\"stub\",\"sources\":[]}"; }
////            @Override public Flux<String> stream() { return Flux.just("stub"); }
////          };
////        }
////      };
////    }
////  }
//}
