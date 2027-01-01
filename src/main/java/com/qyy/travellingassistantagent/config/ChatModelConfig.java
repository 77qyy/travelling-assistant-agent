package com.qyy.travellingassistantagent.config;

import com.alibaba.cloud.ai.dashscope.api.DashScopeApi;
import com.alibaba.cloud.ai.dashscope.chat.DashScopeChatModel;
import com.alibaba.cloud.ai.dashscope.chat.DashScopeChatOptions;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.DefaultResponseErrorHandler;
import org.springframework.web.client.RestClient;
import org.springframework.web.reactive.function.client.WebClient;

import java.time.Duration;

@Configuration
public class ChatModelConfig {
    private final DashScopeApi dashScopeApi;
    private final String intentModelName;
    private final String dialogueModelName;

    public ChatModelConfig(@Value("${spring.ai.dashscope.api-key}") String apiKey,
                           @Value("${spring.ai.dashscope.base-url:https://dashscope.aliyuncs.com}") String baseUrl,
                           @Value("${chat.model.intent}") String intentModelName,
                           @Value("${chat.model.dialogue}") String dialogueModelName) {
        this.dashScopeApi = new DashScopeApi(
                baseUrl,
                apiKey,
                createRestClientBuilder(),
                WebClient.builder(),
                new DefaultResponseErrorHandler());
        this.intentModelName = intentModelName;
        this.dialogueModelName = dialogueModelName;
    }

    private static RestClient.Builder createRestClientBuilder() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(30));
        factory.setReadTimeout(Duration.ofMinutes(5));
        return RestClient.builder().requestFactory(factory);
    }

    @Bean("dialogueChatModel")
    @Primary
    public ChatModel dialogueChatModel() {
        return new DashScopeChatModel(
                dashScopeApi,
                DashScopeChatOptions.builder()
                        .withModel(dialogueModelName)
                        .build()
                );
    }

    @Bean("intentChatModel")
    public ChatModel intentChatModel() {
        return new DashScopeChatModel(
                dashScopeApi,
                DashScopeChatOptions.builder()
                        .withModel(intentModelName)
                        .build()
        );
    }
}
