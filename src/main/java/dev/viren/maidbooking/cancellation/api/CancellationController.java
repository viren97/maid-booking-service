package dev.viren.maidbooking.cancellation.api;

import dev.viren.maidbooking.cancellation.CancellationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/bookings/{bookingId}")
@Tag(name = "Cancellations", description = "Cancel one visit or the whole series; paid visits are refunded by policy")
public class CancellationController {

    private final CancellationService cancellationService;

    public CancellationController(CancellationService cancellationService) {
        this.cancellationService = cancellationService;
    }

    @PostMapping("/occurrences/{occurrenceId}/cancellations")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Cancel one visit",
            description = "Frees the slot. If the visit was paid: 100% refund with 24h+ notice, 50% with 2–24h, none under 2h.")
    @ApiResponse(responseCode = "201", description = "Cancelled")
    @ApiResponse(responseCode = "404", description = "Unknown booking or visit",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Visit already cancelled (ILLEGAL_STATE_TRANSITION) or already "
            + "started (CANCELLATION_NOT_ALLOWED)", content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public CancellationResponse cancelOccurrence(@PathVariable String bookingId, @PathVariable String occurrenceId) {
        return CancellationResponse.from(cancellationService.cancelOccurrence(bookingId, occurrenceId));
    }

    @PostMapping("/cancellations")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Cancel the whole series",
            description = "Cancels every visit that hasn't started and isn't already cancelled; past visits are kept.")
    @ApiResponse(responseCode = "201", description = "Cancelled")
    @ApiResponse(responseCode = "404", description = "Unknown booking",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "No upcoming visits left to cancel",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public CancellationResponse cancelSeries(@PathVariable String bookingId) {
        return CancellationResponse.from(cancellationService.cancelSeries(bookingId));
    }
}
