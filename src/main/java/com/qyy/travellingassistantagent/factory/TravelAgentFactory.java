package com.qyy.travellingassistantagent.factory;

import com.qyy.travellingassistantagent.agent.TravelAgent;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.stereotype.Component;

/**
 * 按请求创建有状态的 TravelAgent；工厂本身是单例 Bean。
 */
@Component
public class TravelAgentFactory {

    private final ChatModel chatModel;
    private final ToolCallback[] toolList;
    private final ChatMemory chatMemory;

    public TravelAgentFactory(ChatModel chatModel,
                              ToolCallback[] toolList,
                              ChatMemory chatMemory) {
        this.chatModel = chatModel;
        this.toolList = toolList;
        this.chatMemory = chatMemory;
    }

    public TravelAgent create(String question, String sessionId) {
        return new TravelAgent(
                question,
                toolList,
                chatMemory.get(sessionId, 10),
                chatModel
        );
    }
}
