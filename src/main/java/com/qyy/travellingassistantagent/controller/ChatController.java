package com.qyy.travellingassistantagent.controller;

import com.qyy.travellingassistantagent.service.ChatService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

@RestController
@Slf4j
public class ChatController {
    @Resource
    private ChatService chatService;

    @PostMapping("/chat/sync")
    public String chatBySync(@RequestParam String question,
                             @RequestParam(defaultValue = "default") String sessionId) {
        return chatService.chat(question, sessionId);
    }

    @PostMapping(value = "/chat/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<String> chatBySSE(@RequestParam String question,
                                  @RequestParam(defaultValue = "default") String sessionId) {
        return chatService.chatWithStream(question, sessionId);
    }

    /**
     * 兼容旧前端路径 /chat（与流式接口一致）。
     */
    @PostMapping(value = "/chat", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<String> chat(@RequestParam String question,
                             @RequestParam(defaultValue = "default") String sessionId) {
        return chatService.chatWithStream(question, sessionId);
    }
}
