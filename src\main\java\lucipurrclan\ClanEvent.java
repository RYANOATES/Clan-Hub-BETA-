package lucipurrclan;

import java.util.List;

final class ClanEvent
{
    int id;
    String title;
    String startsAt;
    String host;
    int capacity;
    String bossTarget;
    String competitionEndsAt;
    boolean bossEvent;
    boolean clanWide;
    boolean invited;
    int attendeeCount;
    boolean joined;
    boolean participating;
    boolean completed;
    boolean ready;
    boolean readyCheckStarted;
    boolean isHost;
    List<Attendee> attendees;

    static final class Attendee
    {
        String name;
        boolean ready;
        int killCount;
    }
}
