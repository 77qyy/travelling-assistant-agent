package com.qyy.travellingassistantagent.factory;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.api.Advisor;
import org.springframework.ai.chat.model.ChatModel;

/**
 * ChatClient 组装工具。无请求级状态，用静态方法即可，不必做成 Spring Bean。
 */
public final class ChatClientFactory {

    private ChatClientFactory() {
    }

    public static ChatClient create(ChatModel chatModel, String systemPrompt) {
        return ChatClient.builder(chatModel)
                .defaultSystem(systemPrompt)
                .build();
    }

    public static ChatClient create(ChatModel chatModel, String systemPrompt, Advisor... advisors) {
        return ChatClient.builder(chatModel)
                .defaultSystem(systemPrompt)
                .defaultAdvisors(advisors)
                .build();
    }
}
