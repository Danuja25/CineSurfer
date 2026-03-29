//package org.danuja25.cinesurfer.llm.api;
//
//import org.junit.jupiter.api.Test;
//import org.springframework.ai.chat.client.ChatClient;
//import org.springframework.ai.chat.client.ChatClientRequestSpec;
//import org.springframework.ai.chat.client.ChatClientResponseSpec;
//import org.springframework.ai.chat.model.ChatResponse;
//import reactor.core.publisher.Flux;
//
//import static org.junit.jupiter.api.Assertions.*;
//
//class ChatControllerJsonParseTest {
//
//    @Test
//    void extractsJsonFromVerboseResponse() {
//        var mixed = "To find... {\"answer\":\"a\",\"sources\":[{\"title\":\"t\",\"url\":\"u\"}]} thanks";
//        ChatClient.Builder builder = new StubBuilder(mixed);
//        var controller = new ChatController(builder);
//
//        var req = new ChatRequest();
//        req.setMessage("hi");
//
//        var res = controller.chat(req).block();
//        assertEquals("a", res.getAnswer());
//        assertEquals(1, res.getSources().size());
//        assertEquals("t", res.getSources().get(0).getTitle());
//        assertEquals("u", res.getSources().get(0).getUrl());
//    }
//
//    static class StubBuilder implements ChatClient.Builder {
//        private final String resp;
//        StubBuilder(String resp) { this.resp = resp; }
//        @Override
//        public ChatClient build() {
//            return new ChatClient() {
//                @Override
//                public ChatClientRequestSpec prompt() {
//                    return new ChatClientRequestSpec() {
//                        @Override public ChatClientRequestSpec system(String message) { return this; }
//                        @Override public ChatClientRequestSpec user(String message) { return this; }
//                        @Override public ChatClientResponseSpec call() {
//                            return new ChatClientResponseSpec() {
//                                @Override public ChatResponse chatResponse() { return () -> resp; }
//                                @Override public String content() { return resp; }
//                            };
//                        }
//                        @Override public Flux<String> stream() { return Flux.empty(); }
//                    };
//                }
//            };
//        }
//    }
//}
