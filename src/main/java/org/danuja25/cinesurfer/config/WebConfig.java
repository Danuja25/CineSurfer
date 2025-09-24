package org.danuja25.cinesurfer.config;

import io.netty.channel.ChannelOption;
import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.netty.http.client.HttpClient;

@Configuration
public class WebConfig {

  @Bean
  WebClient.Builder webClientBuilder() {
    var http = HttpClient.create()
        .responseTimeout(Duration.ofSeconds(15))
        .option(ChannelOption.CONNECT_TIMEOUT_MILLIS, 6000);

    return WebClient.builder()
        .clientConnector(new ReactorClientHttpConnector(http))
        .defaultHeaders(h -> h.add(HttpHeaders.USER_AGENT, "MovieCatalogBot/1.0"));
  }

  @Bean
  CorsConfigurationSource corsConfigurationSource(@Value("${app.cors.allowed-origins}") String allowed) {
    var cfg = new CorsConfiguration();
    cfg.setAllowedOrigins(Arrays.asList(allowed.split(",")));
    cfg.setAllowedMethods(List.of("GET", "POST", "OPTIONS", "PUT", "DELETE"));
    cfg.setAllowedHeaders(List.of("Authorization", "Content-Type", "Accept"));
    cfg.setAllowCredentials(true);
    cfg.setMaxAge(3600L);
    var source = new UrlBasedCorsConfigurationSource();
    source.registerCorsConfiguration("/api/**", cfg);
    source.registerCorsConfiguration("/v1/**", cfg);
    return source;
  }
}
