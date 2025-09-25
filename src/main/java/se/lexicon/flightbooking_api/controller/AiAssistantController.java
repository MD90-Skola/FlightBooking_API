package se.lexicon.flightbooking_api.controller;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import se.lexicon.flightbooking_api.dto.ChatRequest;
import se.lexicon.flightbooking_api.dto.ChatResponse;
import se.lexicon.flightbooking_api.service.AiAssistantService;

@RestController
@RequestMapping(path = "/api/chat", produces = MediaType.APPLICATION_JSON_VALUE)
public class AiAssistantController {

    private final AiAssistantService aiAssistantService;

    public AiAssistantController(AiAssistantService aiAssistantService) {
        this.aiAssistantService = aiAssistantService;
    }

    // POST /api/chat  – rekommenderad användning
    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ChatResponse> chat(@RequestBody ChatRequest request) {
        return ResponseEntity.ok(aiAssistantService.chat(request));
    }

    // GET /api/chat/question?q=Hej – enkel snabbtest via webbläsare
    @GetMapping("/question")
    public ResponseEntity<ChatResponse> chatGet(@RequestParam(name = "q") String q) {
        return ResponseEntity.ok(aiAssistantService.chat(new ChatRequest(q)));
    }

    // GET /api/chat – kort hjälptext
    @GetMapping
    public ResponseEntity<String> info() {
        return ResponseEntity.ok("""
            Använd POST /api/chat med JSON body:
            { "message": "Visa tillgängliga flyg" }

            Snabbtest i browsern:
            GET /api/chat/question?q=Hej
            """);
    }
}
