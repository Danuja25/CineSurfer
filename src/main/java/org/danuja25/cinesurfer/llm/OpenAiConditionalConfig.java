package org.danuja25.cinesurfer.llm;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.model.chat.client.autoconfigure.ChatClientAutoConfiguration;
import org.springframework.ai.model.openai.autoconfigure.OpenAiChatAutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionMessage;
import org.springframework.boot.autoconfigure.condition.ConditionOutcome;
import org.springframework.boot.autoconfigure.condition.SpringBootCondition;
import org.springframework.context.annotation.ConditionContext;
import org.springframework.context.annotation.Conditional;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.core.type.AnnotatedTypeMetadata;

/**
 * Conditionally imports the OpenAI and ChatClient auto-configurations only
 * when the API key is actually provided (non-blank). This prevents the
 * application from failing to start when no AI/Groq key is configured
 * (e.g. in Minikube dev environments).
 * <p>
 * Both auto-configuration classes are excluded globally in
 * {@link org.danuja25.cinesurfer.CineSurferApplication} and re-imported
 * here only when the property resolves to a non-blank value.
 */
@Configuration
@Conditional(OpenAiConditionalConfig.ApiKeyPresentCondition.class)
@Import({ OpenAiChatAutoConfiguration.class, ChatClientAutoConfiguration.class })
public class OpenAiConditionalConfig {

    private static final Logger LOGGER = LoggerFactory.getLogger(OpenAiConditionalConfig.class);

    public OpenAiConditionalConfig() {
        LOGGER.info("OpenAI API key detected — enabling Spring AI OpenAI chat integration");
    }

    /**
     * Custom condition that matches only when {@code spring.ai.openai.api-key}
     * resolves to a non-blank string. This correctly handles the case where the
     * property defaults to an empty string via {@code ${GROQ_API_KEY:}}.
     */
    static class ApiKeyPresentCondition extends SpringBootCondition {

        private static final String PROPERTY = "spring.ai.openai.api-key";

        @Override
        public ConditionOutcome getMatchOutcome(ConditionContext context,
                AnnotatedTypeMetadata metadata) {
            String apiKey = context.getEnvironment().getProperty(PROPERTY);
            if (apiKey != null && !apiKey.isBlank()) {
                return ConditionOutcome.match(
                        ConditionMessage.forCondition("OpenAI API Key")
                                .found("non-blank value").items(PROPERTY));
            }
            return ConditionOutcome.noMatch(
                    ConditionMessage.forCondition("OpenAI API Key")
                            .didNotFind("non-blank value").items(PROPERTY));
        }
    }
}
