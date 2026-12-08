package us.mcparks.achievables.groovy;

import groovy.lang.Binding;
import groovy.lang.GroovyShell;
import org.junit.Test;
import us.mcparks.achievables.testevents.FieldStyleEvent;

import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.assertEquals;

/** The view must read every property and method the same way a script reads the event itself. */
public class ScriptEventViewTest {

    private static Object eval(String expression, Object event) {
        Binding binding = new Binding();
        binding.setVariable("event", event);
        return new GroovyShell(binding).evaluate(expression);
    }

    @Test
    public void readsLikeTheRawEvent() {
        FieldStyleEvent raw = new FieldStyleEvent(true, true, 5L, "DL");
        Object view = ScriptEventView.of(raw);
        List<String> expressions = Arrays.asList(
                "event.isFlying", "event.flying", "event.isFlying()", "!event.isFlying",
                "event.showEnded", "event.isShowEnded()",
                "event.serverName", "event.getServerName()", "event.serverName.equalsIgnoreCase('dl')",
                "event.isNight()", "\"x\" + event.serverName");
        for (String expression : expressions) {
            assertEquals(expression, eval(expression, raw), eval(expression, view));
        }
    }

    @Test
    public void wholeNumbersAreCanonical() {
        FieldStyleEvent raw = new FieldStyleEvent(false, false, 5L, "DL");
        Object view = ScriptEventView.of(raw);
        assertEquals(Long.class, eval("event.until", raw).getClass());
        assertEquals(Integer.class, eval("event.until", view).getClass());
        assertEquals(true, eval("event.until in [5]", view));
        assertEquals(false, eval("event.until in [5]", raw));
    }
}
