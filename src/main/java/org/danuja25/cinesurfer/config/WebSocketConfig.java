//package org.danuja25.cinesurfer.config;
//
//import org.springframework.context.annotation.Configuration;
//import org.springframework.web.socket.config.annotation.EnableWebSocket;
//import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
//import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;
//
//@Configuration
//@EnableWebSocket
//public class WebSocketConfig implements WebSocketConfigurer {
//
//    private final FlixWebSocketHandler flixWebSocketHandler;
//
//    public WebSocketConfig(FlixWebSocketHandler flixWebSocketHandler) {
//        this.flixWebSocketHandler = flixWebSocketHandler;
//    }
//
//    @Override
//    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
//        registry.addHandler(flixWebSocketHandler, "/ws/flixes").setAllowedOrigins("*");
//    }
//}