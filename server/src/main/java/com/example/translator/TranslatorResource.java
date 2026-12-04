package com.example.translator;

import com.example.translator.dto.TranslateRequest; // Import du DTO
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Path("/translate")
public class TranslatorResource {

    private static final Map<String, String> CACHE = new ConcurrentHashMap<>();
    private final LlmService llm = LlmService.create();

    @POST
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    public Response translate(TranslateRequest req) { // Utiliser TranslateRequest ici
        if (req == null || req.getText() == null || req.getText().trim().isEmpty()) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(Map.of("error", "Field 'text' is required"))
                    .build();
        }

        String text = req.getText().trim();

        String cached = CACHE.get(text);
        if (cached != null) {
            System.out.println("[CACHE HIT] Direct result for: " + text);
            return Response.ok(Map.of("translation", cached, "cached", true)).build();
        }

        try {
            System.out.println("[LLM CALL] Fetching translation for: " + text);
            String translation = llm.translate(text);
            CACHE.put(text, translation);
            return Response.ok(Map.of("translation", translation, "cached", false)).build();
        } catch (Exception e) {
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity(Map.of("error", "LLM call failed: " + e.getMessage()))
                    .build();
        }
    }
}