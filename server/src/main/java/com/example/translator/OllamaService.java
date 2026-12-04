package com.example.translator;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.net.URI;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

public class OllamaService implements LlmService {
    private static final String MODEL =
            System.getenv().getOrDefault("OLLAMA_MODEL", "qwen2.5:3b");
    private final HttpClient http = HttpClient.newHttpClient();
    private final ObjectMapper om = new ObjectMapper();

    @Override
    public String translate(String text) throws Exception {
        ObjectNode root = om.createObjectNode();
        root.put("model", MODEL);
        root.put("stream", false);

        var msgs = root.putArray("messages");
        msgs.addObject().put("role", "system").put("content", PROMPT);
        msgs.addObject().put("role", "user").put("content", text);

        HttpRequest req = HttpRequest.newBuilder(URI.create("http://localhost:11434/api/chat"))
                .timeout(Duration.ofSeconds(120))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(om.writeValueAsString(root), StandardCharsets.UTF_8))
                .build();

        HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        if (res.statusCode() != 200) {
            throw new RuntimeException("Ollama HTTP " + res.statusCode());
        }

        String out = om.readTree(res.body()).at("/message/content").asText("").trim();
        if (out.isEmpty()) {
            throw new RuntimeException("Empty answer from Ollama");
        }
        return out;
    }
}