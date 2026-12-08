package us.mcparks.achievables.utils;

import org.junit.Test;
import us.mcparks.achievables.AchievableManager;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;

public class CanonicalNumbersTest {

    private static Map<String, Object> roundTrip(Map<String, Object> state) {
        String json = AchievableGsonManager.getGson().toJson(state);
        return AchievableGsonManager.getGson().fromJson(json, AchievableManager.achievableStateMapType);
    }

    private static void assertSameValueAndType(Object expected, Object actual) {
        assertEquals(expected, actual);
        if (expected != null) {
            assertEquals("type of " + expected, expected.getClass(), actual.getClass());
        }
    }

    @Test
    public void wholeNumbersThatFitAnIntReloadAsInteger() {
        Map<String, Object> state = new HashMap<>();
        state.put("zero", 0);
        state.put("progress", 15);
        state.put("negative", -7);
        state.put("max", Integer.MAX_VALUE);
        state.put("min", Integer.MIN_VALUE);

        Map<String, Object> reloaded = roundTrip(state);
        for (String key : state.keySet()) {
            assertSameValueAndType(state.get(key), reloaded.get(key));
        }
    }

    @Test
    public void wholeNumbersBeyondIntReloadAsLong() {
        Map<String, Object> state = new HashMap<>();
        state.put("justAboveInt", (long) Integer.MAX_VALUE + 1);
        state.put("justBelowInt", (long) Integer.MIN_VALUE - 1);
        state.put("timestamp", 1796601600000L);
        state.put("maxLong", Long.MAX_VALUE);
        state.put("minLong", Long.MIN_VALUE);

        Map<String, Object> reloaded = roundTrip(state);
        for (String key : state.keySet()) {
            assertSameValueAndType(state.get(key), reloaded.get(key));
        }
    }

    @Test
    public void fractionalNumbersReloadAsDouble() {
        Map<String, Object> state = new HashMap<>();
        state.put("half", 0.5d);
        state.put("wholeDouble", 5.0d);
        state.put("negative", -2.25d);
        state.put("tiny", 1.0e-10d);
        state.put("huge", 1.0e300d);

        Map<String, Object> reloaded = roundTrip(state);
        for (String key : state.keySet()) {
            assertSameValueAndType(state.get(key), reloaded.get(key));
        }
    }

    @Test
    public void wholeNumberBeyondLongRangeReloadsAsDouble() {
        Map<String, Object> reloaded = AchievableGsonManager.getGson().fromJson("{\"n\": 123456789012345678901234567890}",
                AchievableManager.achievableStateMapType);
        assertSameValueAndType(1.2345678901234568e29d, reloaded.get("n"));
    }

    @Test
    public void nestedListsAndMapsKeepTheirTypes() {
        List<Object> rides = new ArrayList<>(Arrays.asList(23, 174, 61, 61));
        Map<String, Object> inner = new LinkedHashMap<>();
        inner.put("count", 3);
        inner.put("lastAt", 1796601600000L);
        inner.put("ratio", 0.75d);
        inner.put("ids", new ArrayList<>(Arrays.asList(1, 2, 3000000000L)));
        Map<String, Object> state = new HashMap<>();
        state.put("ridesCompleted", rides);
        state.put("nested", inner);
        state.put("listOfMaps", new ArrayList<>(Arrays.asList(new LinkedHashMap<>(inner))));
        state.put("name", "abc");
        state.put("flag", true);
        state.put("nothing", null);

        Map<String, Object> reloaded = roundTrip(state);

        List<?> reloadedRides = (List<?>) reloaded.get("ridesCompleted");
        assertEquals(rides.size(), reloadedRides.size());
        for (int i = 0; i < rides.size(); i++) {
            assertSameValueAndType(rides.get(i), reloadedRides.get(i));
        }
        assertNestedMap(inner, (Map<?, ?>) reloaded.get("nested"));
        assertNestedMap(inner, (Map<?, ?>) ((List<?>) reloaded.get("listOfMaps")).get(0));
        assertSameValueAndType("abc", reloaded.get("name"));
        assertSameValueAndType(true, reloaded.get("flag"));
        assertNull(reloaded.get("nothing"));
        // a second round trip changes nothing
        assertEquals(reloaded, roundTrip(reloaded));
    }

    private static void assertNestedMap(Map<String, Object> expected, Map<?, ?> actual) {
        assertSameValueAndType(expected.get("count"), actual.get("count"));
        assertSameValueAndType(expected.get("lastAt"), actual.get("lastAt"));
        assertSameValueAndType(expected.get("ratio"), actual.get("ratio"));
        List<?> expectedIds = (List<?>) expected.get("ids");
        List<?> actualIds = (List<?>) actual.get("ids");
        for (int i = 0; i < expectedIds.size(); i++) {
            assertSameValueAndType(expectedIds.get(i), actualIds.get(i));
        }
    }

    @Test
    public void reloadedIdsMatchIntegersWithContains() {
        Map<String, Object> state = new HashMap<>();
        state.put("ridesCompleted", new ArrayList<>(Arrays.asList(23, 174)));
        List<?> reloaded = (List<?>) roundTrip(state).get("ridesCompleted");
        assertEquals(true, reloaded.contains(23));
        assertEquals(1, reloaded.indexOf(174));
    }

    @Test
    public void canonicalizeUsesTheSameRule() {
        assertSameValueAndType(5, CanonicalNumbers.canonicalize(5L));
        assertSameValueAndType(5, CanonicalNumbers.canonicalize((short) 5));
        assertSameValueAndType(-5, CanonicalNumbers.canonicalize((byte) -5));
        assertSameValueAndType(3000000000L, CanonicalNumbers.canonicalize(3000000000L));
        assertSameValueAndType(Integer.MIN_VALUE, CanonicalNumbers.canonicalize((long) Integer.MIN_VALUE));
        Integer boxed = 7;
        assertSame(boxed, CanonicalNumbers.canonicalize(boxed));
        assertSameValueAndType(1.5d, CanonicalNumbers.canonicalize(1.5d));
        assertSameValueAndType(1.5f, CanonicalNumbers.canonicalize(1.5f));
        assertSameValueAndType("x", CanonicalNumbers.canonicalize("x"));
        assertNull(CanonicalNumbers.canonicalize(null));
    }
}
