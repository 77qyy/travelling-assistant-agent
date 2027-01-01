package com.qyy.travellingassistantagent.toolCall;

import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class TerminateTool {
    @Tool(name = "terminateTool", description = "当完整行程已经生成完毕，需要结束规划流程时调用。不要在尚未给出行程时调用。")
    public String terminate(@ToolParam(description = "结束原因，例如：行程已生成完毕") String reason) {
        log.info("terminateTool 被调用, reason={}", reason);
        return "任务已结束：" + reason;
    }
}
