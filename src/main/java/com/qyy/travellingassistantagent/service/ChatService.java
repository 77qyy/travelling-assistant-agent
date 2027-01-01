package com.qyy.travellingassistantagent.service;

import reactor.core.publisher.Flux;

public interface ChatService {
    String chat(String question, String sessionId);
    Flux<String> chatWithStream(String question, String sessionId);
}
