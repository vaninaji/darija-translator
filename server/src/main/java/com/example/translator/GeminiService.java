package com.example.translator;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

public class GeminiService implements LlmService {
    private static final String MODEL =
            System.getenv().getOrDefault("GEMINI_MODEL", "gemini-4-hydrogen");
    private static final String URL =
            "https://generativelanguage.googleapis.com/v1beta/models/" + MODEL + ":generateContent";
    private final HttpClient http = HttpClient.newHttpClient();
    private final ObjectMapper om = new ObjectMapper();

    @Override
    public String translate(String text) throws Exception {
        String key = System.getenv("GEMINI_API_KEY");
        if (key == null || key.isBlank()) throw new IllegalStateException("GEMINI_API_KEY is not set");

        ObjectNode root = om.createObjectNode();
        root.putObject("systemInstruction").putArray("parts").addObject().put("text", PROMPT);
        root.putArray("contents").addObject().put("role", "user")
                .putArray("parts").addObject().put("text", text);
        String level = System.getenv("GEMINI_THINKING_LEVEL");
        if (level != null && !level.isBlank())
            root.putObject("generationConfig").putObject("thinkingConfig").put("thinkingLevel", level.trim());

        HttpRequest req = HttpRequest.newBuilder(URI.create(URL))
                .timeout(Duration.ofSeconds(60))
                .header("Content-Type", "application/json")
                .header("x-goog-api-key", key)
                .POST(HttpRequest.BodyPublishers.ofString(om.writeValueAsString(root), StandardCharsets.UTF_8))
                .build();
        HttpResponse<String> res = null;
        for (int attempt = 1; attempt <= 3; attempt++) {
            res = http.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            int s = res.statusCode();
            if (s != 503 && s != 429) break;
            if (attempt < 3) Thread.sleep(2000L * attempt);
        }
        if (res.statusCode() != 200) {
            String b = res.body();
            throw new RuntimeException("Gemini HTTP " + res.statusCode() + ": "
                    + (b.length() > 300 ? b.substring(0, 300) : b));
        }

        JsonNode doc = om.readTree(res.body());
        StringBuilder sb = new StringBuilder();
        for (JsonNode p : doc.at("/candidates/0/content/parts"))
            if (!p.path("thought").asBoolean(false))
                sb.append(p.path("text").asText(""));
        String out = sb.toString().trim();
        if (out.isEmpty()) {
            String why = doc.at("/promptFeedback/blockReason")
                    .asText(doc.at("/candidates/0/finishReason").asText("unknown"));
            throw new RuntimeException("Empty answer from Gemini (" + why + ")");
        }
        return out;
    }
}