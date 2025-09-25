package se.lexicon.flightbooking_api.service;

import se.lexicon.flightbooking_api.dto.ChatRequest;
import se.lexicon.flightbooking_api.dto.ChatResponse;

public interface AiAssistantService {
    ChatResponse chat(ChatRequest request);
}
