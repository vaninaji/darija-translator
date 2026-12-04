package com.example.translator.dto;
public class TranslateRequest {
    private String text;
    public TranslateRequest() {}
    public String getText() { return text; }
    public void setText(String text) { this.text = text; }
}