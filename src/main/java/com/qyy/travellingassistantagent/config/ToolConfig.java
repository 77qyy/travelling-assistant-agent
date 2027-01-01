package com.qyy.travellingassistantagent.config;

import com.qyy.travellingassistantagent.toolCall.SearchTool;
import com.qyy.travellingassistantagent.toolCall.TerminateTool;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.ToolCallbacks;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ToolConfig {
    private final SearchTool searchTool;
    private final TerminateTool terminateTool;
    
    public ToolConfig(SearchTool searchTool, TerminateTool terminateTool) {
        this.searchTool = searchTool;
        this.terminateTool = terminateTool;
    }
    
    @Bean
    public ToolCallback[] toolList() {
        return ToolCallbacks.from(searchTool, terminateTool);
    }
}
