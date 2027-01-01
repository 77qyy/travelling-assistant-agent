package com.qyy.travellingassistantagent.chatmemory;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.qyy.travellingassistantagent.constant.MemoryItem;
import lombok.SneakyThrows;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.MessageType;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class RedisChatMemory implements ChatMemory{
    private static final String KEY_PREFIX = "chat:memory:";
    private static final TypeReference<List<MemoryItem>> LIST_TYPE = new TypeReference<>() {};
    private final StringRedisTemplate redis;
    private final ObjectMapper mapper = new ObjectMapper();

    public RedisChatMemory(StringRedisTemplate redis) {
        this.redis = redis;
    }

    private String key(String conversationId) {
        return KEY_PREFIX + conversationId;
    }

    @SneakyThrows
    private List<MemoryItem> readList(String conversationId) {
        String json = redis.opsForValue().get(key(conversationId));
        if(json == null || json.isEmpty()) {
            return new ArrayList<>();
        }

        return mapper.readValue(json, LIST_TYPE);
    }

    @SneakyThrows
    private void writeList(String conversationId, List<MemoryItem> list) {
        String key = key(conversationId);
        redis.opsForValue().set(key, mapper.writeValueAsString(list));
        // 可选：会话 7 天后过期，避免 Redis 一直涨
        redis.expire(key, Duration.ofDays(7));
    }

    @SneakyThrows
    @Override
    public void add(String conversationId, List<Message> messages) {
        List<MemoryItem> list = readList(conversationId);
        for(Message message : messages) {
            list.add(new MemoryItem(message.getMessageType(), message.getText()));
        }
        writeList(conversationId, list);
    }

    @SneakyThrows
    @Override
    public List<Message> get(String conversationId, int lastN) {
        List<MemoryItem> list = readList(conversationId);
        if(lastN < 1 || list.isEmpty()) {
            return List.of();
        }
        int start = Math.max(0, list.size() - lastN), end = list.size();
        return list.subList(start, end).stream()
                .map(this::toMessage)
                .filter(Objects::nonNull)
                .toList();
    }

    private Message toMessage(MemoryItem item) {
        MessageType type = item.getType();
        if (type == MessageType.USER) {
            return new UserMessage(item.getContent());
        }
        if (type == MessageType.SYSTEM) {
            return new SystemMessage(item.getContent());
        }
        return new AssistantMessage(item.getContent());
    }

    @Override
    public void clear(String conversationId) {
        redis.delete(key(conversationId));
    }
}
