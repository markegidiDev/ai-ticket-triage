package com.aitickettriage.application;

public interface LlmClient {

    TriageSuggestion triageTicket(TriagePrompt prompt);
}
