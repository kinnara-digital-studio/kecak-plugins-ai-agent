package com.kinnara.kecakplugins.aiagent;

import com.google.genai.types.Content;
import com.kinnara.kecakplugins.aiagent.helper.StreamCallback;
import com.kinnara.kecakplugins.aiagent.helper.ThinkingResult;
import com.kinnara.kecakplugins.aiagent.model.Gemini;

import java.util.List;

public interface GenAI {
    String generate(String userPrompt);
    String generate(List<Content> contents);
    void generateStream(String userPrompt, StreamCallback callback);
    ThinkingResult generateWithThinking(String userPrompt);

    static Builder builder() {
        return new Builder();
    }

    class Builder {
        private String apiKey;
        private String model;
        private String systemPrompt    = null;
        private double temperature     = 0.7;
        private int    maxOutputTokens = 1024;
        private String thinkingMode    = "false";
        private int    thinkingBudget  = 0;

        public Builder apiKey(String apiKey) {
            this.apiKey = apiKey;
            return this;
        }

        public Builder model(String model) {
            this.model = model;
            return this;
        }

        public Builder systemPrompt(String systemPrompt) {
            this.systemPrompt = systemPrompt;
            return this;
        }

        public Builder temperature(double temperature) {
            this.temperature = temperature;
            return this;
        }

        public Builder maxOutputTokens(int maxOutputTokens) {
            this.maxOutputTokens = maxOutputTokens;
            return this;
        }

        public Builder thinkingMode(String thinkingMode) {
            this.thinkingMode = thinkingMode;
            return this;
        }

        public Builder thinkingBudget(int budget) {
            this.thinkingBudget = budget;
            return this;
        }

        // build() — satu-satunya tempat yang tahu soal Gemini, Claude, dll
        public GenAI build() {
            if (apiKey == null || apiKey.isBlank()) {
                throw new IllegalStateException("API key wajib diisi");
            }
            if (model == null || model.isBlank()) {
                throw new IllegalStateException("Model wajib diisi");
            }

            if (model.startsWith("gemini")) {
                return new Gemini(this);
            } else if (model.startsWith("claude")) {
                //return new Claude(this);
            }

            throw new IllegalArgumentException("Model tidak dikenali: " + model);
        }

        public String getApiKey()         { return apiKey; }
        public String getModel()          { return model; }
        public String getSystemPrompt()   { return systemPrompt; }
        public double getTemperature()    { return temperature; }
        public int    getMaxOutputTokens(){ return maxOutputTokens; }
        public String getThinkingMode()   { return thinkingMode; }
        public int    getThinkingBudget() { return thinkingBudget; }
    }
}
