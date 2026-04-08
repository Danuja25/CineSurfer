package org.danuja25.cinesurfer.llm.api;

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
