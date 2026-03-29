package org.danuja25.cinesurfer;

import org.danuja25.cinesurfer.service.MapperService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication(exclude = {
		org.springframework.ai.model.openai.autoconfigure.OpenAiChatAutoConfiguration.class,
		org.springframework.ai.model.chat.client.autoconfigure.ChatClientAutoConfiguration.class,
		org.springframework.ai.model.openai.autoconfigure.OpenAiAudioSpeechAutoConfiguration.class,
		org.springframework.ai.model.openai.autoconfigure.OpenAiAudioTranscriptionAutoConfiguration.class,
		org.springframework.ai.model.openai.autoconfigure.OpenAiImageAutoConfiguration.class,
		org.springframework.ai.model.openai.autoconfigure.OpenAiEmbeddingAutoConfiguration.class,
		org.springframework.ai.model.openai.autoconfigure.OpenAiModerationAutoConfiguration.class,
})
@EnableAsync
@ConfigurationPropertiesScan
public class CineSurferApplication implements CommandLineRunner {
	private static final Logger LOGGER = LoggerFactory.getLogger(CineSurferApplication.class);

	public static void main(String[] args) {
		LOGGER.info("=================================================");
		LOGGER.info("Starting CineSurfer Library Application...");
		LOGGER.info("=================================================");
		SpringApplication.run(CineSurferApplication.class, args);
	}

	@Override
	public void run(String... args) throws Exception {
		LOGGER.info("=================================================");
		LOGGER.info("CineSurfer Library Application Started Successfully!");
		LOGGER.info("Running initialization tasks...");
		LOGGER.info("=================================================");
	}
}
