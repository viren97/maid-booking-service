package dev.viren.maidbooking.payment.api;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import dev.viren.maidbooking.payment.PayCommand;
import dev.viren.maidbooking.payment.PaymentInstrument;
import io.swagger.v3.oas.annotations.media.DiscriminatorMapping;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public record PaymentRequest(
        @Schema(description = "Visits to pay for. Leave out to pay every visit still awaiting payment.")
        List<@NotBlank String> occurrenceIds,
        @Valid @NotNull Instrument instrument) {

    PayCommand toCommand(String bookingId, String idempotencyKey) {
        return new PayCommand(bookingId, idempotencyKey, occurrenceIds, instrument.toDomain());
    }

    /** {@code method} picks the shape: CARD needs {@code cardToken}, UPI needs {@code vpa}, WALLET needs {@code walletId}. */
    @JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "method")
    @JsonSubTypes({
            @JsonSubTypes.Type(value = Instrument.Card.class, name = "CARD"),
            @JsonSubTypes.Type(value = Instrument.Upi.class, name = "UPI"),
            @JsonSubTypes.Type(value = Instrument.Wallet.class, name = "WALLET")})
    @Schema(oneOf = {Instrument.Card.class, Instrument.Upi.class, Instrument.Wallet.class},
            discriminatorProperty = "method",
            discriminatorMapping = {
                    @DiscriminatorMapping(value = "CARD", schema = Instrument.Card.class),
                    @DiscriminatorMapping(value = "UPI", schema = Instrument.Upi.class),
                    @DiscriminatorMapping(value = "WALLET", schema = Instrument.Wallet.class)})
    public sealed interface Instrument {

        PaymentInstrument toDomain();

        @Schema(name = "CardInstrument")
        record Card(@Schema(example = "tok_visa") @NotBlank String cardToken) implements Instrument {
            @Override
            public PaymentInstrument toDomain() {
                return new PaymentInstrument.Card(cardToken);
            }
        }

        @Schema(name = "UpiInstrument")
        record Upi(@Schema(example = "cust42@okicici") @NotBlank String vpa) implements Instrument {
            @Override
            public PaymentInstrument toDomain() {
                return new PaymentInstrument.Upi(vpa);
            }
        }

        @Schema(name = "WalletInstrument")
        record Wallet(@Schema(example = "w-123") @NotBlank String walletId) implements Instrument {
            @Override
            public PaymentInstrument toDomain() {
                return new PaymentInstrument.Wallet(walletId);
            }
        }
    }
}
