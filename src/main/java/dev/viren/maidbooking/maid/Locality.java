package dev.viren.maidbooking.maid;

import java.util.Locale;

/** A neighbourhood, compared case- and whitespace-insensitively ("Koramangala " == "koramangala"). */
public record Locality(String name) {

    public Locality {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("locality must not be blank");
        }
        name = name.trim().toLowerCase(Locale.ROOT);
    }
}
