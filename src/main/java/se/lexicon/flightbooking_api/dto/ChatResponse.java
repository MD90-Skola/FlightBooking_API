package se.lexicon.flightbooking_api.dto;

/**
 * Svar från /api/chat
 */
public class ChatResponse {
    private String reply;

    public ChatResponse() {}
    public ChatResponse(String reply) { this.reply = reply; }

    public String getReply() { return reply; }
    public void setReply(String reply) { this.reply = reply; }
}
