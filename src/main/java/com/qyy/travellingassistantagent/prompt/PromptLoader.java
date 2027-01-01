package com.qyy.travellingassistantagent.prompt;

import org.springframework.core.io.ClassPathResource;
import org.springframework.util.StreamUtils;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;

public class PromptLoader {

    public static String load(String path) {

        ClassPathResource resource = new ClassPathResource(path);
        try(InputStream in = resource.getInputStream()) {
            return StreamUtils.copyToString(in, StandardCharsets.UTF_8).trim();
        } catch (Exception e) {
            throw new IllegalStateException("加载提示词失败: " + path, e);
        }
    }
}
