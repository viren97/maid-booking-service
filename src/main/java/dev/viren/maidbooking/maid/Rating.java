package dev.viren.maidbooking.maid;

/** A customer rating from 0.0 to 5.0. */
public record Rating(double value) implements Comparable<Rating> {

    public Rating {
        if (Double.isNaN(value) || value < 0 || value > 5) {
            throw new IllegalArgumentException("rating must be between 0 and 5: " + value);
        }
    }

    @Override
    public int compareTo(Rating other) {
        return Double.compare(value, other.value);
    }
}
