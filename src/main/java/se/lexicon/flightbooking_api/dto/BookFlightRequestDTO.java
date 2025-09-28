package se.lexicon.flightbooking_api.dto;

public class BookFlightRequestDTO {
    private String passengerName;
    private String passengerEmail;

    public BookFlightRequestDTO() {}

    public BookFlightRequestDTO(String passengerName, String passengerEmail) {
        this.passengerName = passengerName;
        this.passengerEmail = passengerEmail;
    }

    public String getPassengerName() { return passengerName; }
    public void setPassengerName(String passengerName) { this.passengerName = passengerName; }
    public String getPassengerEmail() { return passengerEmail; }
    public void setPassengerEmail(String passengerEmail) { this.passengerEmail = passengerEmail; }
}
