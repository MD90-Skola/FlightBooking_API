// src/main/java/se/lexicon/flightbooking_api/dto/ChatRequest.java
package se.lexicon.flightbooking_api.dto;

public class ChatRequest {
    private String message;

    public ChatRequest() {}
    public ChatRequest(String message) { this.message = message; }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
}
