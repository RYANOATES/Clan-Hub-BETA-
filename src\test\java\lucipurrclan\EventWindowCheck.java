package lucipurrclan;

import java.time.Instant;

public final class EventWindowCheck
{
    public static void main(String[] args)
    {
        Instant now = Instant.parse("2026-10-31T20:00:00Z");
        assertVisible(now.plusSeconds(30 * 60 + 1), now, false);
        assertVisible(now.plusSeconds(30 * 60), now, true);
        assertVisible(now, now, true);
        assertVisible(now.minusSeconds(2 * 60 * 60), now, true);
        assertVisible(now.minusSeconds(2 * 60 * 60 + 1), now, false);
        System.out.println("Event overlay window boundaries are correct.");
    }

    private static void assertVisible(Instant start, Instant now, boolean expected)
    {
        ClanEvent event = new ClanEvent();
        event.startsAt = start.toString();
        if (ClanEventOverlay.withinDisplayWindow(event, now) != expected)
            throw new AssertionError("Unexpected visibility for " + start);
    }
}
