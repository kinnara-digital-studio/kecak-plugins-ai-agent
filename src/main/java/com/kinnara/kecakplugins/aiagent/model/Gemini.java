package com.kinnara.kecakplugins.aiagent.model;

import com.google.genai.Client;
import com.google.genai.ResponseStream;
import com.google.genai.types.*;
import com.kinnara.kecakplugins.aiagent.GenAI;
import com.kinnara.kecakplugins.aiagent.helper.StreamCallback;
import com.kinnara.kecakplugins.aiagent.helper.ThinkingResult;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class Gemini implements GenAI {

    public static final String MODEL_GEMINI_2_5_FLASH      = "gemini-2.5-flash";
    public static final String MODEL_GEMINI_3_5_FLASH      = "gemini-3.5-flash";

    private final Client client;
    private final String model;
    private final String systemPrompt;
    private final double temperature;
    private final int maxOutputTokens;
    private final ThinkingMode thinkingMode;
    private final int thinkingBudget;

    public enum ThinkingMode {
        OFF,
        AUTO,
        CUSTOM
    }

    public Gemini(GenAI.Builder builder) {
        this.client          = Client.builder().apiKey(builder.getApiKey()).build();
        this.model           = builder.getModel();
        this.systemPrompt    = builder.getSystemPrompt();
        this.temperature     = builder.getTemperature();
        this.maxOutputTokens = builder.getMaxOutputTokens();

        switch (builder.getThinkingMode()) {
            case "true"  : this.thinkingMode = ThinkingMode.AUTO;   break;
            case "custom": this.thinkingMode = ThinkingMode.CUSTOM; break;
            default      : this.thinkingMode = ThinkingMode.OFF;    break;
        }
        this.thinkingBudget = builder.getThinkingBudget();
    }

    /**
     * Generate response from single prompt (stateless)
     * @param userPrompt prompt user
     * @return text response from Gemini
     */
    @Override
    public String generate(String userPrompt) {
        GenerateContentConfig config = buildConfig();

        GenerateContentResponse response = client.models.generateContent(
                model,
                userPrompt,
                config
        );

        return response.text();
    }

    @Override
    public String generate(List<Content> contents) {
        GenerateContentConfig config = buildConfig();

        GenerateContentResponse response = client.models.generateContent(
                model,
                contents,
                config
        );

        return response.text();
    }


    @Override
    public void generateStream(String userPrompt, StreamCallback streamCallback) {
        GenerateContentConfig config = buildConfig();

        try (ResponseStream<GenerateContentResponse> stream = client.models.generateContentStream(model, userPrompt, config)) {

            stream.forEach(chunk -> {
                String chunkText = chunk.text();
                if (chunkText != null && !chunkText.isEmpty()) {
                    streamCallback.onChunk(chunkText);
                }
            });
        }

        streamCallback.onComplete();;
    }

    @Override
    public ThinkingResult generateWithThinking(String userPrompt) {
        GenerateContentConfig config = buildConfig();

        GenerateContentResponse response = client.models.generateContent(
                model,
                userPrompt,
                config
        );

        StringBuilder thought = new StringBuilder();
        StringBuilder answer = new StringBuilder();
        List<Part> parts = response.candidates()
                .flatMap(list -> list.stream().findFirst())  // Optional<List<Candidate>> -> Optional<Candidate>
                .flatMap(Candidate::content)                 // Optional<Candidate>       -> Optional<Content>
                .flatMap(Content::parts)                     // FIXED: flatMap flattens Optional<List<Part>> -> Optional<List<Part>>
                .orElse(new ArrayList<>());                  // Now correctly unwraps to List<Part>// Fallback to empty list if anything was missing      // Fallback to empty list if anything was missing

        for (Part part : parts) {
            Optional<String> textOpt = part.text();
            if (textOpt.isEmpty() || textOpt.get().isEmpty()) {
                continue;
            }
            String text = textOpt.get();

            if (part.thought().orElse(false)) {
                thought.append(text);
            } else {
                answer.append(text);
            }
        }

        return new ThinkingResult(thought.toString(), answer.toString());
    }

    private GenerateContentConfig buildConfig() {
        GenerateContentConfig.Builder configBuilder = GenerateContentConfig.builder()
                .maxOutputTokens(maxOutputTokens)
                .temperature((float) temperature);

        if (systemPrompt != null && !systemPrompt.isBlank()) {
            configBuilder.systemInstruction(
                    Content.fromParts(Part.fromText(systemPrompt))
            );
        }

        ThinkingConfig.Builder thinkingBuilder = ThinkingConfig.builder();
        switch (thinkingMode) {
            case OFF:
                thinkingBuilder.thinkingBudget(0);
                break;
            case AUTO:
                thinkingBuilder.thinkingBudget(2048)
                        .includeThoughts(true);
                break;
            case CUSTOM:
                thinkingBuilder.thinkingBudget(thinkingBudget)
                        .includeThoughts(true);
                break;
        }

        configBuilder.thinkingConfig(thinkingBuilder.build());

        return configBuilder.build();
    }


}
