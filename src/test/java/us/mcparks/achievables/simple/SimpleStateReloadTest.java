package us.mcparks.achievables.simple;

import org.junit.Test;
import us.mcparks.achievables.Achievables;
import us.mcparks.achievables.groovy.StateReloadMembershipTest;
import us.mcparks.achievables.triggers.EventAchievableTrigger;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

import static org.junit.Assert.assertEquals;

/** The older string-script achievables (daily challenges, AchievableFactory) get the same event view. */
public class SimpleStateReloadTest {

    @Test
    public void parkStyleMembershipSurvivesReload() {
        StateReloadMembershipTest.TestPlayer player = new StateReloadMembershipTest.TestPlayer();
        StateReloadMembershipTest.JsonBackedManager manager = new StateReloadMembershipTest.JsonBackedManager(player);
        Achievables.initialize(manager);

        Map<String, Object> initial = new HashMap<>();
        initial.put("ids", new ArrayList<>());
        initial.put("currentProgress", 0);
        SimpleStateAchievable achievable = new SimpleStateAchievable(initial, new HashMap<>(),
                "{ state.currentProgress >= 100 }",
                EventScript.of(StateReloadMembershipTest.WideIdEvent.class,
                        "{ if (!state.ids.contains(event.longId)) { state.ids.add(event.longId); state.currentProgress++ } }"));

        EventAchievableTrigger trigger = new EventAchievableTrigger(
                new StateReloadMembershipTest.WideIdEvent(player, 41L, (short) 1, (byte) 1, 1L));
        achievable.process(trigger);
        achievable.process(trigger);
        manager.restart();
        achievable.process(trigger);

        assertEquals(1, ((Number) manager.getPlayerState(player, achievable).get("currentProgress")).intValue());
        assertEquals(Integer.class, ((java.util.List<?>) manager.getPlayerState(player, achievable).get("ids")).get(0).getClass());
    }
}
