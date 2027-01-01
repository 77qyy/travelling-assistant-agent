package com.qyy.travellingassistantagent.constant;

import com.qyy.travellingassistantagent.prompt.PromptLoader;

public class Prompt {
    // 默认系统提示
    public static final String CHAT_SYSTEM =
            PromptLoader.load("prompts/chat-system.txt");
    // 意图分类系统提示
    public static final String INTENT_SYSTEM =
            PromptLoader.load("prompts/intent-system.txt");
    // 旅游规划系统提示
    public static final String TRAVEL_AGENT_SYSTEM =
            PromptLoader.load("prompts/travel-agent-system.txt");
    // 旅游规划下一步提示
    public static final String TRAVEL_AGENT_NEXT_STEP =
            PromptLoader.load("prompts/travel-agent-nextStep.txt");
}
