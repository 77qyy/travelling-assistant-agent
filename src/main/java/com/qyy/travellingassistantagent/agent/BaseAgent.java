package com.qyy.travellingassistantagent.agent;

import com.qyy.travellingassistantagent.constant.AgentState;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.MessageType;
import org.springframework.ai.chat.messages.UserMessage;
import reactor.core.publisher.Flux;
import reactor.core.scheduler.Schedulers;

import java.util.ArrayList;
import java.util.List;

/**
 * 抽象基础代理类：状态、消息列表、基于步骤的执行循环。
 * 子类必须实现 step 方法。
 */
@Slf4j
public abstract class BaseAgent {

    protected String name;
    protected String systemPrompt;
    protected String nextStepPrompt;
    protected String userPrompt;

    protected AgentState state;
    protected int currentStep;
    protected int maxStep;
    protected ChatClient chatClient;
    protected List<Message> messagesList;

    protected AgentProgressListener progressListener = msg -> {};

    public BaseAgent(String question, List<Message> history) {
        state = AgentState.IDLE;
        currentStep = 0;
        maxStep = 20;
        userPrompt = question == null ? "" : question;
        messagesList = new ArrayList<>();
        if (history != null && !history.isEmpty()) {
            messagesList.addAll(history);
        }
        messagesList.add(new UserMessage(userPrompt));
    }

    public void setProgressListener(AgentProgressListener listener) {
        this.progressListener = listener != null ? listener : msg -> {};
    }

    protected void emit(String message) {
        if (message != null && !message.isBlank()) {
            progressListener.onProgress(message);
        }
    }

    public String run() {
        if (state != AgentState.IDLE) {
            throw new RuntimeException("Cannot run agent from state: " + this.state);
        }
        if (userPrompt.isBlank()) {
            throw new RuntimeException("Cannot run agent with empty user prompt");
        }

        state = AgentState.RUNNING;
        try {
            while (currentStep < maxStep && state == AgentState.RUNNING) {
                log.info("{} current step: {}", name, currentStep);
                emit("【步骤 " + (currentStep + 1) + "】开始思考…\n");
                step();
                currentStep++;
            }
            if (currentStep >= maxStep && state == AgentState.RUNNING) {
                state = AgentState.FINISHED;
                log.info("{} max step reached", name);
                emit("【提示】已达到最大步数，结束运行。\n");
            }
        } catch (Exception e) {
            state = AgentState.ERROR;
            log.error("Error executing agent {}", name, e);
            messagesList.add(new AssistantMessage("Agent 执行出错: " + e.getMessage()));
            emit("【错误】" + e.getMessage() + "\n");
        } finally {
            cleanup();
        }

        return resolveFinalAnswer();
    }

    /**
     * 流式运行：边跑边推送思考过程，最后推送最终答案。
     */
    public Flux<String> runStream() {
        return Flux.<String>create(sink -> {
            setProgressListener(sink::next);
            try {
                String answer = run();
                String finalAnswer = answer == null ? "" : answer;
                sink.next("\n【最终行程】\n" + finalAnswer);
                sink.complete();
            } catch (Exception e) {
                sink.error(e);
            }
        }).subscribeOn(Schedulers.boundedElastic());
    }

    /**
     * 从后往前找最后一条有文本的助手消息，避免返回 tool 结果。
     */
    protected String resolveFinalAnswer() {
        for (int i = messagesList.size() - 1; i >= 0; i--) {
            Message message = messagesList.get(i);
            if (message.getMessageType() == MessageType.ASSISTANT) {
                String text = message.getText();
                if (text != null && !text.isBlank()) {
                    return text;
                }
            }
        }
        Message last = messagesList.isEmpty() ? null : messagesList.getLast();
        return last == null || last.getText() == null ? "" : last.getText();
    }

    public abstract void step();

    protected void cleanup() {
        // 子类可重写
    }
}
