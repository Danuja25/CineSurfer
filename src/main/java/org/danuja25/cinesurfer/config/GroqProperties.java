package org.danuja25.cinesurfer.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@ConfigurationProperties(prefix = "cinesurfer.groq")
@Validated
public class GroqProperties {

    @NotBlank(message = "Groq API key must not be blank")
    private String apiKey;

    @NotBlank(message = "Groq base URL must not be blank")
    private String baseUrl = "https://api.groq.com/openai/v1";

    @NotBlank(message = "Groq model must not be blank")
    private String model = "llama-3.1-70b-versatile";

    /**
     * Temperature for response generation (0.0 - 2.0)
     * Lower values make output more focused and deterministic
     */
    @NotNull(message = "Temperature must not be null")
    private Double temperature = 0.1;

    @Positive(message = "Max tokens must be positive")
    private Integer maxTokens = 500;

    /**
     * Top P value for nucleus sampling (0.0 - 1.0)
     */
    private Double topP = 1.0;

    private boolean enabled = true;

    @Positive(message = "Requests per minute must be positive")
    private Integer requestsPerMinute = 20;

    @Positive(message = "Batch size must be positive")
    private Integer batchSize = 50;

    public String getApiKey() {
        return apiKey;
}

    public void setApiKey(String apiKey) {
        this.apiKey = apiKey;
    }

    public String getBaseUrl() {
        return baseUrl;
    }

    public void setBaseUrl(String baseUrl) {
        this.baseUrl = baseUrl;
    }

    public String getModel() {
        return model;
    }

    public void setModel(String model) {
        this.model = model;
    }

    public Double getTemperature() {
        return temperature;
    }

    public void setTemperature(Double temperature) {
        this.temperature = temperature;
    }

    public Integer getMaxTokens() {
        return maxTokens;
    }

    public void setMaxTokens(Integer maxTokens) {
        this.maxTokens = maxTokens;
    }

    public Double getTopP() {
        return topP;
    }

    public void setTopP(Double topP) {
        this.topP = topP;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public Integer getRequestsPerMinute() {
        return requestsPerMinute;
    }

    public void setRequestsPerMinute(Integer requestsPerMinute) {
        this.requestsPerMinute = requestsPerMinute;
    }

    public Integer getBatchSize() {
        return batchSize;
    }

    public void setBatchSize(Integer batchSize) {
        this.batchSize = batchSize;
    }
}