package com.kinnara.kecakplugins.aiagent.helper;

public class ThinkingResult {
    private final String thought;
    private final String answer;

    public ThinkingResult(String thought, String answer) {
        this.thought = thought;
        this.answer  = answer;
    }

    public String getThought() { return thought; }
    public String getAnswer()  { return answer; }

    @Override
    public String toString() {
        return "=== THINKING ===\n" + thought + "\n\n=== ANSWER ===\n" + answer;
    }
}
