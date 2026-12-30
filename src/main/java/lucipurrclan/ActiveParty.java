package lucipurrclan;

import java.util.List;

final class ActiveParty
{
    int id;
    int ownerId;
    int myMemberId;
    String name;
    String joinCode;
    Integer rallyWorld;
    Integer rallyX;
    Integer rallyY;
    Integer rallyPlane;
    boolean isOwner;
    String myRole;
    boolean readyCheckStarted;
    boolean myReady;
    List<Member> members;
    List<Ping> pings;

    static final class Ping
    {
        long id;
        String sender;
        int world, x, y, plane, age;
    }

    static final class LiveState
    {
        int age;
        int[] stats;
        java.util.Map<String, String> equipment;
        java.util.Map<String, Integer> equipmentIds;
    }

    static final class Member
    {
        int id;
        String name;
        String role;
        boolean ready;
        LiveState live;
        long receivedAt = System.nanoTime();
        boolean fresh() { return live != null && System.nanoTime() - receivedAt < (15L - live.age) * 1_000_000_000L; }
        Integer world;
        Integer x;
        Integer y;
        Integer plane;
    }
}
