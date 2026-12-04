package com.example.translator;

import jakarta.annotation.Priority;
import jakarta.ws.rs.Priorities;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.Provider;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;

@Provider
@Priority(Priorities.AUTHENTICATION)
public class AuthFilter implements ContainerRequestFilter {
    private static final byte[] USER = System.getenv()
            .getOrDefault("API_USER", "admin")
            .getBytes(StandardCharsets.UTF_8);
    private static final byte[] PASS = System.getenv()
            .getOrDefault("API_PASS", "secret")
            .getBytes(StandardCharsets.UTF_8);

    @Override
    public void filter(ContainerRequestContext ctx) {
        if ("OPTIONS".equals(ctx.getMethod())) {
            return; // CORS preflight carries no credentials
        }

        String h = ctx.getHeaderString(HttpHeaders.AUTHORIZATION);
        if (h == null || !h.startsWith("Basic ") || !valid(h.substring(6).trim())) {
            ctx.abortWith(Response.status(Response.Status.UNAUTHORIZED)
                    .header(HttpHeaders.WWW_AUTHENTICATE, "Basic realm=translator")
                    .build());
        }
    }

    private boolean valid(String b64) {
        try {
            String d = new String(Base64.getDecoder().decode(b64), StandardCharsets.UTF_8);
            int i = d.indexOf(':');
            if (i < 0) {
                return false;
            }
            boolean u = MessageDigest.isEqual(
                    d.substring(0, i).getBytes(StandardCharsets.UTF_8), USER);
            boolean p = MessageDigest.isEqual(
                    d.substring(i + 1).getBytes(StandardCharsets.UTF_8), PASS);
            return u & p; // non-short-circuit on purpose
        } catch (IllegalArgumentException e) {
            return false; // not valid base64
        }
    }
}