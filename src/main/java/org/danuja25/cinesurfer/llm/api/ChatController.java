package org.danuja25.cinesurfer.llm.api;

import jakarta.validation.Valid;
import org.danuja25.cinesurfer.llm.ChatBotService;
import org.danuja25.cinesurfer.llm.security.ChatInputSanitizer;
import org.danuja25.cinesurfer.llm.security.ChatRateLimiter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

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
 * Security measures applied:
 * <ul>
 *   <li>JWT authentication (via SecurityConfig)</li>
 *   <li>Input validation with size constraints</li>
 *   <li>Per-user rate limiting</li>
 *   <li>Secure logging (truncated messages)</li>
 * </ul>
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
  public ChatBotResponse chat(@Valid @RequestBody ChatBotRequest request, Principal principal) {
    String userId = principal != null ? principal.getName() : "anonymous";

    // Secure logging — truncate user message to avoid leaking full prompts
    LOGGER.info("Chat request from user [{}]: {}", userId,
            ChatInputSanitizer.truncateForLog(request.message(), LOG_TRUNCATE_LENGTH));

    // Per-user rate limiting
    if (!chatRateLimiter.tryConsume(userId)) {
      throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
              "Chat rate limit exceeded. Please try again later.");
    }

    if (chatBotService.isEmpty()) {
       return new ChatBotResponse("AI features are currently disabled because an API key is not configured.", List.of());
    }

    return chatBotService.get().chat(request.message(), request.history());
  }
}
