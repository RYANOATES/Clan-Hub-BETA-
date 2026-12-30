package lucipurrclan;

import java.util.List;

final class EventPermissions
{
    boolean canCreateEvents;
    boolean isCreator;
    List<Member> members;

    static final class Member
    {
        int id;
        String name;
        String clanRole;
        boolean canCreateEvents;
    }
}
