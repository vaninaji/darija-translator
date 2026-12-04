package com.example.translator.dto;
public class TranslateResponse {
    private String translation;
    public TranslateResponse() {}
    public TranslateResponse(String translation) { this.translation =
            translation; }
    public String getTranslation() { return translation; }
    public void setTranslation(String translation) { this.translation =
            translation; }
}
