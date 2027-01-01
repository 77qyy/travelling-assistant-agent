package com.qyy.travellingassistantagent.constant;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.ai.chat.messages.MessageType;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class MemoryItem {
    private MessageType type;
    private String content;
}
