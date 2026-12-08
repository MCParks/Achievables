package us.mcparks.achievables.utils;

import com.google.gson.JsonParseException;
import com.google.gson.ToNumberStrategy;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.MalformedJsonException;

import java.io.IOException;

/**
 * One rule for the Java type of a whole number that achievement scripts see:
 * {@link Integer} if it fits in an int, otherwise {@link Long}.
 *
 * <p>Groovy's {@code x in list}, {@code list.contains(x)} and {@code indexOf} compare with
 * {@code equals}, and {@code Integer.valueOf(1).equals(Long.valueOf(1))} is false. So a value a script
 * stores in state during a session (an {@code Integer} from an event or a literal) must come back
 * as the same type after the state is saved as JSON and loaded again, and values the engine hands
 * to scripts (event fields) must follow the same rule. Both paths use this class.</p>
 */
public final class CanonicalNumbers {
    private CanonicalNumbers() {
    }

    /**
     * Gson strategy for numbers read into {@code Object}-typed slots (state maps): a whole number
     * (no fraction or exponent in the JSON) becomes an {@link Integer} if it fits, else a
     * {@link Long}; anything else (or a whole number beyond the long range) becomes a {@link Double}.
     */
    public static final ToNumberStrategy GSON_STRATEGY = CanonicalNumbers::readNumber;

    static Number readNumber(JsonReader in) throws IOException {
        String value = in.nextString();
        if (isWholeLiteral(value)) {
            try {
                return canonicalWhole(Long.parseLong(value));
            } catch (NumberFormatException ignored) {
                // beyond the long range: fall through to Double, as ToNumberPolicy.LONG_OR_DOUBLE did
            }
        }
        try {
            Double d = Double.valueOf(value);
            if ((d.isInfinite() || d.isNaN()) && !in.isLenient()) {
                throw new MalformedJsonException("JSON forbids NaN and infinities: " + d + "; at path " + in.getPath());
            }
            return d;
        } catch (NumberFormatException e) {
            throw new JsonParseException("Cannot parse " + value + "; at path " + in.getPath(), e);
        }
    }

    private static boolean isWholeLiteral(String value) {
        int start = value.startsWith("-") ? 1 : 0;
        if (start == value.length()) {
            return false;
        }
        for (int i = start; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c < '0' || c > '9') {
                return false;
            }
        }
        return true;
    }

    private static Number canonicalWhole(long value) {
        if (value >= Integer.MIN_VALUE && value <= Integer.MAX_VALUE) {
            return Integer.valueOf((int) value);
        }
        return Long.valueOf(value);
    }

    /**
     * Returns {@code value} with whole-number boxed types ({@link Long}, {@link Short}, {@link Byte})
     * converted to the canonical type ({@link Integer} if it fits, else {@link Long}). Other values,
     * including {@link Integer}, floating point numbers and non-numbers, are returned unchanged.
     */
    public static Object canonicalize(Object value) {
        if (value instanceof Long || value instanceof Short || value instanceof Byte) {
            return canonicalWhole(((Number) value).longValue());
        }
        return value;
    }
}
