package lucipurrclan;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.Range;

@ConfigGroup("lucipurrclan")
public interface LucipurrClanConfig extends Config
{
    @ConfigItem(keyName = "inviteCode", name = "Clan invite code", description = "Invite code for the Clan Hub Beta service. Never enter your Jagex password.", position = 0, secret = true)
    default String inviteCode() { return ""; }

    @ConfigItem(keyName = "memberToken", name = "Member token", description = "Private token issued after joining. Keep this secret.", position = 1, secret = true)
    default String memberToken() { return ""; }

    @ConfigItem(keyName = "sharePresence", name = "Share my presence", description = "Allow clan members using this plugin to see that you are online.", position = 1)
    default boolean sharePresence() { return false; }

    @ConfigItem(keyName = "shareLocation", name = "Share my location", description = "Opt in to sharing your current world and in-game location with clan members.", position = 2)
    default boolean shareLocation() { return false; }

    @ConfigItem(keyName = "invitePopups", name = "Show flashing invite alert", description = "Show a flashing banner on the game screen for new clan boss invites. Invites still appear in the panel when off.", position = 3)
    default boolean invitePopups() { return true; }

    @ConfigItem(keyName = "showPartyOverlay", name = "Show party overlay", description = "Show your current party and ready check on the game screen. Move it with Alt-drag.", position = 4)
    default boolean showPartyOverlay() { return true; }

    @ConfigItem(keyName = "showEventOverlay", name = "Show event overlay", description = "Show your current signup or clan-wide competition on the game screen. Move it with Alt-drag.", position = 5)
    default boolean showEventOverlay() { return true; }

    @ConfigItem(keyName = "showPingOverlay", name = "Show party ping overlay", description = "Show recent map pings from your party on the game screen. Move it with Alt-drag.", position = 6)
    default boolean showPingOverlay() { return true; }

    @ConfigItem(keyName = "devTestToken", name = "Development test token", description = "Token for the temporary development test player.", position = 7, secret = true)
    default String devTestToken() { return ""; }

    @ConfigItem(keyName = "autoFeed", name = "Share game events to clan feed", description = "Opt in to posting your own drops, deaths, clues, levels, and achievements to clan members.", position = 8)
    default boolean autoFeed() { return false; }

    @ConfigItem(keyName = "autoDrops", name = "Share valuable drops", description = "Post your own NPC, boss, raid, and reward drops above the value threshold.", position = 9)
    default boolean autoDrops() { return true; }

    @Range(min = 0, max = 2000000000)
    @ConfigItem(keyName = "autoDropMinValue", name = "Minimum drop value (gp)", description = "Only post an item when its estimated total value meets this amount.", position = 10)
    default int autoDropMinValue() { return 1000000; }

    @ConfigItem(keyName = "autoClues", name = "Share clue rewards", description = "Post when you open a clue reward casket while Loot Tracker is enabled.", position = 11)
    default boolean autoClues() { return true; }

    @ConfigItem(keyName = "autoDeaths", name = "Share my deaths", description = "Post when your own character dies.", position = 12)
    default boolean autoDeaths() { return true; }

    @ConfigItem(keyName = "autoLevels", name = "Share skill level-ups", description = "Post new skill levels after initial login stats have loaded.", position = 13)
    default boolean autoLevels() { return true; }

    @ConfigItem(keyName = "autoAchievements", name = "Share achievements", description = "Post your combat achievements, new collection log entries, and pets announced by the game.", position = 14)
    default boolean autoAchievements() { return true; }

    @ConfigItem(keyName = "sharePartyStats", name = "Share party combat stats", description = "Share HP, prayer and special attack with current party members while sharing presence.", position = 15)
    default boolean sharePartyStats() { return false; }

    @ConfigItem(keyName = "sharePartyEquipment", name = "Share party equipment", description = "Show worn equipment to current party members while sharing presence.", position = 16)
    default boolean sharePartyEquipment() { return false; }
}
