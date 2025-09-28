package se.lexicon.flightbooking_api.service;

import se.lexicon.flightbooking_api.entity.FlightBooking;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface FlightBookingService {

    List<FlightBooking> getAll();

    List<FlightBooking> getAvailable();

    List<FlightBooking> searchAvailableAfter(String destination, LocalDateTime earliest);

    Optional<FlightBooking> bookFlight(Long id, String name, String email);

    Optional<FlightBooking> cancelFirstByEmail(String email);

    List<FlightBooking> getByPassengerEmail(String email);
}
