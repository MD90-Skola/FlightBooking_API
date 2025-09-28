package se.lexicon.flightbooking_api.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import se.lexicon.flightbooking_api.dto.BookFlightRequestDTO;
import se.lexicon.flightbooking_api.entity.FlightBooking;
import se.lexicon.flightbooking_api.service.FlightBookingService;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = {"http://localhost:5173", "http://localhost:3000"})
public class FlightBookingController {

    private final FlightBookingService flightBookingService;

    public FlightBookingController(FlightBookingService flightBookingService) {
        this.flightBookingService = flightBookingService;
    }

    // --- LISTOR ---

    /** Alla flyg (för kortlistan i frontend) */
    @GetMapping("/flights")
    public ResponseEntity<List<FlightBooking>> getAllFlights() {
        return ResponseEntity.ok(flightBookingService.getAll());
    }

    /** Endast lediga flyg */
    @GetMapping("/flights/available")
    public ResponseEntity<List<FlightBooking>> getAvailableFlights() {
        return ResponseEntity.ok(flightBookingService.getAvailable());
    }

    /** Sök lediga flyg efter destination och tidigaste avgång */
    @GetMapping("/flights/search")
    public ResponseEntity<List<FlightBooking>> searchAvailable(
            @RequestParam(name = "destination", required = false, defaultValue = "") String destination,
            @RequestParam(name = "earliest", required = false) String earliest
    ) {
        LocalDateTime from = earliest != null && !earliest.isBlank()
                ? LocalDateTime.parse(earliest) : LocalDateTime.now();
        return ResponseEntity.ok(flightBookingService.searchAvailableAfter(destination, from));
    }



    // --- BOKA / AVBOKA / MINA BOKNINGAR ---

    /** Boka ett flyg */
    @PostMapping("/flights/{id}/book")
    public ResponseEntity<?> bookFlight(
            @PathVariable Long id,
            @RequestBody BookFlightRequestDTO req
    ) {
        if (req == null || req.getPassengerEmail() == null || req.getPassengerName() == null) {
            return ResponseEntity.badRequest().body("Missing passengerName/passengerEmail");
        }
        return flightBookingService.bookFlight(id, req.getPassengerName(), req.getPassengerEmail())
                .<ResponseEntity<?>>map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.badRequest().body("Flight not found or not available"));
    }

    /** Mina bokningar */
    @GetMapping("/flights/my")
    public ResponseEntity<List<FlightBooking>> getMyBookings(@RequestParam("email") String email) {
        return ResponseEntity.ok(flightBookingService.getByPassengerEmail(email));
    }

    /** Avboka första aktiva bokningen för e-posten */
    @PostMapping("/flights/cancel")
    public ResponseEntity<?> cancelByEmail(@RequestParam("email") String email) {
        return flightBookingService.cancelFirstByEmail(email)
                .<ResponseEntity<?>>map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.badRequest().body("No active booking found for " + email));
    }






}
