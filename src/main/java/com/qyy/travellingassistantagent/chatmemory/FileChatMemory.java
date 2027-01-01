package com.qyy.travellingassistantagent.chatmemory;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.qyy.travellingassistantagent.constant.MemoryItem;
import lombok.SneakyThrows;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.messages.*;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class FileChatMemory implements ChatMemory {
    Path dir;
    ObjectMapper mapper = new ObjectMapper();

    public FileChatMemory(String dir) {
        this.dir = Path.of(dir);
    }

    @SneakyThrows
    private List<MemoryItem> readAll(File file) {
        if(!file.exists() || file.length() == 0) {
            return new ArrayList<>();
        }

        return mapper.readValue(file, new TypeReference<>() {});
    }

    @SneakyThrows
    @Override
    public void add(String conversationId, List<Message> messages) {
        Files.createDirectories(dir);
        File file = dir.resolve(conversationId + ".json").toFile();

        List<MemoryItem> list = readAll(file);
        for(Message message : messages) {
            list.add(new MemoryItem(message.getMessageType(), message.getText()));
        }
        mapper.writerWithDefaultPrettyPrinter().writeValue(file, list);
    }

    @SneakyThrows
    @Override
    public List<Message> get(String conversationId, int lastN) {
        Files.createDirectories(dir);
        File file = dir.resolve(conversationId + ".json").toFile();
        List<MemoryItem> list = readAll(file);

        if(lastN > 0 && lastN < list.size()) {
            list = list.subList(list.size() - lastN, list.size());
        }

        return list.stream()
                .map(this::toMessage)
                .toList();
    }

    private Message toMessage(MemoryItem item) {
        MessageType type = item.getType();
        if (type == MessageType.USER) {
            return new UserMessage(item.getContent());
        }
        if (type == MessageType.SYSTEM) {
            return new SystemMessage(item.getContent());
        }
        if (type == MessageType.ASSISTANT) {
            return new AssistantMessage(item.getContent());
        }
        return null;
    }

    @SneakyThrows
    @Override
    public void clear(String conversationId) {
        File file = dir.resolve(conversationId + ".json").toFile();
        if (file.exists()) {
            file.delete();
        }
    }
}
