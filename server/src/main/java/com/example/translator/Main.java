package com.example.translator;

import java.net.URI;
import org.glassfish.grizzly.http.server.HttpServer;
import org.glassfish.jersey.grizzly2.httpserver.GrizzlyHttpServerFactory;
import org.glassfish.jersey.jackson.JacksonFeature;
import org.glassfish.jersey.server.ResourceConfig;

public class Main {
    public static void main(String[] args) throws Exception {
        int port = Integer.parseInt(System.getenv().getOrDefault("PORT", "8080"));
        ResourceConfig rc = new ResourceConfig()
                .register(TranslatorResource.class)
                .register(JacksonFeature.class);
        // step 6 adds .register(AuthFilter.class), step 7 adds .register(CorsFilter.class)

        HttpServer server = GrizzlyHttpServerFactory.createHttpServer(
                URI.create("http://0.0.0.0:" + port + "/api/"), rc);
        System.out.println("Translator API on http://localhost:" + port + "/api/translate");

        Runtime.getRuntime().addShutdownHook(new Thread(server::shutdownNow));
        Thread.currentThread().join();
    }
}