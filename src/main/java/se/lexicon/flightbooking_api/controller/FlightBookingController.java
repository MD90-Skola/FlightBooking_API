package se.lexicon.flightbooking_api.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import se.lexicon.flightbooking_api.dto.AvailableFlightDTO;
import se.lexicon.flightbooking_api.dto.BookFlightRequestDTO;
import se.lexicon.flightbooking_api.entity.FlightBooking;
import se.lexicon.flightbooking_api.mapper.FlightBookingMapper;          // 👈
import se.lexicon.flightbooking_api.repository.FlightBookingRepository;  // 👈
import se.lexicon.flightbooking_api.service.FlightBookingService;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = {"http://localhost:5173", "http://localhost:3000"})
public class FlightBookingController {

    private final FlightBookingService flightBookingService;
    private final FlightBookingRepository flightBookingRepository; // 👈
    private final FlightBookingMapper mapper;                      // 👈

    public FlightBookingController(FlightBookingService flightBookingService,
                                   FlightBookingRepository flightBookingRepository,   // 👈
                                   FlightBookingMapper mapper) {                      // 👈
        this.flightBookingService = flightBookingService;
        this.flightBookingRepository = flightBookingRepository; // 👈
        this.mapper = mapper;                                   // 👈
    }

    // --- LISTOR ---

    @GetMapping("/flights")
    public ResponseEntity<List<FlightBooking>> getAllFlights() {
        return ResponseEntity.ok(flightBookingService.getAll());
    }

    @GetMapping("/flights/available")
    public ResponseEntity<List<FlightBooking>> getAvailableFlights() {
        return ResponseEntity.ok(flightBookingService.getAvailable());
    }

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

    @GetMapping("/flights/my")
    public ResponseEntity<List<FlightBooking>> getMyBookings(@RequestParam("email") String email) {
        return ResponseEntity.ok(flightBookingService.getByPassengerEmail(email));
    }

    @PostMapping("/flights/cancel")
    public ResponseEntity<?> cancelByEmail(@RequestParam("email") String email) {
        return flightBookingService.cancelFirstByEmail(email)
                .<ResponseEntity<?>>map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.badRequest().body("No active booking found for " + email));
    }

    // --- BILLIGASTE ---

    @GetMapping("/flights/cheapest") // 👈 klassprefix "/api" + detta = "/api/flights/cheapest"
    public ResponseEntity<AvailableFlightDTO> getCheapestFlight() {
        return flightBookingRepository.findTopByOrderByPriceAsc()
                .map(mapper::toAvailableFlightDTO)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }
}
