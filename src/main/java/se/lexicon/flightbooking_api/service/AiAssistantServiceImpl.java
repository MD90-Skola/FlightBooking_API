package se.lexicon.flightbooking_api.service;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import se.lexicon.flightbooking_api.dto.BookFlightRequestDTO;
import se.lexicon.flightbooking_api.dto.ChatRequest;
import se.lexicon.flightbooking_api.dto.ChatResponse;
import se.lexicon.flightbooking_api.dto.FlightBookingDTO;
import se.lexicon.flightbooking_api.dto.AvailableFlightDTO;

import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * AI-assistent med mjuk start:
 * - Enkel intent-detektering (sök/boka/avboka/mina bokningar)
 * - Kallar FlightBookingService när all data finns
 * - Annars: ber modellen guida vidare
 */







@Service
public class AiAssistantServiceImpl implements AiAssistantService {

    private final ChatClient chatClient;
    private final FlightBookingService flightBookingService;

    public AiAssistantServiceImpl(ChatClient.Builder chatClientBuilder,
                                  FlightBookingService flightBookingService) {
        this.chatClient = chatClientBuilder.build();
        this.flightBookingService = flightBookingService;
    }

    private static final String SYSTEM_PROMPT = """
        Du heter Flybot-4o
        Du är en kortfattad, artig reseassistent för FlightBooking API.
        Svara på svenska. Be tydligt om saknade fält:
        - Sök: destination (valfritt), datum (valfritt).
        - Boka: flightId (obligatoriskt), passengerName, passengerEmail.
        - Avboka: flightId, email.
        - Mina bokningar: email.
        Hitta aldrig på flyg. Om något saknas: ställ en enda, specifik fråga.
        """;

    // Plocka ev. flightId / email / namn från fritext
    private static final Pattern FLIGHT_ID = Pattern.compile("\\b(\\d{1,9})\\b");
    private static final Pattern EMAIL = Pattern.compile("([\\w._%+-]+@[\\w.-]+\\.[A-Za-z]{2,})");
    private static final Pattern NAME = Pattern.compile("namn\\s*[:=]\\s*([\\p{L} .'-]{2,})", Pattern.CASE_INSENSITIVE);

    @Override
    public ChatResponse chat(ChatRequest request) {
        String msg = (request != null && StringUtils.hasText(request.getMessage()))
                ? request.getMessage().trim()
                : "Hej!";

        String lower = msg.toLowerCase(Locale.ROOT);

        // === SÖK TILLGÄNGLIGA FLYG ===
        if (containsAny(lower, "tillgängliga", "visa flyg", "sök flyg", "available", "sökningar")) {
            List<AvailableFlightDTO> flights = flightBookingService.findAvailableFlights();
            if (flights.isEmpty()) {
                return new ChatResponse("Det finns tyvärr inga tillgängliga flyg just nu.");
            }
            StringBuilder sb = new StringBuilder("Här är tillgängliga flyg (FlightId – FlightNo – Destination – Avgång – Pris):\n");
            for (AvailableFlightDTO f : flights) {
                sb.append(String.format("%d – %s – %s – %s – %.2f%n",
                        f.id(),               // record accessor (inte getId)
                        f.flightNumber(),     // inte getFlightNumber
                        f.destination(),
                        f.departureTime(),
                        f.price()));
            }
            sb.append("\nSkriv: \"Boka <flightId> åt <namn> email: <din@epost.se>\" för att boka.");
            return new ChatResponse(sb.toString());
        }

        // === MINA BOKNINGAR ===
        if (containsAny(lower, "mina bokningar", "mina biljetter", "my bookings")) {
            String email = extractEmail(msg);
            if (email == null) {
                return new ChatResponse("Vilken e-postadress ska jag söka dina bokningar på?");
            }
            List<FlightBookingDTO> bookings = flightBookingService.findBookingsByEmail(email);
            if (bookings.isEmpty()) {
                return new ChatResponse("Jag hittade inga bokningar för " + email + ".");
            }
            StringBuilder sb = new StringBuilder("Dina bokningar:\n");
            for (FlightBookingDTO b : bookings) {
                // Antag att FlightBookingDTO är ett record med liknande fält/namn
                sb.append(String.format("ID:%d – %s – %s → %s – Status:%s – Pris:%.2f%n",
                        b.id(),
                        b.flightNumber(),
                        b.departureTime(),
                        b.destination(),
                        b.status(),
                        b.price()));
            }
            return new ChatResponse(sb.toString());
        }

        // === AVBOKA ===
        if (containsAny(lower, "avboka", "cancel")) {
            Long id = extractFlightId(msg);
            String email = extractEmail(msg);
            if (id == null && email == null) {
                return new ChatResponse("För att avboka behöver jag både flightId och e-post. Ex: \"Avboka 12, email: test@example.com\".");
            } else if (id == null) {
                return new ChatResponse("Vilket flightId vill du avboka?");
            } else if (email == null) {
                return new ChatResponse("Vilken e-post är bokningen gjord med?");
            }
            flightBookingService.cancelFlight(id, email);
            return new ChatResponse("Klart! Jag har avbokat flight " + id + " för " + email + ".");
        }

        // === BOKA ===
        if (containsAny(lower, "boka", "book")) {
            Long id = extractFlightId(msg);
            String email = extractEmail(msg);
            String name = extractName(msg);

            if (id == null || !StringUtils.hasText(name) || email == null) {
                return new ChatResponse("""
                        För att boka behöver jag:
                        • flightId
                        • namn (ex: "namn: Namn Efternamn")
                        • e-post (ex: "email: test@example.com")
                        Exempel: "Boka 12 åt namn: Namn Efternamn email: test@example.com"
                        """);
            }

            // BookFlightRequestDTO är ett record -> använd konstruktorn
            BookFlightRequestDTO req = new BookFlightRequestDTO(name, email);
            var booked = flightBookingService.bookFlight(id, req);

            return new ChatResponse(String.format(
                    "Bokat! %s till %s för %s (%s). Pris: %.2f. Boknings-ID: %d.",
                    booked.flightNumber(),
                    booked.destination(),
                    booked.passengerName(),
                    booked.passengerEmail(),
                    booked.price(),
                    booked.id()
            ));
        }

        // === FALLBACK TILL MODELLEN ===
        String llm = chatClient
                .prompt()
                .system(SYSTEM_PROMPT)
                .user(msg)
                .call()
                .content();

        return new ChatResponse(llm);
    }

    private static boolean containsAny(String text, String... needles) {
        for (String n : needles) if (text.contains(n)) return true;
        return false;
    }

    private static Long extractFlightId(String text) {
        Matcher m = FLIGHT_ID.matcher(text);
        return m.find() ? Long.parseLong(m.group(1)) : null;
    }

    private static String extractEmail(String text) {
        Matcher m = EMAIL.matcher(text);
        return m.find() ? m.group(1) : null;
    }

    private static String extractName(String text) {
        Matcher m = NAME.matcher(text);
        return m.find() ? m.group(1).trim() : null;
    }
}
