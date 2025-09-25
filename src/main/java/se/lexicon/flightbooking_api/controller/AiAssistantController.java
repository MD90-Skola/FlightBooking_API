package se.lexicon.flightbooking_api.controller;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import se.lexicon.flightbooking_api.dto.ChatRequest;
import se.lexicon.flightbooking_api.dto.ChatResponse;
import se.lexicon.flightbooking_api.service.AiAssistantService;

import java.util.HashMap;
import java.util.Map;

/**
 * AI Assistant REST-controller.
 * Ger ett enkelt gränssnitt för frontend att prata med modellen.
 */
@Slf4j
@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
@CrossOrigin(origins = {"http://localhost:5173", "http://127.0.0.1:5173"})
public class AiAssistantController {

    private static final String ASSISTANT_NAME = "Airlines-bot";

    private final AiAssistantService aiAssistantService;

    /**
     * Enklaste sättet från webbläsaren: GET /api/ai/chat?q=Hej
     */
    @GetMapping("/chat")
    public ResponseEntity<Map<String, Object>> chatGet(@RequestParam("q") String q) {
        ChatRequest req = new ChatRequest();
        // Anpassa till ditt DTO-fältnamn: setMessage / setPrompt / setContent
        req.setMessage(q);

        ChatResponse resp = aiAssistantService.chat(req);
        String reply = safeReply(resp);

        Map<String, Object> body = new HashMap<>();
        body.put("assistantName", ASSISTANT_NAME);
        body.put("reply", reply);

        return ResponseEntity.ok(body);
    }

    /**
     * POST /api/ai/chat
     * Body exempel:
     * { "message": "Hej! Kan du visa lediga flyg?" }
     */
    @PostMapping("/chat")
    public ResponseEntity<Map<String, Object>> chatPost(@RequestBody ChatRequest req) {
        ChatResponse resp = aiAssistantService.chat(req);
        String reply = safeReply(resp);

        Map<String, Object> body = new HashMap<>();
        body.put("assistantName", ASSISTANT_NAME);
        body.put("reply", reply);

        return ResponseEntity.ok(body);
    }

    /**
     * Litet hjälp-endpoint för att läsa ut bottnamnet (frivilligt).
     */
    @GetMapping("/name")
    public ResponseEntity<Map<String, Object>> getAssistantName() {
        Map<String, Object> body = new HashMap<>();
        body.put("assistantName", ASSISTANT_NAME);
        return ResponseEntity.ok(body);
    }

    // --- Helpers ---

    private String safeReply(ChatResponse resp) {
        if (resp == null) return "Inget svar från assistenten.";
        // Anpassa till ditt DTO-fältnamn: getReply / getMessage / getContent
        String r = resp.getReply();
        if (r == null || r.isBlank()) {
            // Faller tillbaka på toString OM du vill, men vi returnerar hellre en tydlig text
            return "Assistenten gav ett tomt svar.";
        }
        return r;
    }
}
