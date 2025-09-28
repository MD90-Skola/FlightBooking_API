package se.lexicon.flightbooking_api.service;

import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import se.lexicon.flightbooking_api.dto.ChatRequest;
import se.lexicon.flightbooking_api.dto.ChatResponse;
import se.lexicon.flightbooking_api.entity.FlightBooking;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

@Service
public class AiAssistantServiceImpl implements AiAssistantService {

    private final FlightBookingService flightService;

    public AiAssistantServiceImpl(FlightBookingService flightService) {
        this.flightService = flightService;
    }

    @Override
    public ChatResponse chat(ChatRequest req) {
        String msg = req == null ? "" : (req.getMessage() == null ? "" : req.getMessage().trim());
        if (!StringUtils.hasText(msg)) {
            return new ChatResponse("Hej! Jag är Airlines-bot. Vad vill du göra idag — se lediga flyg, boka, avboka eller kolla dina bokningar?");
        }

        String lower = msg.toLowerCase(Locale.ROOT);

        // 1) Se lediga flyg
        if (containsAny(lower, "lediga", "tillgängliga", "available") && containsAny(lower, "flyg", "flights")) {
            List<FlightBooking> list = flightService.getAvailable();
            if (list.isEmpty()) return new ChatResponse("Just nu finns inga lediga flyg.");
            return new ChatResponse(formatFlights("Lediga flyg", list));
        }

        // 2) Visa alla flyg
        if (containsAny(lower, "alla flyg", "alla flights", "all flights")) {
            List<FlightBooking> list = flightService.getAll();
            return new ChatResponse(formatFlights("Alla flyg", list));
        }

        // 3) Sök flyg (destination + tidigast)
        if (containsAny(lower, "sök", "search", "hitta")) {
            String destination = extractDestination(lower);
            LocalDateTime earliest = extractEarliest(lower);
            if (!StringUtils.hasText(destination)) {
                return new ChatResponse("Vilken destination vill du söka flyg till?");
            }
            List<FlightBooking> list = flightService.searchAvailableAfter(destination, earliest);
            if (list.isEmpty()) return new ChatResponse("Jag hittade inga lediga flyg till " + destination + ".");
            return new ChatResponse(formatFlights("Lediga flyg till " + destination, list));
        }

        // 4) Boka: "boka <id> åt <namn> <email>" eller "book id=3 name=... email=..."
        if (containsAny(lower, "boka", "book ")) {
            Long id = extractId(lower);
            String email = extractEmail(lower);
            String name = extractName(lower);
            if (id == null) return new ChatResponse("Vilket flight-ID vill du boka? Skriv t.ex. 'boka 3 åt Anna anna@example.com'");
            if (!StringUtils.hasText(name)) return new ChatResponse("Vad heter du? Skriv t.ex. 'boka " + id + " åt Anna anna@example.com'");
            if (!StringUtils.hasText(email)) return new ChatResponse("Vilken e-post vill du använda? Skriv t.ex. 'boka " + id + " åt " + name + " anna@example.com'");

            var booked = flightService.bookFlight(id, name, email);
            if (booked.isEmpty()) {
                return new ChatResponse("Kunde inte hitta ett ledigt flyg med id " + id + ".");
            }
            FlightBooking fb = booked.get();
            if (!email.equalsIgnoreCase(fb.getPassengerEmail())) {
                // om flighten inte var AVAILABLE händer ingen uppdatering i vår service – flagga som misslyckad
                return new ChatResponse("Det ser ut som att flyget inte gick att boka. Är det redan bokat?");
            }
            String txt = "Bokat! " + fb.getFlightNumber() + " → " + fb.getDestination() +
                    " (" + fb.getDepartureTime() + "). Bekräftelse skickas till " + email + ".";
            return new ChatResponse(txt);
        }

        // 5) Avboka: "avboka <email>" / "cancel <email>"
        if (containsAny(lower, "avboka", "cancel")) {
            String email = extractEmail(lower);
            if (!StringUtils.hasText(email)) {
                return new ChatResponse("Vilken e-post är bokningen gjord med?");
            }
            var cancelled = flightService.cancelFirstByEmail(email);
            if (cancelled.isEmpty()) {
                return new ChatResponse("Jag hittade ingen aktiv bokning kopplad till " + email + ".");
            }
            var fb = cancelled.get();
            String txt = "Din bokning (" + fb.getFlightNumber() + " → " + fb.getDestination() + ") är nu avbokad.";
            return new ChatResponse(txt);
        }

        // 6) Mina bokningar: "mina bokningar <email>" / "check bookings <email>"
        if (containsAny(lower, "mina bokningar", "my bookings", "kolla bokningar", "check bookings")) {
            String email = extractEmail(lower);
            if (!StringUtils.hasText(email)) {
                return new ChatResponse("Vilken e-post ska jag kolla bokningar för?");
            }
            var list = flightService.getByPassengerEmail(email);
            if (list.isEmpty()) {
                return new ChatResponse("Inga bokningar hittades för " + email + ".");
            }
            return new ChatResponse(formatFlights("Bokningar för " + email, list));
        }

        // 7) Naturlig fras "jag vill resa till spanien ... tidigast möjligt"
        if (containsAny(lower, "resa till", "till ")) {
            String dest = extractDestination(lower);
            if (!StringUtils.hasText(dest)) {
                return new ChatResponse("Vilken destination tänker du på?");
            }
            LocalDateTime earliest = extractEarliest(lower);
            var list = flightService.searchAvailableAfter(dest, earliest);
            if (list.isEmpty()) return new ChatResponse("Jag hittade inga lediga flyg till " + dest + ".");
            return new ChatResponse(formatFlights("Lediga flyg till " + dest, list));
        }

        // Fallback
        return new ChatResponse("Jag kan hjälpa dig att: se lediga flyg, söka på destination, boka (t.ex. 'boka 3 åt Anna anna@example.com'), avboka ('avboka anna@example.com') eller visa dina bokningar ('mina bokningar anna@example.com').");
    }

