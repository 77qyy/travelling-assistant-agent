package com.qyy.travellingassistantagent.config;

import com.qyy.travellingassistantagent.advisor.MemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AdvisorConfig {

    @Bean
    public MemoryAdvisor travelMessageMemoryAdvisor(ChatMemory chatMemory) {
        return new MemoryAdvisor(chatMemory);
    }
}