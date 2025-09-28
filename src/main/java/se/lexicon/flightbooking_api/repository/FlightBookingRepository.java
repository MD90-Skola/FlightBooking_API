package se.lexicon.flightbooking_api.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import se.lexicon.flightbooking_api.entity.FlightBooking;
import se.lexicon.flightbooking_api.entity.FlightStatus;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface FlightBookingRepository extends JpaRepository<FlightBooking, Long> {

    Optional<FlightBooking> findTopByOrderByPriceAsc(); // ← ; behövs här

    List<FlightBooking> findByStatus(FlightStatus status);

    List<FlightBooking> findByDestinationContainingIgnoreCaseAndStatusAndDepartureTimeAfter(
            String destination, FlightStatus status, LocalDateTime departureAfter
    );

    Optional<FlightBooking> findFirstByPassengerEmailIgnoreCaseAndStatus(
            String passengerEmail, FlightStatus status
    );

    List<FlightBooking> findByPassengerEmailIgnoreCase(String passengerEmail);
}



