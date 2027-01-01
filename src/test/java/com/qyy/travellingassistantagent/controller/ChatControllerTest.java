package com.qyy.travellingassistantagent.controller;

import jakarta.annotation.Resource;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.UUID;

@SpringBootTest
class ChatControllerTest {
    @Resource
    private ChatController chatController;

    @Test
    void chat() {
       String query = "帮我规划桂林三日游";
       String sessionId = UUID.randomUUID().toString();
       String result = chatController.chatBySync(query, sessionId);
       System.out.println("问题：" + query);
       System.out.println("回答：" + result);
    }
}