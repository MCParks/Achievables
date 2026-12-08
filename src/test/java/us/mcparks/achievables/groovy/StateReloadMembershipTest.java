package us.mcparks.achievables.groovy;

import org.junit.Before;
import org.junit.Test;
import us.mcparks.achievables.AchievableManager;
import us.mcparks.achievables.Achievables;
import us.mcparks.achievables.dsl.BigalsIntegratedGroovyAchievementLanguage;
import us.mcparks.achievables.dsl.meta.AchievableMeta;
import us.mcparks.achievables.dsl.meta.MetaBuilder;
import us.mcparks.achievables.events.Event;
import us.mcparks.achievables.events.PlayerEvent;
import us.mcparks.achievables.framework.Achievable;
import us.mcparks.achievables.framework.AchievablePlayer;
import us.mcparks.achievables.framework.StatefulAchievable;
import us.mcparks.achievables.triggers.AchievableTrigger;
import us.mcparks.achievables.triggers.EventAchievableTrigger;
import us.mcparks.achievables.utils.AchievableGsonManager;

import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * A BIGAL achievement that keeps event ids in a state list and checks membership with {@code in}
 * must give the same answer before and after its state is saved as JSON and loaded again
 * (what a proxy restart does).
 */
public class StateReloadMembershipTest {

    public static class TestPlayer implements AchievablePlayer {
        @Override
        public String toString() {
            return "test-player";
        }
    }

    public static class RideEvent implements Event, PlayerEvent {
        private final AchievablePlayer player;
        private final int rideId;

        public RideEvent(AchievablePlayer player, int rideId) {
            this.player = player;
            this.rideId = rideId;
        }

        public int getRideId() {
            return rideId;
        }

        @Override
        public AchievablePlayer getApplicablePlayer() {
            return player;
        }
    }

    /** An event whose ids are typed long/short/byte, as some engine events are. */
    public static class WideIdEvent implements Event, PlayerEvent {
        private final AchievablePlayer player;
        private final long longId;
        private final short shortId;
        private final byte byteId;
        private final long bigId;

        public WideIdEvent(AchievablePlayer player, long longId, short shortId, byte byteId, long bigId) {
            this.player = player;
            this.longId = longId;
            this.shortId = shortId;
            this.byteId = byteId;
            this.bigId = bigId;
        }

        public long getLongId() {
            return longId;
        }

        public short getShortId() {
            return shortId;
        }

        public byte getByteId() {
            return byteId;
        }

        public long getBigId() {
            return bigId;
        }

        public Long lookupId(int offset) {
            return longId + offset;
        }

        @Override
        public AchievablePlayer getApplicablePlayer() {
            return player;
        }
    }

    /** Keeps state in a cache that "restart" drops; the stored copy is JSON, like achievable_state. */
    public static class JsonBackedManager implements AchievableManager {
        final Map<AchievablePlayer, Map<String, Object>> cache = new HashMap<>();
        final Map<AchievablePlayer, String> stored = new HashMap<>();
        final Map<StatefulAchievable, Map<String, Object>> staticState = new HashMap<>();
        final Set<AchievablePlayer> completed = new HashSet<>();
        final List<AchievablePlayer> players;

        public JsonBackedManager(AchievablePlayer player) {
            this.players = Collections.singletonList(player);
        }

        public void restart() {
            cache.clear();
        }

        @Override
        public void processTrigger(AchievableTrigger trigger) {
        }

        @Override
        public boolean isCompleted(Achievable achievable, AchievablePlayer player) {
            return completed.contains(player);
        }

        @Override
        public void completeAchievable(Achievable achievable, AchievablePlayer player) {
            completed.add(player);
        }

        @Override
        public Collection<AchievablePlayer> getCurrentPlayers() {
            return players;
        }

        @Override
        public Map<String, Object> getPlayerState(AchievablePlayer player, StatefulAchievable achievable) {
            Map<String, Object> state = cache.get(player);
            if (state == null && stored.containsKey(player)) {
                state = AchievableGsonManager.getGson().fromJson(stored.get(player), achievableStateMapType);
                cache.put(player, state);
            }
            return state;
        }

        @Override
        public void setPlayerState(AchievablePlayer player, StatefulAchievable achievable, Map<String, Object> state, boolean persist) {
            cache.put(player, state);
            if (persist) {
                stored.put(player, AchievableGsonManager.getGson().toJson(state));
            }
        }

        @Override
        public Map<String, Object> getStaticState(StatefulAchievable achievable) {
            return staticState.get(achievable);
        }

        @Override
        public void setStaticState(StatefulAchievable achievable, Map<String, Object> state) {
            staticState.put(achievable, state);
        }

        @Override
        public void initializePlayerState(AchievablePlayer player, StatefulAchievable achievable) {
            setPlayerState(player, achievable, achievable.getInitialPlayerState(), true);
        }

        @Override
        public void initializeStaticState(StatefulAchievable achievable) {
            staticState.put(achievable, achievable.getInitialStaticState());
        }

