package com.qyy.travellingassistantagent.agent;

import com.qyy.travellingassistantagent.constant.Prompt;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.tool.ToolCallback;

import java.util.List;

public class TravelAgent extends ToolCallAgent {

    public TravelAgent(String question,
                       ToolCallback[] availableTools,
                       List<Message> history,
                       ChatModel dashScopeChatModel) {
        super(question, history, availableTools);
        this.name = "TravelAgent";
        this.systemPrompt = Prompt.TRAVEL_AGENT_SYSTEM;
        this.nextStepPrompt = Prompt.TRAVEL_AGENT_NEXT_STEP;
        this.chatClient = ChatClient.builder(dashScopeChatModel)
                .defaultSystem(systemPrompt)
                .build();
    }
}