    // ----------------- Hjälpmetoder -----------------

    private static boolean containsAny(String source, String... needles) {
        for (String n : needles) if (source.contains(n)) return true;
        return false;
    }

    private static String formatFlights(String title, List<FlightBooking> flights) {
        StringBuilder sb = new StringBuilder(title).append(":\n");
        for (FlightBooking f : flights) {
            sb.append("- ").append(f.getId())
                    .append(" | ").append(f.getFlightNumber())
                    .append(" | ").append(f.getDestination())
                    .append(" | avgång: ").append(f.getDepartureTime())
                    .append(" | pris: ").append(f.getPrice())
                    .append("\n");
        }
        return sb.toString();
    }

    private static String extractDestination(String lower) {
        // Väldigt enkel heuristik: plocka ord efter "till "
        int i = lower.indexOf("till ");
        if (i >= 0) {
            String rest = lower.substring(i + 5).trim();
            // klipp vid första skiljetecken/kommandonyckelord
            rest = rest.replaceAll("[^a-zåäö\\s-].*$", "").trim();
            // ta första ordet
            String[] parts = rest.split("\\s+");
            if (parts.length > 0) return capitalize(parts[0]);
        }
        return null;
    }

    private static LocalDateTime extractEarliest(String lower) {
        if (lower.contains("nu") || lower.contains("tidigast möjligt") || lower.contains("asap")) {
            return LocalDateTime.now();
        }
        // Exempel: "2025-10-14"
        var m = java.util.regex.Pattern
                .compile("(\\d{4}-\\d{2}-\\d{2})")
                .matcher(lower);
        if (m.find()) {
            LocalDate d = LocalDate.parse(m.group(1));
            return d.atStartOfDay();
        }
        return LocalDateTime.now();
    }

    private static Long extractId(String lower) {
        // "boka 3" => 3
        var m = java.util.regex.Pattern
                .compile("\\b(\\d{1,6})\\b")
                .matcher(lower);
        if (m.find()) {
            try {
                return Long.parseLong(m.group(1));
            } catch (NumberFormatException ignored) {}
        }
        return null;
    }

    private static String extractEmail(String lower) {
        var m = java.util.regex.Pattern
                .compile("[a-z0-9._%+-]+@[a-z0-9.-]+\\.[a-z]{2,}")
                .matcher(lower);
        return m.find() ? m.group() : null;
    }

    private static String extractName(String lower) {
        // Exempel: "boka 3 åt Anna anna@example.com"
        int i = lower.indexOf("åt ");
        if (i >= 0) {
            String rest = lower.substring(i + 3).trim();
            // ta första ordet som inte är email
            String[] parts = rest.split("\\s+");
            for (String p : parts) {
                if (!p.contains("@")) return capitalize(p);
            }
        }
        // alternativ: "name=Anna"
        var m = java.util.regex.Pattern
                .compile("name=([a-zåäöA-ZÅÄÖ-]+)")
                .matcher(lower);
        if (m.find()) return capitalize(m.group(1));
        return null;
    }

    private static String capitalize(String s) {
        if (!StringUtils.hasText(s)) return s;
        return s.substring(0,1).toUpperCase(Locale.ROOT) + s.substring(1);
    }
}
