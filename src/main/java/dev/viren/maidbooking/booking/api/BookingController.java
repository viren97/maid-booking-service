package dev.viren.maidbooking.booking.api;

import dev.viren.maidbooking.booking.Booking;
import dev.viren.maidbooking.booking.BookingService;
import dev.viren.maidbooking.config.AppProperties;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.time.ZoneId;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/bookings")
@Tag(name = "Bookings", description = "Book a maid: instant, scheduled or recurring")
public class BookingController {

    private final BookingService bookingService;
    private final ZoneId zone;

    public BookingController(BookingService bookingService, AppProperties properties) {
        this.bookingService = bookingService;
        this.zone = properties.zoneId();
    }

    @PostMapping
    @Operation(summary = "Book a maid",
            description = "`type` picks the request shape. Every visit must fit the maid's working hours and be free; "
                    + "if any visit can't be taken, nothing is booked. Visits start as PENDING_PAYMENT.")
    @ApiResponse(responseCode = "201", description = "Booked; visits are PENDING_PAYMENT")
    @ApiResponse(responseCode = "400", description = "Invalid request",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Unknown maid",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "SLOT_UNAVAILABLE: `conflicts` lists the visits that can't be taken",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<BookingResponse> create(@Valid @RequestBody CreateBookingRequest request) {
        Booking booking = bookingService.create(request.toDomain());
        return ResponseEntity.created(URI.create("/api/v1/bookings/" + booking.id()))
                .body(BookingResponse.from(booking, zone));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a booking with all its visits")
    @ApiResponse(responseCode = "200", description = "Found")
    @ApiResponse(responseCode = "404", description = "Unknown booking",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public BookingResponse get(@PathVariable String id) {
        return BookingResponse.from(bookingService.get(id), zone);
    }
}
