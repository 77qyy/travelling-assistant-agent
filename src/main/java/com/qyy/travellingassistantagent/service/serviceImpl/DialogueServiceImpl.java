package com.qyy.travellingassistantagent.service.serviceImpl;

import com.qyy.travellingassistantagent.advisor.MemoryAdvisor;
import com.qyy.travellingassistantagent.advisor.RagRetrievalAdvisor;
import com.qyy.travellingassistantagent.constant.Prompt;
import com.qyy.travellingassistantagent.factory.ChatClientFactory;
import com.qyy.travellingassistantagent.service.DialogueService;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.client.advisor.api.Advisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

import static org.springframework.ai.chat.client.advisor.AbstractChatMemoryAdvisor.CHAT_MEMORY_CONVERSATION_ID_KEY;
import static org.springframework.ai.chat.client.advisor.AbstractChatMemoryAdvisor.CHAT_MEMORY_RETRIEVE_SIZE_KEY;

@Service
public class DialogueServiceImpl implements DialogueService {
    private final ChatClient chatClient;
    private final ToolCallback[] toolList;

    public DialogueServiceImpl(ChatModel chatModel,
                               ToolCallback[] toolList,
                               RagRetrievalAdvisor ragRetrievalAdvisor,
                               MemoryAdvisor memoryAdvisor) {

        this.toolList = toolList;
        this.chatClient = ChatClientFactory.create(
                chatModel,
                Prompt.CHAT_SYSTEM,
                memoryAdvisor,
                ragRetrievalAdvisor
        );
    }

    @Override
    public String dialogue(String question, String sessionId) {
        return chatClient.prompt()
                .user(question)
                .advisors(spec -> spec.param(CHAT_MEMORY_CONVERSATION_ID_KEY, sessionId)
                        .param(CHAT_MEMORY_RETRIEVE_SIZE_KEY, 10))
                .tools(toolList)
                .call()
                .content();
    }

    @Override
    public Flux<String> dialogueWithStream(String question, String sessionId) {
        return chatClient.prompt()
                .user(question)
                .advisors(spec -> spec.param(CHAT_MEMORY_CONVERSATION_ID_KEY, sessionId)
                        .param(CHAT_MEMORY_RETRIEVE_SIZE_KEY, 10))
                .tools(toolList)
                .stream()
                .content();
    }
}
