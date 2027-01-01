package com.qyy.travellingassistantagent.client;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.Resource;
import jdk.jfr.ContentType;
import lombok.SneakyThrows;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;

import static org.springframework.http.MediaType.APPLICATION_JSON;

@Component
public class BochaClient {
    @Value("${bocha.api.key}")
    private String apiKey;
    @Value("${bocha.api.url}")
    private String baseURL;

    @SneakyThrows
    public String search(String query) {
        String json = RestClient.create(baseURL)
                .post()
                .uri("v1/web-search")
                .header("Authorization", "Bearer " + apiKey)
                .contentType(APPLICATION_JSON)
                .body(Map.of(
                        "query", query,
                        "summary", true,
                        "count", 5
                ))
                .retrieve()
                .body(String.class);

        return pageParse(json, query) + '\n' + imageParse(json, query);

    }

    @SneakyThrows
    public String pageParse(String json, String query) {
        ObjectMapper mapper = new ObjectMapper();
        JsonNode root = mapper.readTree(json);

        JsonNode list = root.path("data").path("webPages").path("value");

        if(!list.isArray() && list.isEmpty()) {
            return "未找到与" + query + "相关的搜索结果。";
        }

        StringBuilder sb = new StringBuilder();
        sb.append("【页面搜索结果】query=").append(query).append("\n");

        int max = Math.min(list.size(), 5);
        for (int i = 0; i < max; i++) {
            JsonNode item = list.get(i);
            // 解析结果，获取所需字段
            String name = item.path("name").asText();
            String url = item.path("url").asText("");
            String summary = item.path("summary").asText();
            if(summary.isBlank()) summary = item.path("snippet").asText();

            // 过滤：没标题 / 没摘要 / 没链接 → 跳过
            if (name.isBlank() || summary.isBlank() || url.isBlank()) continue;

            String host = URI.create(url).getHost();

            // 摘要太长就截断，避免塞爆模型上下文
            if (summary.length() > 180) {
                summary = summary.substring(0, 180) + "...";
            }

            sb.append(i + 1).append(".").append(name).append("\n");
            sb.append("url：").append(url).append("\n");
            sb.append("host：").append(host).append("\n");
            sb.append("  ").append(summary).append("\n");
        }
        return sb.toString();
    }

    @SneakyThrows
    public String imageParse(String json, String query) {
        ObjectMapper mapper = new ObjectMapper();
        JsonNode root = mapper.readTree(json);
        JsonNode list = root.path("data").path("images").path("value");
        if (!list.isArray() || list.isEmpty()) {
            return "【配图】无可用图片";
        }

        int maxTry = Math.min(list.size(), 5); // 最多探活 5 张
        for (int i = 0; i < maxTry; i++) {
            JsonNode item = list.get(i);
            String imageUrl = item.path("contentUrl").asText("");
            if (imageUrl.isBlank()) {
                imageUrl = item.path("thumbnailUrl").asText("");
            }
            if (imageUrl.isBlank()) {
                continue;
            }
            if (isImageReachable(imageUrl)) {
                return """
                    【配图】已选中 1 张可访问图片（可选插入行程，非必须对应某一景点）
                    imageUrl：%s
                    使用方式：在行程中适当位置使用 Markdown：![配图](%s)
                    """.formatted(imageUrl, imageUrl);
            }
        }
        return "【配图】候选图片均无法访问，请勿插入图片链接";
    }

    private boolean isImageReachable(String imageUrl) {
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(3))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();

        if(imageUrl == null || imageUrl.isEmpty()) {
            return false;
        }
        if (!imageUrl.startsWith("http://") && !imageUrl.startsWith("https://")) {
            return false;
        }

        try {
            URI uri = URI.create(imageUrl);
            // 先 HEAD
            HttpRequest head = HttpRequest.newBuilder(uri)
                    .timeout(Duration.ofSeconds(3))
                    .method("HEAD", HttpRequest.BodyPublishers.noBody())
                    .header("User-Agent", "Mozilla/5.0")
                    .build();

            HttpResponse<Void> headResp = httpClient.send(head, HttpResponse.BodyHandlers.discarding());
            int code = headResp.statusCode();
            if (code >= 200 && code < 400) {
                String ct = headResp.headers().firstValue("Content-Type").orElse("");
                if (ct.isBlank() || ct.startsWith("image/")) {
                    return true;
                }
            }

            // HEAD 不支持时再短 GET
            HttpRequest get = HttpRequest.newBuilder(uri)
                    .timeout(Duration.ofSeconds(3))
                    .GET()
                    .header("User-Agent", "Mozilla/5.0")
                    .header("Range", "bytes=0-1023") // 只读一点点
                    .build();
            HttpResponse<byte[]> getResp = httpClient.send(get, HttpResponse.BodyHandlers.ofByteArray());
            int getCode = getResp.statusCode();
            if (getCode >= 200 && getCode < 400) {
                String ct = getResp.headers().firstValue("Content-Type").orElse("");
                return ct.isBlank() || ct.startsWith("image/") || getCode == 206;
            }
            return false;
        } catch (Exception e) {
            return false;
        }
    }
}
