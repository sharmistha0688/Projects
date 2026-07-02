package com.mediassist.mcpserver.config;

import com.mediassist.mcpserver.controller.DoctorMcpController;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.tool.method.MethodToolCallbackProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class McpConfig {

    @Bean
    public ToolCallbackProvider doctorMcpTools(DoctorMcpController doctorMcpController) {
        return MethodToolCallbackProvider.builder()
                .toolObjects(doctorMcpController)
                .build();
    }
}
