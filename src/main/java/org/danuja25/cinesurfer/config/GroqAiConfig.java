package org.danuja25.cinesurfer.config;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.ai.openai.api.OpenAiApi;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;
import org.springframework.web.reactive.function.client.WebClient;

@Configuration
@EnableConfigurationProperties(GroqProperties.class)
@ConditionalOnProperty(prefix = "cinesurfer.groq", name = "enabled", havingValue = "true", matchIfMissing = false)
public class GroqAiConfig {

    private final GroqProperties groqProperties;

    public GroqAiConfig(GroqProperties groqProperties) {
        this.groqProperties = groqProperties;
    }

    @Bean
    public OpenAiApi groqApi() {
        return new OpenAiApi(
                groqProperties.getBaseUrl(),
                groqProperties.getApiKey(),
                RestClient.builder(),
                WebClient.builder()
        );
    }

    @Bean
    public OpenAiChatModel groqChatModel(OpenAiApi groqApi) {
        OpenAiChatOptions options = OpenAiChatOptions.builder()
                .model(groqProperties.getModel())
                .temperature(groqProperties.getTemperature())
                .maxTokens(groqProperties.getMaxTokens())
                .topP(groqProperties.getTopP())
                .build();
        return OpenAiChatModel.builder().openAiApi(groqApi).defaultOptions(options).build();
    }

    @Bean
    public ChatClient groqChatClient(OpenAiChatModel groqChatModel) {
        return ChatClient.builder(groqChatModel).build();
    }
}