package dev.viren.maidbooking.payment.gateway;

/** What the payment gateway answered. {@code reference} is the gateway's id for the transaction. */
public record GatewayResult(boolean success, String reference, String message) {

    public static GatewayResult approved(String reference) {
        return new GatewayResult(true, reference, null);
    }

    public static GatewayResult declined(String reference, String message) {
        return new GatewayResult(false, reference, message);
    }
}
