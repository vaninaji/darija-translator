package com.example.translator;

import com.example.translator.dto.TranslateRequest;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Path("/translate")
public class TranslatorResource {
    private static final LlmService LLM = LlmService.create();
    private static final String PROVIDER =
            System.getenv().getOrDefault("LLM_PROVIDER", "gemini").toLowerCase();
    private static final Map<String, String> CACHE = new ConcurrentHashMap<>();

    @POST
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    public Response translate(TranslateRequest req) {
        if (req == null || req.getText() == null || req.getText().isBlank())
            return error(400, "Field 'text' is required");
        String text = req.getText().trim();
        if (text.length() > 5000) return error(400, "text too long (max 5000 characters)");

        String key = PROVIDER + "|" + text;
        String cached = CACHE.get(key);
        if (cached != null)
            return Response.ok(Map.of("translation", cached, "cached", true)).build();
        try {
            String out = LLM.translate(text);
            if (CACHE.size() > 500) CACHE.clear();
            CACHE.put(key, out);
            return Response.ok(Map.of("translation", out, "cached", false)).build();
        } catch (Exception e) {
            System.err.println("[LLM ERROR] " + e.getMessage());
            return error(502, "LLM call failed: " + e.getMessage());
        }
    }

    private Response error(int status, String msg) {
        return Response.status(status).entity(Map.of("error", msg)).build();
    }
}