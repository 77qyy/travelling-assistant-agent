package com.qyy.travellingassistantagent.toolCall;

import com.qyy.travellingassistantagent.client.BochaClient;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class SearchTool {
    @Resource
    BochaClient bochaClient;

    @Tool(name = "searchTool", description = "根据关键词或者问题搜索相关信息")
    public String search(@ToolParam(description = "搜索问题，例如：成都在哪里、今天是") String query) {
       return bochaClient.search(query);
    }

}
