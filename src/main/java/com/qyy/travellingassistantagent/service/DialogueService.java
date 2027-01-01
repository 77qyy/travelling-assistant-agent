package com.qyy.travellingassistantagent.service;

import reactor.core.publisher.Flux;

/**
 * 普通旅游问答（CHAT），不走行程规划 Agent。
 */
public interface DialogueService {

    String dialogue(String question, String sessionId);

    Flux<String> dialogueWithStream(String question, String sessionId);
}
