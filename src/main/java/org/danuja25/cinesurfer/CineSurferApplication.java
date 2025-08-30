package org.danuja25.cinesurfer;

import org.danuja25.cinesurfer.service.MapperService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@SpringBootApplication
public class CineSurferApplication implements CommandLineRunner {

	@Autowired
	private MapperService mapperService;

	public static void main(String[] args) {
		SpringApplication.run(CineSurferApplication.class, args);
	}

	@Bean
	public WebMvcConfigurer corsConfigurer() {
		return new WebMvcConfigurer() {
			@Override
			public void addCorsMappings(CorsRegistry registry) {
				registry.addMapping("/**").allowedOrigins("*");
			}
		};
	}


	@Override
	public void run(String... args) throws Exception {
//		mapperService.map();
//		mapperService.downloadPosters();
//		mapperService.downloadCastPhotos();
//		mapperService.mapImdbIds();
//		mapperService.mapCastAndTags();
//		mapperService.calculateRelevancies();// Update so that it'll only take ones without scores
	}
}
