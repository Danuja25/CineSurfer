//package org.danuja25.cinesurfer.config;
//
//import org.danuja25.cinesurfer.service.FlixService;
//import org.danuja25.cinesurfer.datatransfer.Flix;
//import org.springframework.stereotype.Component;
//import org.springframework.web.socket.TextMessage;
//import org.springframework.web.socket.WebSocketSession;
//import org.springframework.web.socket.handler.TextWebSocketHandler;
//import com.fasterxml.jackson.databind.ObjectMapper;
//
//import java.util.List;
//
//@Component
//public class FlixWebSocketHandler extends TextWebSocketHandler {
//
//    private final FlixService flixService;
//    private final ObjectMapper objectMapper;
//
//    public FlixWebSocketHandler(FlixService flixService, ObjectMapper objectMapper) {
//        this.flixService = flixService;
//        this.objectMapper = objectMapper;
//    }
//
//    @Override
//    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
//        List<Flix> flixes = flixService.getAllFlixes();
//        String flixesJson = objectMapper.writeValueAsString(flixes);
//        session.sendMessage(new TextMessage(flixesJson));
//    }
//}
