package com.kinnara.kecakplugins.aiagent.helper;

public interface StreamCallback {
    void onChunk(String chunk);
    void onComplete();
}
