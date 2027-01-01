package com.qyy.travellingassistantagent.config;

import com.qyy.travellingassistantagent.chatmemory.RedisChatMemory;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.core.StringRedisTemplate;

@Configuration
public class ChatMemoryConfig {
    private final StringRedisTemplate stringRedisTemplate;

    public ChatMemoryConfig(StringRedisTemplate stringRedisTemplate) {
        this.stringRedisTemplate = stringRedisTemplate;
    }

    @Bean
    public ChatMemory chatMemory() {
        return new RedisChatMemory(stringRedisTemplate);
    }
}
