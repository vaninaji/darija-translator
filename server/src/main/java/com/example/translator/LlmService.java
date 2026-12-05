package com.example.translator;

public interface LlmService {
    String PROMPT = "You are a professional translator. Translate the user's text into Moroccan Arabic "
            + "(Darija), written in Arabic script. Use natural everyday Moroccan expressions, not Modern "
            + "Standard Arabic. Keep names, numbers and URLs unchanged. "
            + "Examples: 'Where is the station?' -> فين كاينة المحطة؟ ; 'How much is this?' -> بشحال هادي؟ ; "
            + "'I do not understand' -> ما فهمتش. "
            + "Output ONLY the translation: no explanations, no quotation marks, no notes.";

    String translate(String text) throws Exception;

    static LlmService create() {
        return "ollama".equalsIgnoreCase(System.getenv("LLM_PROVIDER"))
                ? new OllamaService()
                : new GeminiService();
    }
}