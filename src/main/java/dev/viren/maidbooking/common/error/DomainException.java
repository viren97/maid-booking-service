package dev.viren.maidbooking.common.error;

import lombok.Getter;

/** A business-rule failure. The API layer turns {@link #code()} into an HTTP status. */
@Getter
public class DomainException extends RuntimeException {

    private final ErrorCode code;

    public DomainException(ErrorCode code, String message) {
        super(message);
        this.code = code;
    }

    public static DomainException notFound(String what, String id) {
        return new DomainException(ErrorCode.NOT_FOUND, what + " " + id + " not found");
    }

    public static DomainException validation(String message) {
        return new DomainException(ErrorCode.VALIDATION_FAILED, message);
    }
}
