package lucipurrclan;

import java.util.List;

final class ClanAdminSettings
{
    long dropThreshold;
    boolean autoDrops;
    boolean autoClues;
    boolean autoDeaths;
    boolean autoLevels;
    boolean autoAchievements;
    int inviteExpiryMinutes;
    int maxEventCapacity;
    int eventHorizonDays;
    boolean defaultProfilePublic;
    boolean defaultLocationSharing;
    boolean feedModeration;
    boolean canManage;
    List<Member> members;
    List<AuditEntry> audit;
    static final class AuditEntry
    {
        String actor;
        String action;
        String details;
        String createdAt;
    }

    static final class Member
    {
        int id;
        String name;
        String clanRole;
    }
}
