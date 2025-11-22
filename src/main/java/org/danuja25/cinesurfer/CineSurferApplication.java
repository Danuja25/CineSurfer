package org.danuja25.cinesurfer;

import org.danuja25.cinesurfer.service.MapperService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.autoconfigure.openai.OpenAiAutoConfiguration;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication(exclude = {
        OpenAiAutoConfiguration.class
})
@EnableAsync
@ConfigurationPropertiesScan
public class CineSurferApplication implements CommandLineRunner {
	private static final Logger LOGGER = LoggerFactory.getLogger(CineSurferApplication.class);

	@Autowired
	private MapperService mapperService;

	public static void main(String[] args) {
		LOGGER.info("=================================================");
		LOGGER.info("Starting CineSurfer Application...");
		LOGGER.info("=================================================");
		SpringApplication.run(CineSurferApplication.class, args);
	}

        @Override
        public void run(String... args) throws Exception {
			LOGGER.info("=================================================");
			LOGGER.info("CineSurfer Application Started Successfully!");
			LOGGER.info("Running initialization tasks...");
			LOGGER.info("=================================================");
		mapperService.map();
//		mapperService.downloadPosters();
//		mapperService.downloadCastPhotos();
//		mapperService.mapImdbIds();
//		mapperService.mapCastAndTags();
//		mapperService.calculateRelevancies();// Update so that it'll only take ones without scores
	}
}
