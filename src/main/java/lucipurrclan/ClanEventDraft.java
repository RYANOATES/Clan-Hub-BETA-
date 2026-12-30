package lucipurrclan;

final class ClanEventDraft
{
    final String title;
    final String startsAt;
    final int capacity;
    final String bossTarget;
    final int competitionDays;
    final String accessMode;

    ClanEventDraft(String title, String startsAt, int capacity, String bossTarget, int competitionDays, String accessMode)
    {
        this.title = title;
        this.startsAt = startsAt;
        this.capacity = capacity;
        this.bossTarget = bossTarget;
        this.competitionDays = competitionDays;
        this.accessMode = accessMode;
    }
}
