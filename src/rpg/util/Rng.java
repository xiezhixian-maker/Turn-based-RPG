package rpg.util;

import java.util.Random;

/**
 * Small wrapper around {@link Random} so every random decision in the game goes
 * through one place. A seed can be supplied to make battles reproducible in tests.
 */
public final class Rng {

    private final Random random;

    private Rng(Random random) {
        this.random = random;
    }

    public Rng() {
        this(new Random());
    }

    public Rng(long seed) {
        this(new Random(seed));
    }

    /** @return a value in [0, bound) */
    public int nextInt(int bound) {
        if (bound <= 0) {
            return 0;
        }
        return random.nextInt(bound);
    }

    /** @return a value in [minInclusive, maxInclusive] */
    public int range(int minInclusive, int maxInclusive) {
        if (maxInclusive <= minInclusive) {
            return minInclusive;
        }
        return minInclusive + random.nextInt(maxInclusive - minInclusive + 1);
    }

    /** @return true with the given probability, expressed as a percentage */
    public boolean chance(int percent) {
        if (percent <= 0) {
            return false;
        }
        if (percent >= 100) {
            return true;
        }
        return random.nextInt(100) < percent;
    }

    /** @return a double in [0.0, 1.0) */
    public double nextDouble() {
        return random.nextDouble();
    }

    /** Picks a random element of a non-empty array. */
    public <T> T pick(T[] values) {
        if (values == null || values.length == 0) {
            throw new IllegalArgumentException("cannot pick from an empty array");
        }
        return values[random.nextInt(values.length)];
    }
}
