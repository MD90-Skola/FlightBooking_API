package se.lexicon.flightbooking_api.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import se.lexicon.flightbooking_api.entity.FlightBooking;
import se.lexicon.flightbooking_api.entity.FlightStatus;
import se.lexicon.flightbooking_api.repository.FlightBookingRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
@Transactional
public class FlightBookingServiceImpl implements FlightBookingService {

    private final FlightBookingRepository repo;

    public FlightBookingServiceImpl(FlightBookingRepository repo) {
        this.repo = repo;
    }

    @Override
    @Transactional(readOnly = true)
    public List<FlightBooking> getAll() {
        return repo.findAll();
    }

    @Override
    @Transactional(readOnly = true)
    public List<FlightBooking> getAvailable() {
        return repo.findByStatus(FlightStatus.AVAILABLE);
    }

    @Override
    @Transactional(readOnly = true)
    public List<FlightBooking> searchAvailableAfter(String destination, LocalDateTime earliest) {
        if (earliest == null) earliest = LocalDateTime.now();
        String dest = destination == null ? "" : destination;
        return repo.findByDestinationContainingIgnoreCaseAndStatusAndDepartureTimeAfter(
                dest, FlightStatus.AVAILABLE, earliest
        );
    }

    @Override
    public Optional<FlightBooking> bookFlight(Long id, String name, String email) {
        return repo.findById(id).map(f -> {
            if (f.getStatus() != FlightStatus.AVAILABLE) {
                return f; // ingen ändring
            }
            f.setPassengerName(name);
            f.setPassengerEmail(email);
            f.setStatus(FlightStatus.BOOKED);
            return repo.save(f);
        });
    }

    @Override
    public Optional<FlightBooking> cancelFirstByEmail(String email) {
        var maybe = repo.findFirstByPassengerEmailIgnoreCaseAndStatus(email, FlightStatus.BOOKED);
        if (maybe.isEmpty()) return Optional.empty();

        FlightBooking f = maybe.get();
        // Avbokning = tillbaka till AVAILABLE + rensa passagerarinfo
        f.setStatus(FlightStatus.AVAILABLE);
        f.setPassengerName(null);
        f.setPassengerEmail(null);
        return Optional.of(repo.save(f));
    }

    @Override
    @Transactional(readOnly = true)
    public List<FlightBooking> getByPassengerEmail(String email) {
        return repo.findByPassengerEmailIgnoreCase(email);
    }
}
