package com.qyy.travellingassistantagent.service.serviceImpl;

import com.qyy.travellingassistantagent.constant.IntentType;
import com.qyy.travellingassistantagent.service.ChatService;
import com.qyy.travellingassistantagent.service.DialogueService;
import com.qyy.travellingassistantagent.service.IntentService;
import com.qyy.travellingassistantagent.service.TravelPlanService;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

/**
 * 入口编排：意图分流 → CHAT / PLAN。
 */
@Service
public class ChatServiceImpl implements ChatService {

    private final IntentService intentService;
    private final DialogueService dialogueService;
    private final TravelPlanService travelPlanService;

    public ChatServiceImpl(IntentService intentService,
                           DialogueService dialogueService,
                           TravelPlanService travelPlanService) {
        this.intentService = intentService;
        this.dialogueService = dialogueService;
        this.travelPlanService = travelPlanService;
    }

    @Override
    public String chat(String question, String sessionId) {
        if (intentService.getIntent(question) == IntentType.PLAN) {
            return travelPlanService.plan(question, sessionId);
        }
        return dialogueService.dialogue(question, sessionId);
    }

    @Override
    public Flux<String> chatWithStream(String question, String sessionId) {
        if (intentService.getIntent(question) == IntentType.PLAN) {
            return travelPlanService.planWithStream(question, sessionId);
        }
        return dialogueService.dialogueWithStream(question, sessionId);
    }
}
