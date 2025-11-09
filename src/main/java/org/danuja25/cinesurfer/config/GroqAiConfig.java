package org.danuja25.cinesurfer.config;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.ai.openai.api.OpenAiApi;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;
import org.springframework.web.reactive.function.client.WebClient;

@Configuration
public class GroqAiConfig {

    @Value("${cinesurfer.groq.api-key}")
    private String groqApiKey;

    @Value("${cinesurfer.groq.base-url:https://api.groq.com/openai/v1}")
    private String groqBaseUrl;

    @Value("${cinesurfer.groq.model:llama-3.1-70b-versatile}")
    private String groqModel;

    @Value("${cinesurfer.groq.temperature:0.1}")
    private Double temperature;

    @Value("${cinesurfer.groq.max-tokens:500}")
    private Integer maxTokens;

    /**
     * Creates OpenAI API instance configured for Groq
     */
    @Bean
    public OpenAiApi groqApi() {
        return new OpenAiApi(groqBaseUrl, groqApiKey, RestClient.builder(), WebClient.builder());
    }

    /**
     * Creates chat model configured for Groq with metadata extraction settings
     */
    @Bean
    public OpenAiChatModel groqChatModel(OpenAiApi groqApi) {
        OpenAiChatOptions options = OpenAiChatOptions.builder()
                .model(groqModel)
                .temperature(temperature)
                .maxTokens(maxTokens)
                .topP(1.0)
                .build();

        return new OpenAiChatModel(groqApi, options);
    }

    /**
     * Creates ChatClient for fluent API interactions with Groq
     */
    @Bean
    public ChatClient groqChatClient(OpenAiChatModel groqChatModel) {
        return ChatClient.builder(groqChatModel).build();
    }
}