package lucipurrclan;

final class ClanMember
{
    private final String name;
    private String gameClanRank;
    private int gameRankOrder = Integer.MIN_VALUE;
    private java.awt.image.BufferedImage gameRankIcon;
    private final int id;
    private final String status;
    private final String clanRole;
    private final String preferredActivity, partyName;
    private final Integer world, x, y, plane;
    private final boolean gameOnline, pluginConnected;

    ClanMember(int id, String name, String status, String clanRole, String preferredActivity, String partyName, Integer world, Integer x, Integer y, Integer plane, boolean gameOnline, boolean pluginConnected)
    {
        this.id = id;
        this.name = name;
        this.status = status;
        this.clanRole = clanRole;
        this.preferredActivity = preferredActivity;
        this.partyName = partyName;
        this.world = world;
        this.x = x;
        this.y = y;
        this.plane = plane;
        this.gameOnline = gameOnline;
        this.pluginConnected = pluginConnected;
    }

    String getName() { return name; }
    void setGameClanRank(String rank) { gameClanRank = rank; }
    String getGameClanRank() { return gameClanRank; }
    void setGameRankDetails(int order, java.awt.image.BufferedImage icon) { gameRankOrder = order; gameRankIcon = icon; }
    int getGameRankOrder() { return gameRankOrder; }
    java.awt.image.BufferedImage getGameRankIcon() { return gameRankIcon; }
    int getId() { return id; }
    String getStatus() { return status; }
    String getClanRole() { return clanRole; }
    String getPreferredActivity() { return preferredActivity; }
    String getPartyName() { return partyName; }
    Integer getWorld() { return world; }
    Integer getX() { return x; }
    Integer getY() { return y; }
    Integer getPlane() { return plane; }
    boolean isGameOnline() { return gameOnline; }
    boolean isPluginConnected() { return pluginConnected; }
}