        @Override
        public Class<? extends Event> getEventClass(String eventClassName) {
            if (eventClassName.equals("RideEvent")) return RideEvent.class;
            if (eventClassName.equals("WideIdEvent")) return WideIdEvent.class;
            throw new IllegalArgumentException(eventClassName);
        }
    }

    // Shaped like the holiday ride circuits: remember ids, count each id once.
    static final String SCRIPT = String.join("\n",
            "achievement {",
            "    syntaxVersion 0",
            "    state {",
            "        ridesCompleted = []",
            "        currentProgress = 0",
            "        repeats = 0",
            "        wideIds = []",
            "        wideHits = 0",
            "        lastFlyTime = 0L",
            "    }",
            "    activators { state.currentProgress >= 100 }",
            "    events {",
            "        on(\"RideEvent\") {",
            "            if (event.rideId in state.ridesCompleted) {",
            "                state.repeats++",
            "            } else {",
            "                state.ridesCompleted.add(event.rideId)",
            "                state.currentProgress++",
            "            }",
            "        }",
            "        on(\"WideIdEvent\") {",
            "            def ids = [event.longId, event.shortId, event.byteId, event.bigId, event.lookupId(1), event.getLongId()]",
            "            ids.each { id ->",
            "                if (id in state.wideIds) { state.wideHits++ } else { state.wideIds.add(id) }",
            "            }",
            "            if (System.currentTimeMillis() - state.lastFlyTime > 0) { state.lastFlyTime = System.currentTimeMillis() }",
            "        }",
            "    }",
            "}");

    TestPlayer player;
    JsonBackedManager manager;
    BigAlAchievable achievable;

    @Before
    public void setUp() {
        player = new TestPlayer();
        manager = new JsonBackedManager(player);
        Achievables.initialize(manager);
        MetaBuilder<AchievableMeta> metaBuilder = () -> new AchievableMeta() {
        };
        Achievables.getInstance().setAchievableMetaBuilderSupplier(() -> metaBuilder);
        achievable = (BigAlAchievable) BigalsIntegratedGroovyAchievementLanguage.interpret(SCRIPT).getAchievable();
    }

    private void ride(int rideId) {
        achievable.process(new EventAchievableTrigger(new RideEvent(player, rideId)));
    }

    private Map<String, Object> state() {
        return manager.getPlayerState(player, achievable);
    }

    @Test
    public void eventIdMatchesReloadedStateWithIn() {
        ride(23);
        ride(174);
        ride(23);
        assertEquals(2, ((Number) state().get("currentProgress")).intValue());
        assertEquals(1, ((Number) state().get("repeats")).intValue());

        manager.restart();
        // after the reload the stored ids are the same type as event.rideId
        assertEquals(Integer.class, ((List<?>) state().get("ridesCompleted")).get(0).getClass());

        ride(23);
        ride(174);
        ride(61);
        assertEquals("rides from before the restart still match with `in`", 3, ((Number) state().get("currentProgress")).intValue());
        assertEquals(3, ((Number) state().get("repeats")).intValue());
        assertEquals(3, ((List<?>) state().get("ridesCompleted")).size());

        manager.restart();
        ride(61);
        assertEquals(3, ((Number) state().get("currentProgress")).intValue());
        assertEquals(4, ((Number) state().get("repeats")).intValue());
    }

    @Test
    public void longShortAndByteEventValuesAreCanonicalBeforeAndAfterReload() {
        achievable.process(new EventAchievableTrigger(new WideIdEvent(player, 41L, (short) 7, (byte) 3, 3000000000L)));
        List<?> ids = (List<?>) state().get("wideIds");
        // longId 41 and getLongId() 41 are one entry; lookupId(1) is 42
        assertEquals(5, ids.size());
        assertEquals(Integer.class, ids.get(0).getClass());
        assertEquals(Integer.class, ids.get(1).getClass());
        assertEquals(Integer.class, ids.get(2).getClass());
        assertEquals(Long.class, ids.get(3).getClass());
        assertEquals(Integer.class, ids.get(4).getClass());
        assertEquals(1, ((Number) state().get("wideHits")).intValue());

        manager.restart();
        achievable.process(new EventAchievableTrigger(new WideIdEvent(player, 41L, (short) 7, (byte) 3, 3000000000L)));
        assertEquals(5, ((List<?>) state().get("wideIds")).size());
        assertEquals(7, ((Number) state().get("wideHits")).intValue());
        assertTrue(state().get("lastFlyTime") instanceof Long);

        manager.restart();
        assertTrue("a millisecond timestamp stays a Long after reload", state().get("lastFlyTime") instanceof Long);
    }

    @Test
    public void initialStateHasTheReloadedTypes() {
        Map<String, Object> initial = achievable.getInitialPlayerState();
        assertEquals(Integer.class, initial.get("currentProgress").getClass());
        // a `0L` literal in the state block is stored as JSON 0, so it reads back as Integer, before and after a restart
        assertEquals(Integer.class, initial.get("lastFlyTime").getClass());
    }
}
