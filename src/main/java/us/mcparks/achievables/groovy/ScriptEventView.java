package us.mcparks.achievables.groovy;

import groovy.lang.GroovyInterceptable;
import groovy.lang.GroovyObjectSupport;
import org.codehaus.groovy.runtime.InvokerHelper;
import us.mcparks.achievables.utils.CanonicalNumbers;

/**
 * What an achievement script sees as {@code event}: every property read and method call goes to
 * the real event, and whole-number results ({@code long}, {@code short}, {@code byte}) come back as
 * the canonical type ({@link CanonicalNumbers#canonicalize}), the same type that state values have
 * after a save and load. Only the value returned at the top level is converted; objects the event
 * returns (e.g. an attraction) are passed through unchanged.
 */
public final class ScriptEventView extends GroovyObjectSupport implements GroovyInterceptable {
    private final Object event;

    private ScriptEventView(Object event) {
        this.event = event;
    }

    /**
     * Wraps an event for a script; {@code null} stays {@code null}.
     */
    public static Object of(Object event) {
        if (event == null || event instanceof ScriptEventView) {
            return event;
        }
        return new ScriptEventView(event);
    }

    /**
     * The real event behind this view (for Java callers; a script's {@code event.unwrap()} goes to the event).
     */
    public Object unwrap() {
        return event;
    }

    @Override
    public Object getProperty(String propertyName) {
        return CanonicalNumbers.canonicalize(InvokerHelper.getProperty(event, propertyName));
    }

    @Override
    public void setProperty(String propertyName, Object newValue) {
        InvokerHelper.setProperty(event, propertyName, newValue);
    }

    @Override
    public Object invokeMethod(String name, Object args) {
        return CanonicalNumbers.canonicalize(InvokerHelper.invokeMethod(event, name, args));
    }

    @Override
    public String toString() {
        return event.toString();
    }
}
