package us.mcparks.achievables.testevents;

import us.mcparks.achievables.events.Event;

/** Shaped like MCPX's Lombok events: package-private fields, some read by scripts without a matching getter name. */
public class FieldStyleEvent implements Event {
    boolean isFlying;     // Lombok @Getter makes isFlying(); scripts read `event.isFlying`
    boolean showEnded;    // Lombok @Getter makes isShowEnded(); scripts read `event.showEnded`
    long until;           // no getter at all
    String serverName;

    public FieldStyleEvent(boolean isFlying, boolean showEnded, long until, String serverName) {
        this.isFlying = isFlying;
        this.showEnded = showEnded;
        this.until = until;
        this.serverName = serverName;
    }

    public boolean isFlying() {
        return isFlying;
    }

    public boolean isShowEnded() {
        return showEnded;
    }

    public String getServerName() {
        return serverName;
    }

    public boolean isNight() {
        return true;
    }
}
