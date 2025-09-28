// src/main/java/se/lexicon/flightbooking_api/controller/AiAssistantController.java
package se.lexicon.flightbooking_api.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import se.lexicon.flightbooking_api.dto.ChatRequest;
import se.lexicon.flightbooking_api.dto.ChatResponse;
import se.lexicon.flightbooking_api.service.AiAssistantService;

@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
public class AiAssistantController {

    private final AiAssistantService aiAssistantService;

    // Frontend ska helst använda denna: POST /api/ai/chat med JSON { "message": "..." }
    @PostMapping("/chat")
    public ResponseEntity<ChatResponse> chatPost(@RequestBody ChatRequest request) {
        ChatResponse response = aiAssistantService.chat(request);
        return ResponseEntity.ok(response);
    }

    // Praktiskt för snabbtest i browsern: GET /api/ai/chat?q=...
    @GetMapping("/chat")
    public ResponseEntity<ChatResponse> chatGet(@RequestParam("q") String q) {
        ChatRequest request = new ChatRequest(q);
        ChatResponse response = aiAssistantService.chat(request);
        return ResponseEntity.ok(response);
    }
}
