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
    // GEMINI_MODELS="gemini-3.5-flash-lite,gemini-4-hydrogen" (fastest first); falls back to GEMINI_MODEL
    private static final String[] MODELS = System.getenv()
            .getOrDefault("GEMINI_MODELS", System.getenv().getOrDefault("GEMINI_MODEL", "gemini-4-hydrogen"))
            .split("\\s*,\\s*");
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
        String body = om.writeValueAsString(root);

        String lastError = "no model tried";
        for (String model : MODELS) {
            String url = "https://generativelanguage.googleapis.com/v1beta/models/" + model + ":generateContent";
            HttpRequest req = HttpRequest.newBuilder(URI.create(url))
                    .timeout(Duration.ofSeconds(20))
                    .header("Content-Type", "application/json")
                    .header("x-goog-api-key", key)
                    .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8))
                    .build();
            try {
                HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
                int s = res.statusCode();
                if (s == 200) {
                    String out = extract(om.readTree(res.body()));
                    if (!out.isEmpty()) return out;
                    lastError = model + ": empty answer";
                    continue;
                }
                String b = res.body();
                lastError = model + " HTTP " + s + ": " + (b.length() > 200 ? b.substring(0, 200) : b);
                if (s == 503 || s == 429 || s == 404 || s == 500) {
                    System.err.println("[FALLBACK] " + model + " failed with " + s);
                    continue;                      // try the next model
                }
                throw new RuntimeException("Gemini " + lastError);   // 400/403: no point trying others
            } catch (java.net.http.HttpTimeoutException e) {
                lastError = model + ": timeout";
                System.err.println("[FALLBACK] " + model + " timed out");
            }
        }
        throw new RuntimeException("All Gemini models failed. Last: " + lastError);
    }

    private String extract(JsonNode doc) {
        StringBuilder sb = new StringBuilder();
        for (JsonNode p : doc.at("/candidates/0/content/parts"))
            if (!p.path("thought").asBoolean(false)) sb.append(p.path("text").asText(""));
        return sb.toString().trim();
    }
}