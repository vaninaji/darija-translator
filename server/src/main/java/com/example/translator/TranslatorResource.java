package com.example.translator;

import com.example.translator.dto.TranslateRequest;
import com.example.translator.dto.TranslateResponse;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Path("translate")
public class TranslatorResource {
    private static final LlmService LLM = LlmService.create();
    private static final Map<String, String> CACHE = new ConcurrentHashMap<>();

    @GET
    @Produces(MediaType.APPLICATION_JSON)
    public Response health() {
        return Response.ok(Map.of("status", "ok")).build();
    }

    @POST
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    public Response translate(TranslateRequest req) {
        if (req == null || req.getText() == null || req.getText().isBlank()) {
            return error(400, "text is required");
        }
        String text = req.getText().trim();
        if (text.length() > 5000) {
            return error(400, "text too long (max 5000 characters)");
        }

        String hit = CACHE.get(text);
        if (hit != null) {
            return Response.ok(new TranslateResponse(hit)).build();
        }

        try {
            String out = LLM.translate(text);
            if (CACHE.size() > 500) {
                CACHE.clear();
            }
            CACHE.put(text, out);
            return Response.ok(new TranslateResponse(out)).build();
        } catch (Exception e) {
            e.printStackTrace();
            return error(502, "LLM call failed: " + e.getMessage());
        }
    }

    private Response error(int status, String msg) {
        return Response.status(status).entity(Map.of("error", msg)).build();
    }
}