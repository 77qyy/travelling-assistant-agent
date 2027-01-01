package com.qyy.travellingassistantagent.service.serviceImpl;

import com.qyy.travellingassistantagent.constant.IntentType;
import com.qyy.travellingassistantagent.constant.Prompt;
import com.qyy.travellingassistantagent.factory.ChatClientFactory;
import com.qyy.travellingassistantagent.service.IntentService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@Slf4j
public class IntentServiceImpl implements IntentService {
    private static final List<String> PLAN_KEYWORDS = List.of("行程", "规划", "安排", "几日游", "日游");
    private final ChatClient chatClient;

    public IntentServiceImpl(@Qualifier("intentChatModel") ChatModel dashScopeModel) {
        chatClient = ChatClientFactory.create(dashScopeModel, Prompt.INTENT_SYSTEM);
    }

    public IntentType getIntent(String question) {
        try {
            String raw = chatClient.prompt()
                    .user(question)
                    .call()
                    .content();
            IntentType parsed = parseIntent(raw);
            if(parsed != null) {
                log.info("intent from model: {}, raw={}, question={}", parsed, raw, question);
                return parsed;
            }
            log.warn("intent parse failed, raw={}, fallback keywords, question={}", raw, question);
        } catch (Exception e) {
            log.warn("intent model failed, fallback keywords, question={}", question, e);
        }

        return fallbackKeywords(question);
    }

    private IntentType parseIntent(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String text = raw.trim().toUpperCase();
        // 先 PLAN 再 CHAT，避免长文本里误优先 CHAT
        if (text.contains("PLAN")) {
            return IntentType.PLAN;
        }
        else if (text.contains("DIALOGUE")) {
            return IntentType.DIALOGUE;
        }
        else return null;
    }

    private IntentType fallbackKeywords(String question) {
        if(question != null && PLAN_KEYWORDS.stream().anyMatch(question::contains)) {
            log.info("intent fallback PLAN by keyword, question={}", question);
            return IntentType.PLAN;
        } else {
            log.info("intent fallback DIALOGUE, question={}", question);
            return IntentType.DIALOGUE;
        }
    }
}
