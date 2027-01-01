package com.qyy.travellingassistantagent.agent;

import com.qyy.travellingassistantagent.constant.AgentState;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.messages.Message;

import java.util.List;

@Slf4j
public abstract class ReactAgent extends BaseAgent {

    public ReactAgent(String question, List<Message> history) {
        super(question, history);
    }

    @Override
    public void step() {
        try {
            if (think()) {
                act();
            }
        } catch (Exception e) {
            state = AgentState.ERROR;
            log.error("{} step failed", name, e);
            throw e;
        }
    }

    /**
     * @return true 需要执行 act；false 本步结束（最终回答或出错）
     */
    public abstract boolean think();

    public abstract void act();
}
