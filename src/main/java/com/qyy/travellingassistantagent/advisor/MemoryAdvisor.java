package com.qyy.travellingassistantagent.advisor;

import lombok.extern.slf4j.Slf4j;
import org.jetbrains.annotations.NotNull;
import org.springframework.ai.chat.client.advisor.AbstractChatMemoryAdvisor;
import org.springframework.ai.chat.client.advisor.api.AdvisedRequest;
import org.springframework.ai.chat.client.advisor.api.AdvisedResponse;
import org.springframework.ai.chat.client.advisor.api.CallAroundAdvisorChain;
import org.springframework.ai.chat.client.advisor.api.StreamAroundAdvisorChain;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.MessageAggregator;
import org.springframework.util.StringUtils;
import reactor.core.publisher.Flux;

import java.util.ArrayList;
import java.util.List;

/**
 * 自定义会话记忆 Advisor：
 * 1. 从 Redis 取历史 → 拼到 prompt 前面
 * 2. 只把「用户原话」写入记忆，不把 RAG 参考资料写进去
 * 3. 模型回复后写入 assistant 消息
 */
@Slf4j
public class MemoryAdvisor extends AbstractChatMemoryAdvisor<ChatMemory> {
    public MemoryAdvisor(ChatMemory chatMemory) {
        super(chatMemory);
    }

    public MemoryAdvisor(ChatMemory chatMemory, String defaultConversationId, int chatHistoryWindowSize) {
        this(chatMemory, defaultConversationId, chatHistoryWindowSize, -2147482648);
    }

    public MemoryAdvisor(ChatMemory chatMemory, String defaultConversationId, int chatHistoryWindowSize, int order) {
        super(chatMemory, defaultConversationId, chatHistoryWindowSize, true, order);
    }

    public static Builder builder(ChatMemory chatMemory) {
        return new Builder(chatMemory);
    }

    @NotNull
    @Override
    public AdvisedResponse aroundCall(AdvisedRequest advisedRequest, CallAroundAdvisorChain chain) {
        AdvisedRequest processed = before(advisedRequest);
        AdvisedResponse response = chain.nextAroundCall(processed);
        observeAfter(response);
        return response;
    }

    @NotNull
    @Override
    public Flux<AdvisedResponse> aroundStream(AdvisedRequest advisedRequest, StreamAroundAdvisorChain chain) {
        Flux<AdvisedResponse> responses = doNextWithProtectFromBlockingBefore(
                advisedRequest, chain, this::before);
        return new MessageAggregator().aggregateAdvisedResponse(responses, this::observeAfter);
    }

    private AdvisedRequest before(AdvisedRequest request) {
        String conversationId = this.doGetConversationId(request.adviseContext());
        int retrieveSize = this.doGetChatMemoryRetrieveSize(request.adviseContext());

        // 1. 取历史
        List<Message> memoryMessages = this.getChatMemoryStore().get(conversationId, retrieveSize);
        log.debug("memory load, conversationId={}, size={}", conversationId, memoryMessages.size());

        // 2. 拼消息：历史在前，当前请求在后（比官方更直观）
        List<Message> advisedMessages = new ArrayList<>(memoryMessages);
        advisedMessages.addAll(request.messages());

        AdvisedRequest processed = AdvisedRequest.from(request)
                .messages(advisedMessages)
                .build();

        // 3. 只保存用户原话（避免 RAG 增强后的长文本进 Redis）
        if (StringUtils.hasText(request.userText())) {
            UserMessage userMessage = new UserMessage(request.userText(), request.media());
            getChatMemoryStore().add(conversationId, userMessage);
        }

        return processed;
    }

    private void observeAfter(AdvisedResponse advisedResponse) {
        if (advisedResponse.response() == null) {
            return;
        }

        String conversationId = this.doGetConversationId(advisedResponse.adviseContext());

        List<Message> assistantMessages = advisedResponse.response()
                .getResults()
                .stream()
                .map(g -> (Message) g.getOutput())
                .toList();

        if (!assistantMessages.isEmpty()) {
            getChatMemoryStore().add(conversationId, assistantMessages);
            log.debug("memory save assistant, conversationId={}, count={}",
                    conversationId, assistantMessages.size());
        }
    }

    public static class Builder extends AbstractChatMemoryAdvisor.AbstractBuilder<ChatMemory> {

        protected Builder(ChatMemory chatMemory) {
            super(chatMemory);
        }

        @Override
        public MemoryAdvisor build() {
            return new MemoryAdvisor(
                    this.chatMemory,
                    this.conversationId,
                    this.chatMemoryRetrieveSize,
                    this.order
            );
        }
    }
}