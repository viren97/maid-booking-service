package dev.viren.maidbooking.payment;

/** How the customer pays. Each method carries its own details. */
public sealed interface PaymentInstrument {

    PaymentMethod method();

    record Card(String cardToken) implements PaymentInstrument {
        @Override
        public PaymentMethod method() {
            return PaymentMethod.CARD;
        }
    }

    record Upi(String vpa) implements PaymentInstrument {
        @Override
        public PaymentMethod method() {
            return PaymentMethod.UPI;
        }
    }

    record Wallet(String walletId) implements PaymentInstrument {
        @Override
        public PaymentMethod method() {
            return PaymentMethod.WALLET;
        }
    }
}
