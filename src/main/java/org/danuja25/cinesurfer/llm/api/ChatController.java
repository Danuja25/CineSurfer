package org.danuja25.cinesurfer.llm.api;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.ArrayList;
import java.util.List;

import jakarta.validation.Valid;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import org.springframework.http.MediaType;

@RestController
@RequestMapping("/api/chat")
@Validated
public class ChatController {

  private final ChatClient chatClient;
  private final MeterRegistry meterRegistry;
  private final Counter chatRequestCounter;
  private final Counter chatErrorCounter;
  private final Timer chatResponseTimer;

  private static final Logger LOGGER = LoggerFactory.getLogger(ChatController.class);

  private static final String SYSTEM_PROMPT = """
    You are a helpful movie research assistant for a personal catalog.
    - If user provides titles/people, resolve them via TMDb tools.
    - For \"latest updates\", first run webSearch(query) for 1–2 relevant queries, then call fetchAndExtract(url) on up to 3 promising links.
    - Focus on concrete, dated updates (release changes, casting, trailers, awards, cancellations).
    - ALWAYS return a short, well-structured summary followed by a bullet list of sources (title + URL).
    - If nothing new is found, say so explicitly.
  """;

  public ChatController(ChatClient.Builder builder, MeterRegistry registry) {
    this.chatClient = builder.build();
    this.meterRegistry = registry;
    this.chatRequestCounter = registry.counter("cinesurfer_chat_requests_total");
    this.chatErrorCounter = registry.counter("cinesurfer_chat_errors_total");
    this.chatResponseTimer = registry.timer("cinesurfer_chat_response_duration");
  }

  @PostMapping
  public Mono<ChatResponse> chat(@Valid @RequestBody ChatRequest req) {
    chatRequestCounter.increment();
    var sample = Timer.start(meterRegistry);

    return Mono.fromCallable(() -> handleChatRequest(req))
        .doOnError(throwable -> chatErrorCounter.increment())
        .doOnTerminate(() -> sample.stop(chatResponseTimer));
  }

  @GetMapping(path="/stream", produces=MediaType.TEXT_EVENT_STREAM_VALUE)
  public Flux<String> stream(@RequestParam String message) {
    return chatClient.prompt().system(SYSTEM_PROMPT).user(message).stream().content();
  }

  private ChatResponse handleChatRequest(ChatRequest req) {
    var userPrompt = new StringBuilder();
    userPrompt.append("User question: ").append(req.getMessage()).append("\n");
    if (req.getMovieTitles() != null && !req.getMovieTitles().isEmpty()) {
      userPrompt.append("Movies to check: ").append(String.join(", ", req.getMovieTitles())).append("\n");
    }
    if (req.getPersonNames() != null && !req.getPersonNames().isEmpty()) {
      userPrompt.append("People to check: ").append(String.join(", ", req.getPersonNames())).append("\n");
    }
    userPrompt.append("Return a JSON object with fields 'answer' (string) and 'sources' (array of {title,url}).");

    var resp = chatClient.prompt()
        .system(SYSTEM_PROMPT)
        .user(userPrompt.toString())
        .call()
        .content();

    try {
      var jsonPart = resp;
      var start = resp.indexOf('{');
      var end = resp.lastIndexOf('}');
      if (start >= 0 && end >= start) {
        jsonPart = resp.substring(start, end + 1);
      }

      var node = new ObjectMapper().readTree(jsonPart);
      if (node.has("answer")) {
        var sources = new ArrayList<SourceLink>();
        var arr = node.path("sources");
        if (arr.isArray()) {
          arr.forEach(n -> sources.add(new SourceLink(
              n.path("title").asText(""),
              n.path("url").asText(""))));
        }
        return new ChatResponse(node.path("answer").asText(resp), sources);
      }
    } catch (Exception e) {
      LOGGER.error("Error reading LLM response", e);
    }
    return new ChatResponse(resp, List.of());
  }
}
