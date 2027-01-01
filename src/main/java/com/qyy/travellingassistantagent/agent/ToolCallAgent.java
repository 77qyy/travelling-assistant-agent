package com.qyy.travellingassistantagent.agent;

import com.alibaba.cloud.ai.dashscope.chat.DashScopeChatOptions;
import com.qyy.travellingassistantagent.constant.AgentState;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.model.tool.ToolCallingManager;
import org.springframework.ai.model.tool.ToolExecutionResult;
import org.springframework.ai.tool.ToolCallback;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
public class ToolCallAgent extends ReactAgent {

    protected ToolCallback[] availableTools;
    protected ChatOptions chatOptions;
    protected ChatResponse chatResponse;
    protected ToolCallingManager toolCallingManager;

    public ToolCallAgent(String question,
                         List<Message> history,
                         ToolCallback[] availableTools) {
        super(question, history);
        this.availableTools = availableTools;
        // 关闭框架内置自动执行，由本类手动维护上下文
        this.chatOptions = DashScopeChatOptions.builder()
                .withProxyToolCalls(true)
                .build();
        this.toolCallingManager = ToolCallingManager.builder().build();
    }

    @Override
    public boolean think() {
        try {
            // nextStepPrompt 只加入本轮临时 prompt，不永久堆进 messagesList
            List<Message> promptMessages = new ArrayList<>(messagesList);
            if (nextStepPrompt != null && !nextStepPrompt.isBlank()) {
                promptMessages.add(new UserMessage(nextStepPrompt));
            }

            chatResponse = chatClient.prompt(new Prompt(promptMessages, chatOptions))
                    .tools(availableTools)
                    .call()
                    .chatResponse();

            AssistantMessage assistantMessage = chatResponse.getResult().getOutput();
            log.info("{} toolCalls={}", name, assistantMessage.getToolCalls());
            log.info("{} assistantText={}", name, assistantMessage.getText());

            List<?> toolCalls = assistantMessage.getToolCalls();
            String assistantText = assistantMessage.getText();
            boolean hasToolCalls = toolCalls != null && !toolCalls.isEmpty();
            // 最终行程只在【最终行程】里输出一次，避免思考过程和正文各渲染一遍配图
            if (hasToolCalls && assistantText != null && !assistantText.isBlank()) {
                emit("【思考】" + assistantText + "\n");
            }

            // 无工具调用 = 最终回答，结束
            if (!hasToolCalls) {
                state = AgentState.FINISHED;
                messagesList.add(assistantMessage);
                emit("【状态】无工具调用，准备输出最终行程。\n");
                return false;
            }

            String toolNames = assistantMessage.getToolCalls().stream()
                    .map(AssistantMessage.ToolCall::name)
                    .collect(Collectors.joining(", "));
            emit("【行动】准备调用工具：" + toolNames + "\n");

            // 有工具调用 = 交给 act 执行（executeToolCalls 会把 assistant + tool 结果写入历史）
            return true;
        } catch (Exception e) {
            log.error("{} 思考过程出错: {}", name, e.getMessage(), e);
            state = AgentState.ERROR;
            messagesList.add(new AssistantMessage("处理时遇到错误: " + e.getMessage()));
            emit("【错误】思考失败：" + e.getMessage() + "\n");
            return false;
        }
    }

    @Override
    public void act() {
        if (chatResponse == null || !chatResponse.hasToolCalls()) {
            return;
        }

        // 先执行本轮全部工具（含与 terminate 混在一起的业务工具）
        ToolExecutionResult toolExecutionResult = toolCallingManager.executeToolCalls(
                new Prompt(messagesList, chatOptions),
                chatResponse
        );
        messagesList = new ArrayList<>(toolExecutionResult.conversationHistory());

        emit("【观察】工具执行完成。\n");

        // 执行完后再看是否要结束
        boolean terminateToolCalled = chatResponse.getResult().getOutput().getToolCalls().stream()
                .anyMatch(toolCall -> "terminateTool".equals(toolCall.name()));
        if (terminateToolCalled) {
            state = AgentState.FINISHED;
            log.info("{} terminateTool called, finish", name);
            emit("【状态】terminateTool 已调用，结束 Agent。\n");
        }
    }
}
