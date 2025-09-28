package se.lexicon.flightbooking_api.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "flight_booking")
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
public class FlightBooking {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "flight_number", nullable = false)
    private String flightNumber;

    @Column(name = "destination")
    private String destination;

    @Column(name = "price")
    private Double price;

    @Enumerated(EnumType.STRING)
    @Column(name = "status")
    private FlightStatus status; // AVAILABLE / BOOKED

    @Column(name = "passenger_name")
    private String passengerName;

    @Column(name = "passenger_email")
    private String passengerEmail;

    @Column(name = "departure_time", nullable = false)
    private LocalDateTime departureTime;

    @Column(name = "arrival_time", nullable = false)
    private LocalDateTime arrivalTime;

    private String imageUrl;
    private String origin;


    // --- Hjälpmetoder (frivilliga men praktiska) ---

    public boolean isAvailable() {
        return this.status == FlightStatus.AVAILABLE;
    }

    public void book(String name, String email) {
        this.passengerName = name;
        this.passengerEmail = email;
        this.status = FlightStatus.BOOKED;
    }

    public void cancel() {
        this.passengerName = null;
        this.passengerEmail = null;
        this.status = FlightStatus.AVAILABLE;
    }
}
