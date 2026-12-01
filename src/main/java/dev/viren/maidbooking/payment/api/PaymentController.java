package dev.viren.maidbooking.payment.api;

import dev.viren.maidbooking.config.AppProperties;
import dev.viren.maidbooking.payment.PaymentService;
import dev.viren.maidbooking.payment.PaymentService.PaymentOutcome;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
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
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Tag(name = "Payments", description = "Pay for visits by card, UPI or wallet (mock gateway)")
public class PaymentController {

    private final PaymentService paymentService;
    private final ZoneId zone;

    public PaymentController(PaymentService paymentService, AppProperties properties) {
        this.paymentService = paymentService;
        this.zone = properties.zoneId();
    }

    @PostMapping("/api/v1/bookings/{bookingId}/payments")
    @Operation(summary = "Pay for visits of a booking",
            description = "Charges synchronously. A declined charge is still recorded (status FAILED) and the visits "
                    + "stay PENDING_PAYMENT. The mock gateway declines VPA fail@upi, card tok_declined and wallet "
                    + "w-declined.")
    @ApiResponse(responseCode = "201", description = "Payment recorded (SUCCEEDED or FAILED)")
    @ApiResponse(responseCode = "200", description = "Replay: same Idempotency-Key and body as an earlier request")
    @ApiResponse(responseCode = "400", description = "Invalid request or missing Idempotency-Key",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Unknown booking or visit",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Visit not awaiting payment, or the same key is still being processed",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "422", description = "Idempotency-Key reused with a different body",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<PaymentResponse> pay(
            @PathVariable String bookingId,
            @Parameter(description = "Unique per payment attempt; resend the same key to retry safely", example = "pay-recurring-1")
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            @Valid @RequestBody PaymentRequest request) {
        PaymentOutcome outcome = paymentService.pay(request.toCommand(bookingId, idempotencyKey));
        PaymentResponse body = PaymentResponse.from(outcome.payment(), zone);
        return outcome.replayed()
                ? ResponseEntity.ok(body)
                : ResponseEntity.created(URI.create("/api/v1/payments/" + body.id())).body(body);
    }

    @GetMapping("/api/v1/payments/{id}")
    @Operation(summary = "Get a payment")
    @ApiResponse(responseCode = "200", description = "Found")
    @ApiResponse(responseCode = "404", description = "Unknown payment",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public PaymentResponse get(@PathVariable String id) {
        return PaymentResponse.from(paymentService.get(id), zone);
    }
}
