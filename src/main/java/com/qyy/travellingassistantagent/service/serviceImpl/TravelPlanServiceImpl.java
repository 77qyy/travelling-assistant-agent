package com.qyy.travellingassistantagent.service.serviceImpl;

import com.qyy.travellingassistantagent.agent.TravelAgent;
import com.qyy.travellingassistantagent.factory.TravelAgentFactory;
import com.qyy.travellingassistantagent.service.TravelPlanService;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

/**
 * 行程规划：组装 Agent、执行、只把用户问 + 最终答写入记忆。
 */
@Service
public class TravelPlanServiceImpl implements TravelPlanService {

    private final TravelAgentFactory travelAgentFactory;
    private final ChatMemory chatMemory;

    public TravelPlanServiceImpl(TravelAgentFactory travelAgentFactory, ChatMemory chatMemory) {
        this.travelAgentFactory = travelAgentFactory;
        this.chatMemory = chatMemory;
    }

    @Override
    public String plan(String question, String sessionId) {
        String answer = travelAgentFactory.create(question, sessionId).run();
        chatMemory.add(sessionId, List.of(
                new UserMessage(question),
                new AssistantMessage(answer == null ? "" : answer)
        ));
        return answer;
    }

    @Override
    public Flux<String> planWithStream(String question, String sessionId) {
        TravelAgent agent = travelAgentFactory.create(question, sessionId);
        AtomicReference<String> finalAnswer = new AtomicReference<>("");
        return agent.runStream()
                .doOnNext(chunk -> {
                    if (chunk != null && chunk.contains("【最终行程】")) {
                        int idx = chunk.indexOf("【最终行程】");
                        finalAnswer.set(chunk.substring(idx + "【最终行程】".length()).trim());
                    }
                })
                .doOnComplete(() -> saveMemory(sessionId, question, finalAnswer.get()));
    }

    private void saveMemory(String sessionId, String question, String answer) {
        chatMemory.add(sessionId, List.of(
                new UserMessage(question),
                new AssistantMessage(answer == null ? "" : answer)
        ));
    }
}
