package org.danuja25.cinesurfer.llm.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.danuja25.cinesurfer.llm.ChatBotService;
import org.danuja25.cinesurfer.llm.security.ChatInputSanitizer;
import org.danuja25.cinesurfer.llm.security.ChatRateLimiter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.Optional;
import java.util.List;

/**
 * REST controller for the AI chatbot endpoint.
 * Delegates to {@link ChatBotService} which uses Spring AI's
 * provider-agnostic {@code ChatClient} with tool calling.
 * <p>
 * Only active when ChatBotService is available (i.e., an OpenAI API key is configured).
 * <p>
 * Security measures applied at this layer:
 * <ul>
 *   <li>JWT authentication (via SecurityConfig)</li>
 *   <li>Input validation with size constraints (via {@link ChatBotRequest} annotations)</li>
 *   <li>Per-user rate limiting (via {@link ChatRateLimiter})</li>
 *   <li>Secure logging (truncated messages)</li>
 * </ul>
 * LLM-level security (input sanitisation, prompt injection, output guardrails)
 * is handled by the Spring AI advisor chain in {@link ChatBotService}.
 */
@RestController
@RequestMapping("/api/chat")
@Validated
@Tag(name = "LLM Chat", description = "AI-powered movie chatbot with tool calling, per-user rate limiting, and conversation history")
public class ChatController {

  private static final Logger LOGGER = LoggerFactory.getLogger(ChatController.class);
  private static final int LOG_TRUNCATE_LENGTH = 100;

  private final Optional<ChatBotService> chatBotService;
  private final ChatRateLimiter chatRateLimiter;

  public ChatController(Optional<ChatBotService> chatBotService, ChatRateLimiter chatRateLimiter) {
    this.chatBotService = chatBotService;
    this.chatRateLimiter = chatRateLimiter;
  }

  /**
   * Chat with the AI assistant about movies in your catalog.
   * The LLM will automatically query the local database and
   * search the web as needed.
   */
  @Operation(
          summary = "Chat with the AI assistant",
          description = """
                  Send a message to the AI assistant about movies and TV shows in your CineSurfer catalog.
                  The LLM will automatically query the local database and search the web as needed.

                  **Rate Limiting:** Each user is limited to a fixed number of requests per minute.
                  The `X-RateLimit-Remaining` header shows remaining quota.

                  **Conversation History:** Include previous messages via the `history` array (max 20 messages)
                  to maintain context across turns. Each message has a `role` (user/assistant) and `content`.""")
  @ApiResponses({
          @ApiResponse(responseCode = "200", description = "Chat response returned",
                  headers = @Header(name = "X-RateLimit-Remaining", description = "Remaining rate limit tokens",
                          schema = @Schema(type = "integer"))),
          @ApiResponse(responseCode = "429", description = "Rate limit exceeded – retry after 60 seconds",
                  headers = @Header(name = "Retry-After", description = "Seconds to wait before retrying",
                          schema = @Schema(type = "integer")),
                  content = @Content)
  })
  @PostMapping(produces = MediaType.APPLICATION_JSON_VALUE)
  public ResponseEntity<ChatBotResponse> chat(@Valid @RequestBody ChatBotRequest request, Principal principal) {
    String userId = principal != null ? principal.getName() : "anonymous";

    // Secure logging — truncate user message to avoid leaking full prompts
    LOGGER.info("Chat request from user [{}]: {}", userId,
            ChatInputSanitizer.truncateForLog(request.message(), LOG_TRUNCATE_LENGTH));

    if (chatBotService.isEmpty()) {
       return ResponseEntity.ok(
               new ChatBotResponse("AI features are currently disabled because an API key is not configured.", List.of()));
    }

    // Per-user rate limiting
    if (!chatRateLimiter.tryConsume(userId)) {
      LOGGER.warn("Rate limit exceeded for user [{}] on chat endpoint", userId);
      return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
              .header(HttpHeaders.RETRY_AFTER, "60")
              .header("X-RateLimit-Remaining", "0")
              .body(new ChatBotResponse("You've sent too many requests. Please wait a moment and try again.", List.of()));
    }

    long remaining = chatRateLimiter.getAvailableTokens(userId);
    ChatBotResponse response = chatBotService.get().chat(request.message(), request.history());

    return ResponseEntity.ok()
            .header("X-RateLimit-Remaining", String.valueOf(remaining))
            .body(response);
  }
}
