package lucipurrclan;

import com.google.inject.Provides;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import java.awt.image.BufferedImage;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Rectangle;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.HashSet;
import java.util.Set;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import javax.inject.Inject;
import javax.swing.SwingUtilities;
import net.runelite.api.Client;
import net.runelite.api.ChatMessageType;
import net.runelite.api.GameState;
import net.runelite.api.Skill;
import net.runelite.api.events.ActorDeath;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.MenuOpened;
import net.runelite.api.events.StatChanged;
import net.runelite.api.Player;
import net.runelite.api.MenuAction;
import net.runelite.api.widgets.Widget;
import net.runelite.api.coords.WorldPoint;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.input.MouseManager;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.events.NpcLootReceived;
import net.runelite.client.game.ItemManager;
import net.runelite.client.game.ItemStack;
import net.runelite.client.plugins.loottracker.LootReceived;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.ClientToolbar;
import net.runelite.client.ui.NavigationButton;
import net.runelite.client.ui.overlay.OverlayManager;
import net.runelite.client.ui.overlay.worldmap.WorldMapPoint;
import net.runelite.client.ui.overlay.worldmap.WorldMapPointManager;
import net.runelite.client.util.ImageUtil;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

@PluginDescriptor(
    name = "Clan Hub Beta",
    description = "A clan hub for member presence, location sharing, parties, events, and activity.",
    tags = {"clan", "party", "group", "community"})
public class LucipurrClanPlugin extends Plugin
{
    private static final String API = "https://springgreen-dolphin-463860.hostingersite.com";
    @Inject private Client client;
    @Inject private ClientToolbar toolbar;
    @Inject private LucipurrClanConfig config;
    @Inject private ConfigManager configManager;
    @Inject private Gson gson;
    @Inject private OkHttpClient okHttpClient;
    @Inject private ClientThread clientThread;
    @Inject private OverlayManager overlayManager;
    @Inject private ClanInviteOverlay inviteOverlay;
    @Inject private ClanEventOverlay eventOverlay;
    @Inject private ClanPartyOverlay partyOverlay;
    @Inject private ClanPingOverlay pingOverlay;
    @Inject private MouseManager mouseManager;
    @Inject private WorldMapPointManager worldMapPointManager;
    @Inject private ItemManager itemManager;
    @Inject private net.runelite.client.game.ChatIconManager chatIconManager;

    private static final class RankInfo
    {
        final String title;
        final int order;
        final BufferedImage icon;
        RankInfo(String title, int order, BufferedImage icon) { this.title = title; this.order = order; this.icon = icon; }
    }
    private final List<WorldMapPoint> memberMapPoints = new ArrayList<>();
    private WorldMapPoint rallyMapPoint;
    private final Map<Long, WorldMapPoint> pingMapPoints = new HashMap<>();
    private final Map<Long, Long> pingExpires = new HashMap<>();
    private final Set<Long> seenPings = new HashSet<>();
    private int pingPartyId;
    private volatile ActiveParty currentParty;
    private volatile ClanAdminSettings clanSettings;
    private EventPermissions cachedPermissions;
    private String settingsToken;
    private String settingsRole;
    private long settingsExpiry;
    private volatile int placingRallyPartyId;
    private BufferedImage memberMapIcon;
    private ExecutorService io;
    private ScheduledExecutorService retryScheduler;
    private volatile String token;
    private volatile String tokenPlayer;
    private volatile boolean tokenVerified;
    private volatile String devTestToken;
    private volatile boolean devTestEnabled;
    private int ticks;
    private volatile boolean refreshRequested;
    private final java.util.concurrent.atomic.AtomicBoolean syncInFlight = new java.util.concurrent.atomic.AtomicBoolean();
    private int lastInviteId = -1;
    private final Map<Skill, Integer> seenLevels = new EnumMap<>(Skill.class);
    private volatile List<ClanEvent> bossEvents = new ArrayList<>();
    private final Map<String, Long> recentAutomaticPosts = new HashMap<>();

    private volatile LucipurrClanPanel panel;
    private NavigationButton navigation;
    private volatile boolean running;
    private volatile boolean loggedOut;

    @Provides
    LucipurrClanConfig provideConfig(ConfigManager configManager)
    {
        return configManager.getConfig(LucipurrClanConfig.class);
    }

    @Override
    protected void startUp()
    {
        running = true;
        loggedOut = "true".equals(configManager.getConfiguration("lucipurrclan", "serviceLoggedOut"));
        io = Executors.newSingleThreadExecutor(r -> { Thread t = new Thread(r, "lucipurr-api"); t.setDaemon(true); return t; });
        retryScheduler = Executors.newSingleThreadScheduledExecutor(r -> { Thread t = new Thread(r, "lucipurr-api-retry"); t.setDaemon(true); return t; });
        token = config.memberToken();
        tokenPlayer = null;
        tokenVerified = false;
        devTestToken = config.devTestToken();
        devTestEnabled = false;
        lastInviteId = -1;
        seenLevels.clear();
        recentAutomaticPosts.clear();
        memberMapIcon = createMemberMapIcon();
        syncOverlayVisibility();
        mouseManager.registerMouseListener(eventOverlay);
        mouseManager.registerMouseListener(partyOverlay);
        SwingUtilities.invokeLater(() -> {
            if (!running) return;
            panel = new LucipurrClanPanel(this::openSettings, this::createParty, this::joinParty, this::leaveParty, this::joinPartyCode, this::startPartyReadyCheck, this::setPartyReady, this::setPartyRole, this::removePartyMember, this::showPartyMemberOnMap, this::showRallyOnMap, this::beginRallyPick, this::clearRallyPoint, this::postActivity, this::createInvite, this::respondInvite, config::invitePopups,
                invite -> inviteOverlay.show(invite.host, invite.boss, invite.note, true), this::enableDevTestPlayer,
                this::createEvent, this::updateEventMembership, this::updateEventReady, this::startReadyCheck, this::cancelEvent, this::setEventPermission, this::openProfile, this::saveProfile, this::saveClanSettings, this::setClanRole);
            panel.setGearIcons((id, label) -> itemManager.getImage(id).addTo(label));
            panel.setAccountActions(this::toggleServiceLogin, this::setPresenceSharing);
            panel.setLoggedOut(loggedOut);
            BufferedImage crest = ImageUtil.loadImageResource(getClass(), "/lucipurrclan/lucipurr-crest.png");
            BufferedImage icon = ImageUtil.resizeImage(crest, 32, 32);
            navigation = NavigationButton.builder()
                .tooltip("Clan Hub Beta")
                .icon(icon)
                .priority(8)
                .panel(panel)
                .build();
            toolbar.addNavigation(navigation);
            toolbar.openPanel(navigation);
            refreshPanel();
        });
    }

    private void openSettings()
    {
        clientThread.invoke(() -> client.addChatMessage(net.runelite.api.ChatMessageType.GAMEMESSAGE, "Clan Hub Beta",
            "Open the RuneLite settings tab, then select the Clan Hub Beta plugin to edit its settings.", null));
    }

    private void setPresenceSharing(boolean share)
    {
        if (!share) configManager.setConfiguration("lucipurrclan", "shareLocation", false);
        configManager.setConfiguration("lucipurrclan", "sharePresence", share);
        refreshRequested = true;
    }

    private void toggleServiceLogin()
    {
        loggedOut = !loggedOut;
        configManager.setConfiguration("lucipurrclan", "serviceLoggedOut", loggedOut);
        if (panel != null) panel.setLoggedOut(loggedOut);
        if (loggedOut)
        {
            currentParty = null;
            partyOverlay.clear(); eventOverlay.clear(); inviteOverlay.clear();
            clientThread.invoke(() -> { clearMemberMapPoints(); clearRallyMapPoint(); clearPings(); });
            if (token != null && !token.isEmpty()) io.submit(() -> { try { request("DELETE", "/v1/presence", null); } catch (Exception ignored) { } });
        }
        else refreshRequested = true;
        refreshPanel();
    }

    private void showPartyMemberOnMap(ActiveParty.Member member)
    {
        if (member.x == null || member.y == null) return;
        WorldPoint target = new WorldPoint(member.x, member.y, member.plane == null ? 0 : member.plane);
        clientThread.invoke(() -> {
            if (client.getWorldMap() == null) return;
            client.getWorldMap().setWorldMapPositionTarget(target);
            if (client.getWidget(net.runelite.api.gameval.InterfaceID.Worldmap.MAP_CONTAINER) == null)
            {
                for (Widget root : client.getWidgetRoots())
                    if (openWorldMapButton(root)) break;
                clientThread.invokeLater(() -> client.getWorldMap().setWorldMapPositionTarget(target));
            }
        });
    }

    private void showRallyOnMap(ActiveParty party)
    {
        if (party.rallyX == null || party.rallyY == null) return;
        ActiveParty.Member target = new ActiveParty.Member();
        target.x = party.rallyX; target.y = party.rallyY; target.plane = party.rallyPlane;
        showPartyMemberOnMap(target);
    }

    private void beginRallyPick(int partyId)
    {
        placingRallyPartyId = partyId;
        clientThread.invoke(() -> {
            if (client.getWidget(net.runelite.api.gameval.InterfaceID.Worldmap.MAP_CONTAINER) == null)
                for (Widget root : client.getWidgetRoots()) if (openWorldMapButton(root)) break;
        });
        SwingUtilities.invokeLater(() -> { if (panel != null) panel.setFeedback("Right click the destination on the world map"); });
    }

    @Subscribe public void onMenuOpened(MenuOpened event)
    {
        ActiveParty party = currentParty;
        if (party == null) return;
        Widget map = client.getWidget(net.runelite.api.gameval.InterfaceID.Worldmap.MAP_CONTAINER);
        if (map == null || map.isHidden() || client.getWorldMap() == null) return;
        net.runelite.api.Point mouse = client.getMouseCanvasPosition();
        Rectangle bounds = map.getBounds();
        if (!bounds.contains(mouse.getX(), mouse.getY())) return;
        float zoom = client.getWorldMap().getWorldMapZoom();
        net.runelite.api.Point center = client.getWorldMap().getWorldMapPosition();
        if (zoom <= 0 || center == null) return;
        int widthTiles = (int)Math.ceil(bounds.getWidth() / zoom);
        int heightTiles = (int)Math.ceil(bounds.getHeight() / zoom);
        int x = center.getX() - widthTiles / 2 + (int)Math.floor((mouse.getX() - bounds.x - zoom + Math.ceil(zoom / 2)) / zoom);
        int y = center.getY() - heightTiles / 2 - 1 + (int)Math.floor((bounds.height - (mouse.getY() - bounds.y) + zoom - Math.ceil(zoom / 2)) / zoom);
        if (client.getWorldMap().getWorldMapData() == null || !client.getWorldMap().getWorldMapData().surfaceContainsPosition(x, y)) return;
        client.createMenuEntry(-1).setOption("Ping party here").setType(MenuAction.RUNELITE).onClick(entry -> sendPartyPing(party.id, x, y));
        if (placingRallyPartyId == party.id && (party.isOwner || "admin".equals(party.myRole)))
            client.createMenuEntry(-1).setOption("Set party rally here").setType(MenuAction.RUNELITE).onClick(entry -> setRallyPoint(party.id, x, y));
        event.setMenuEntries(client.getMenuEntries());
    }

    private void sendPartyPing(int partyId, int x, int y)
    {
        int world = client.getWorld();
        io.submit(() -> { try {
            JsonObject input = new JsonObject(); input.addProperty("world", world); input.addProperty("x", x); input.addProperty("y", y); input.addProperty("plane", 0);
            request("POST", "/v1/parties/" + partyId + "/pings", input);
            actionDone("Party ping sent");
        } catch (Exception ex) { showActionError(ex.getMessage()); } });
    }

    private void setRallyPoint(int partyId, int x, int y)
    {
        placingRallyPartyId = 0;
        int world = client.getWorld();
        io.submit(() -> { try { JsonObject input = new JsonObject(); input.addProperty("world", world); input.addProperty("x", x); input.addProperty("y", y); input.addProperty("plane", 0); request("PUT", "/v1/parties/" + partyId + "/rally", input); actionDone("Party rally point set"); } catch (Exception ex) { showActionError(ex.getMessage()); } });
    }

    private void clearRallyPoint(int partyId)
    {
        placingRallyPartyId = 0;
        io.submit(() -> { try { request("DELETE", "/v1/parties/" + partyId + "/rally", null); actionDone("Party rally point cleared"); } catch (Exception ex) { showActionError(ex.getMessage()); } });
    }

    private boolean openWorldMapButton(Widget widget)
    {
        if (widget == null || widget.isHidden()) return false;
        String[] actions = widget.getActions();
        if (actions != null)
            for (int i = 0; i < actions.length; i++)
                if (actions[i] != null && actions[i].toLowerCase(java.util.Locale.ROOT).contains("world map"))
                {
                    client.menuAction(widget.getIndex(), widget.getId(), MenuAction.CC_OP, i + 1, -1, actions[i], "");
                    return true;
                }
        Widget[] children = widget.getChildren();
        if (children != null)
            for (Widget child : children)
                if (openWorldMapButton(child)) return true;
        return false;
    }

    @Override
    protected void shutDown()
    {
        running = false;
        placingRallyPartyId = 0;
        currentParty = null;
        clanSettings = null;
        overlayManager.remove(inviteOverlay);
        overlayManager.remove(eventOverlay);
        overlayManager.remove(partyOverlay);
        overlayManager.remove(pingOverlay);
        clearPings();
        mouseManager.unregisterMouseListener(eventOverlay);
        mouseManager.unregisterMouseListener(partyOverlay);
        eventOverlay.clear();
        partyOverlay.clear();
        inviteOverlay.clear();
        clearMemberMapPoints();
        clearRallyMapPoint();
        if (token != null && !token.isEmpty()) io.submit(() -> { try { request("DELETE", "/v1/presence", null); } catch (Exception ignored) { } });
        io.shutdown();
        if (retryScheduler != null) retryScheduler.shutdownNow();
        SwingUtilities.invokeLater(() -> {
            if (navigation != null) toolbar.removeNavigation(navigation);
            navigation = null;
            panel = null;
        });
    }

    @Subscribe
    public void onGameStateChanged(GameStateChanged event)
    {
        boolean wasVerified = tokenVerified;
        String previousToken = token;
        // RuneLite briefly reports LOADING (and sometimes HOPPING) while entering a new scene.
        // Keep the last party/event snapshot through those transitions so overlays do not blink out.
        boolean sessionEnded = event.getGameState() == GameState.LOGIN_SCREEN
            || event.getGameState() == GameState.CONNECTION_LOST;
        if (sessionEnded)
        {
            tokenVerified = false;
            tokenPlayer = null;
            seenLevels.clear();
            recentAutomaticPosts.clear();
            clearMemberMapPoints();
            partyOverlay.clear();
            eventOverlay.clear();
            currentParty = null;
            placingRallyPartyId = 0;
            clearRallyMapPoint();
            clearPings();
        }
        if (sessionEnded && wasVerified && previousToken != null && !previousToken.isEmpty())
            io.submit(() -> { try { request("DELETE", "/v1/presence", null, previousToken); } catch (Exception ignored) { } });
        refreshPanel();
    }

    @Subscribe public void onConfigChanged(ConfigChanged event)
    {
        if (!"lucipurrclan".equals(event.getGroup())) return;
        if ("memberToken".equals(event.getKey())) { token = config.memberToken(); tokenVerified = false; refreshRequested = true; }
        if ("invitePopups".equals(event.getKey()) && !config.invitePopups()) inviteOverlay.clear();
        if ("invitePopups".equals(event.getKey()) || "showPartyOverlay".equals(event.getKey())
            || "showEventOverlay".equals(event.getKey()) || "showPingOverlay".equals(event.getKey())) syncOverlayVisibility();
        if ("sharePresence".equals(event.getKey()) && !config.sharePresence() && token != null && !token.isEmpty())
            io.submit(() -> { try { request("DELETE", "/v1/presence", null); } catch (Exception ignored) { } });
        refreshPanel();
    }

    private void syncOverlayVisibility()
    {
        setOverlayVisible(inviteOverlay, config.invitePopups());
        setOverlayVisible(partyOverlay, config.showPartyOverlay());
        setOverlayVisible(eventOverlay, config.showEventOverlay());
        setOverlayVisible(pingOverlay, config.showPingOverlay());
    }

    private void setOverlayVisible(net.runelite.client.ui.overlay.Overlay overlay, boolean visible)
    {
        overlayManager.remove(overlay);
        if (visible) overlayManager.add(overlay);
    }

    @Subscribe public void onGameTick(GameTick event)
    {
        if (!running || loggedOut || client.getGameState() != GameState.LOGGED_IN) return;
        ++ticks;
        boolean fullSync = refreshRequested || ticks % 25 == 0;
        boolean partySync = !fullSync && currentParty != null && tokenVerified && ticks % 5 == 0;
        if ((!fullSync && !partySync) || !syncInFlight.compareAndSet(false, true)) return;
        if (partySync) {
            Player local = client.getLocalPlayer();
            ActiveParty party = currentParty;
            if (party == null || local == null || local.getName() == null || !normalizeName(local.getName()).equals(tokenPlayer)) {
                refreshRequested = true;
                syncInFlight.set(false);
                return;
            }
            String credential = token;
            try {
                JsonObject snapshot = partySnapshot(party.id);
                io.submit(() -> { try { syncPartyOnly(snapshot, credential); } finally { syncInFlight.set(false); } });
            } catch (RuntimeException ex) { syncInFlight.set(false); throw ex; }
            return;
        }
        refreshRequested = false;
        Player player = client.getLocalPlayer();
        if (player == null || player.getName() == null) { syncInFlight.set(false); return; }
        String name = player.getName();
        String code = config.inviteCode();
        boolean presence = config.sharePresence();
        WorldPoint point = presence && config.shareLocation() ? player.getWorldLocation() : null;
        int world = point == null ? 0 : client.getWorld();
        Map<String, String> clanNames = new HashMap<>();
        Map<String, Integer> clanOnline = new HashMap<>();
        Map<String, RankInfo> clanRanks = new HashMap<>();
        net.runelite.api.clan.ClanSettings clan = client.getClanSettings();
        if (clan != null && clan.getMembers() != null)
            for (net.runelite.api.clan.ClanMember member : clan.getMembers())
                if (member.getName() != null) {
                    String key = normalizeName(member.getName());
                    clanNames.put(key, member.getName());
                    net.runelite.api.clan.ClanTitle title = member.getRank() == null ? null : clan.titleForRank(member.getRank());
                    if (title != null) clanRanks.put(key, new RankInfo(title.getName(), member.getRank().getRank(), chatIconManager.getRankImage(title)));
                }
        net.runelite.api.clan.ClanChannel channel = client.getClanChannel();
        if (channel != null && channel.getMembers() != null)
            for (net.runelite.api.clan.ClanChannelMember member : channel.getMembers())
                if (member.getName() != null) clanOnline.put(normalizeName(member.getName()), member.getWorld());
        io.submit(() -> { try { sync(name, code, presence, point, world, clanNames, clanOnline, clanRanks); } finally { syncInFlight.set(false); } });
    }

    private JsonObject partySnapshot(int partyId)
    {
        JsonObject state = new JsonObject();
        state.addProperty("partyId", partyId);
        if (!config.sharePresence()) return state;
        if (config.sharePartyStats()) {
            net.runelite.api.Skill hp = net.runelite.api.Skill.HITPOINTS;
            net.runelite.api.Skill prayer = net.runelite.api.Skill.PRAYER;
            state.add("stats", gson.toJsonTree(new int[]{client.getBoostedSkillLevel(hp), client.getRealSkillLevel(hp),
                client.getBoostedSkillLevel(prayer), client.getRealSkillLevel(prayer),
                client.getVarpValue(net.runelite.api.VarPlayer.SPECIAL_ATTACK_PERCENT) / 10}));
        }
        if (config.sharePartyEquipment()) {
            net.runelite.api.ItemContainer worn = client.getItemContainer(net.runelite.api.InventoryID.EQUIPMENT);
            if (worn != null) {
                JsonObject gear = new JsonObject();
                JsonObject ids = new JsonObject();
                for (net.runelite.api.EquipmentInventorySlot slot : net.runelite.api.EquipmentInventorySlot.values()) {
                    net.runelite.api.Item item = worn.getItem(slot.getSlotIdx());
                    if (item != null && item.getId() > 0) {
                        gear.addProperty(slot.name(), client.getItemDefinition(item.getId()).getName());
                        ids.addProperty(slot.name(), item.getId());
                    }
                }
                state.add("equipment", gear);
                state.add("equipmentIds", ids);
            }
        }
        return state;
    }

    private void syncPartyOnly(JsonObject snapshot, String credential)
    {
        if (!running || loggedOut || !tokenVerified) return;
        try {
            if (credential == null || !credential.equals(token)) return;
            JsonObject result = request("PUT", "/v1/parties/state", snapshot, credential);
            List<ClanParty> parties = new ArrayList<>();
            result.getAsJsonArray("parties").forEach(entry -> parties.add(gson.fromJson(entry, ClanParty.class)));
            com.google.gson.JsonElement activeJson = result.get("activeParty");
            ActiveParty active = activeJson != null && activeJson.isJsonObject() ? gson.fromJson(activeJson, ActiveParty.class) : null;
            if (!running || loggedOut || !tokenVerified) return;
            currentParty = active;
            clientThread.invoke(() -> { if (running && !loggedOut) { replaceRallyMapPoint(active); updatePings(active); } });
            partyOverlay.update(active, this::setPartyReady);
            SwingUtilities.invokeLater(() -> { if (panel != null && !loggedOut && tokenVerified) panel.setParties(parties, active); });
        } catch (Exception ignored) { /* The next poll retries; keep the last working party view. */ }
    }

    private static String normalizeName(String name)
    {
        return name.replace('\u00a0', ' ').trim().replaceAll(" +", " ").toLowerCase(Locale.ROOT);
    }

    @Subscribe public void onNpcLootReceived(NpcLootReceived event)
    {
        recordBossKills(event.getNpc().getName());
        if (!canAutoPost() || !config.autoDrops() || !clanSettings.autoDrops) return;
        postValuableLoot(event.getNpc().getName(), event.getItems());
    }

    private void recordBossKills(String source)
    {
        if (source == null || !canAutoPost()) return;
        String target = source.trim();
        for (ClanEvent event : bossEvents) {
            if (event.participating && event.bossEvent && event.bossTarget != null
                && bossNamesMatch(event.bossTarget, target)) {
                io.submit(() -> {
                    try {
                        JsonObject input = new JsonObject();
                        input.addProperty("boss", target);
                        request("POST", "/v1/events/" + event.id + "/kills", input);
                    }
                    catch (Exception ignored) { }
                });
            }
        }
    }

    private static boolean bossNamesMatch(String target, String npc)
    {
        String a = target.toLowerCase(Locale.ROOT).replaceFirst("^the ", "").trim();
        String b = npc.toLowerCase(Locale.ROOT).replaceFirst("^the ", "").trim();
        if (a.equals(b)) return true;
        if (a.equals("the corrupted gauntlet") && b.equals("corrupted hunllef")) return true;
        if (a.equals("the gauntlet") && b.equals("crystalline hunllef")) return true;
        if (a.equals("the great olm") && b.equals("great olm")) return true;
        if (a.equals("nightmare") && b.equals("the nightmare")) return true;
        return false;
    }

    @Subscribe public void onLootReceived(LootReceived event)
    {
        if (!canAutoPost() || event.getType() != net.runelite.http.api.loottracker.LootRecordType.EVENT) return;
        String source = event.getName();
        if (source == null) return;
        String lower = source.toLowerCase(java.util.Locale.ROOT);
        if (config.autoClues() && clanSettings.autoClues && (lower.contains("clue scroll") || lower.contains("clue casket")))
            postAutomaticActivity("clue", "Opened " + source + " reward", "clue:" + source, 5000);
        if (config.autoDrops() && clanSettings.autoDrops) postValuableLoot(source, event.getItems());
    }

    @Subscribe public void onActorDeath(ActorDeath event)
    {
        if (canAutoPost() && config.autoDeaths() && clanSettings.autoDeaths && event.getActor() == client.getLocalPlayer())
            postAutomaticActivity("death", "Died", "death", 10000);
    }

    @Subscribe public void onStatChanged(StatChanged event)
    {
        if (client.getGameState() != GameState.LOGGED_IN || event.getSkill() == Skill.OVERALL) return;
        Integer previous = seenLevels.put(event.getSkill(), event.getLevel());
        if (canAutoPost() && config.autoLevels() && clanSettings.autoLevels && previous != null && previous > 0 && event.getLevel() > previous)
            postAutomaticActivity("level", "Reached level " + event.getLevel() + " " + event.getSkill().getName(), "level:" + event.getSkill() + ":" + event.getLevel(), 30000);
    }

    @Subscribe public void onChatMessage(ChatMessage event)
    {
        if (!canAutoPost() || (event.getType() != ChatMessageType.GAMEMESSAGE && event.getType() != ChatMessageType.SPAM)) return;
        AutoFeedMessageParser.Post post = AutoFeedMessageParser.parse(event.getMessage());
        if (post == null || ("clue".equals(post.kind) ? !config.autoClues() || !clanSettings.autoClues : !config.autoAchievements() || !clanSettings.autoAchievements)) return;
        postAutomaticActivity(post.kind, post.message, post.kind + ":" + post.message, 10000);
    }

    private boolean canAutoPost()
    {
        return running && !loggedOut && tokenVerified && config.autoFeed() && client.getGameState() == GameState.LOGGED_IN && client.getLocalPlayer() != null
            && token != null && !token.isEmpty() && clanSettings != null;
    }

    private void postValuableLoot(String source, Collection<ItemStack> items)
    {
        if (source == null || items == null) return;
        for (ItemStack stack : items)
        {
            int quantity = stack.getQuantity();
            if (quantity <= 0) continue;
            int itemId = itemManager.canonicalize(stack.getId());
            long price = itemManager.getItemPrice(itemId);
            long value = price > Long.MAX_VALUE / quantity ? Long.MAX_VALUE : price * quantity;
            if (price <= 0 || value < Math.max(config.autoDropMinValue(), clanSettings.dropThreshold)) continue;
            String itemName = itemManager.getItemComposition(itemId).getName();
            String message = "Received " + quantity + " × " + itemName + " from " + source + " (about " + String.format(java.util.Locale.UK, "%,d", value) + " gp)";
            postAutomaticActivity("drop", message, "drop:" + source + ":" + itemId + ":" + quantity, 5000, itemId, itemName, source, quantity, value);
        }
    }

    private void postAutomaticActivity(String kind, String message, String key, long cooldownMillis)
    {
        postAutomaticActivity(kind, message, key, cooldownMillis, null, null, null, null, null);
    }

    private void postAutomaticActivity(String kind, String message, String key, long cooldownMillis, Integer itemId, String itemName, String source, Integer quantity, Long valueGp)
    {
        long now = System.currentTimeMillis();
        Long previous = recentAutomaticPosts.get(key);
        if (previous != null && now - previous < cooldownMillis) return;
        recentAutomaticPosts.put(key, now);
        if (recentAutomaticPosts.size() > 128) recentAutomaticPosts.entrySet().removeIf(entry -> now - entry.getValue() > 30000);
        String safeMessage = message.length() > 180 ? message.substring(0, 180) : message;
        io.submit(() -> {
            try
            {
                if (!running || !config.autoFeed() || token == null || token.isEmpty()) return;
                JsonObject input = new JsonObject();
                input.addProperty("kind", kind);
                input.addProperty("message", safeMessage);
                input.addProperty("automatic", true);
                if (valueGp != null)
                {
                    input.addProperty("itemId", itemId);
                    input.addProperty("itemName", itemName.length() > 80 ? itemName.substring(0, 80) : itemName);
                    input.addProperty("source", source.length() > 80 ? source.substring(0, 80) : source);
                    input.addProperty("quantity", quantity);
                    input.addProperty("valueGp", valueGp);
                }
                request("POST", "/v1/activity", input);
                refreshRequested = true;
            }
            catch (Exception ex) { showActionError("Automatic clan update failed: " + ex.getMessage()); }
        });
    }

    private void sync(String name, String code, boolean presence, WorldPoint point, int world, Map<String, String> clanNames, Map<String, Integer> clanOnline, Map<String, RankInfo> clanRanks)
    {
        if (!running || loggedOut || code == null || code.isEmpty()) return;
        try
        {
            String playerKey = normalizeName(name);
            String configKey = "memberToken_" + java.util.Base64.getUrlEncoder().withoutPadding().encodeToString(playerKey.getBytes(StandardCharsets.UTF_8));
            if (!playerKey.equals(tokenPlayer)) {
                tokenPlayer = playerKey;
                tokenVerified = false;
                String saved = configManager.getConfiguration("lucipurrclan", configKey);
                token = saved == null || saved.isEmpty() ? config.memberToken() : saved;
            }
            ClanProfile myProfile = null;
            if (!tokenVerified && token != null && !token.isEmpty()) {
                myProfile = gson.fromJson(request("GET", "/v1/me", null, token), ClanProfile.class);
                if (myProfile == null || myProfile.name == null || !playerKey.equals(normalizeName(myProfile.name))) {
                    token = null;
                    myProfile = null;
                }
            }
            if (token == null || token.isEmpty())
            {
                JsonObject input = new JsonObject(); input.addProperty("name", name); input.addProperty("inviteCode", code);
                try { token = request("POST", "/v1/register", input, null).get("token").getAsString(); }
                catch (Exception ex) {
                    if (ex.getMessage() != null && ex.getMessage().contains("already registered")) throw new Exception("This player already has an account. Enter their member token in plugin settings.");
                    throw ex;
                }
                myProfile = gson.fromJson(request("GET", "/v1/me", null, token), ClanProfile.class);
            }
            if (!tokenVerified) {
                if (myProfile == null || myProfile.name == null || !playerKey.equals(normalizeName(myProfile.name))) throw new Exception("Member token does not match the logged-in player");
                if (!playerKey.equals(tokenPlayer) || loggedOut || !running) return;
                configManager.setConfiguration("lucipurrclan", configKey, token);
                tokenVerified = true;
            }
            if (devTestEnabled) syncDevTestPlayer(code);
            if (presence)
            {
                JsonObject input = new JsonObject(); input.addProperty("shareLocation", point != null);
                if (point != null) { input.addProperty("world", world); input.addProperty("x", point.getX()); input.addProperty("y", point.getY()); input.addProperty("plane", point.getPlane()); }
                request("PUT", "/v1/presence", input);
            }
            else request("DELETE", "/v1/presence", null);
            if (myProfile == null) myProfile = gson.fromJson(request("GET", "/v1/me", null), ClanProfile.class);
            if (clanSettings == null || !java.util.Objects.equals(settingsToken, token)
                || !java.util.Objects.equals(settingsRole, myProfile.clanRole) || System.nanoTime() - settingsExpiry >= 0) {
                ClanAdminSettings updated = gson.fromJson(request("GET", "/v1/clan-settings", null), ClanAdminSettings.class);
                cachedPermissions = gson.fromJson(request("GET", "/v1/event-permissions", null), EventPermissions.class);
                clanSettings = updated;
                settingsToken = token;
                settingsRole = myProfile.clanRole;
                settingsExpiry = System.nanoTime() + java.util.concurrent.TimeUnit.MINUTES.toNanos(1);
            }
            ClanAdminSettings settings = clanSettings;
            JsonObject roster = request("GET", "/v1/members", null);
            List<ClanMember> members = new ArrayList<>();
            Set<String> seenNames = new HashSet<>();
            List<WorldMapPoint> mapPoints = new ArrayList<>();
            roster.getAsJsonArray("members").forEach(entry -> {
                JsonObject item = entry.getAsJsonObject();
                boolean hasLocation = !item.get("world").isJsonNull() && !item.get("x").isJsonNull() && !item.get("y").isJsonNull();
                String memberName = item.get("name").getAsString();
                String memberKey = normalizeName(memberName);
                if (!clanNames.isEmpty() && !clanNames.containsKey(memberKey) && !memberKey.equals(normalizeName(name))) return;
                seenNames.add(memberKey);
                boolean pluginConnected = item.has("pluginConnected") && item.get("pluginConnected").getAsBoolean();
                boolean gameOnline = clanNames.isEmpty() ? pluginConnected : clanOnline.containsKey(memberKey);
                members.add(new ClanMember(item.get("id").getAsInt(), memberName, item.get("partyStatus").getAsString(), item.has("clanRole") ? item.get("clanRole").getAsString() : "member",
                    item.get("preferredActivity").getAsString(), item.get("partyName").isJsonNull() ? null : item.get("partyName").getAsString(),
                    hasLocation ? item.get("world").getAsInt() : null, hasLocation ? item.get("x").getAsInt() : null,
                    hasLocation ? item.get("y").getAsInt() : null, hasLocation ? item.get("plane").getAsInt() : null, gameOnline, pluginConnected));
                if (gameOnline && pluginConnected && hasLocation && !name.equalsIgnoreCase(memberName))
                {
                    int memberWorld = item.get("world").getAsInt();
                    WorldPoint memberLocation = new WorldPoint(item.get("x").getAsInt(), item.get("y").getAsInt(), item.get("plane").getAsInt());
                    WorldMapPoint marker = new WorldMapPoint(memberLocation, memberMapIcon);
                    marker.setName("Lucipurr: " + memberName);
                    marker.setTooltip(memberName + " · World " + memberWorld);
                    marker.setSnapToEdge(true);
                    marker.setJumpOnClick(true);
                    mapPoints.add(marker);
                }
            });
            for (Map.Entry<String, String> clanMember : clanNames.entrySet())
                if (!seenNames.contains(clanMember.getKey()))
                    members.add(new ClanMember(0, clanMember.getValue(), "", "", "", null, clanOnline.get(clanMember.getKey()), null, null, null, clanOnline.containsKey(clanMember.getKey()), false));
            for (ClanMember member : members) {
                RankInfo rank = clanRanks.get(normalizeName(member.getName()));
                if (rank != null) { member.setGameClanRank(rank.title); member.setGameRankDetails(rank.order, rank.icon); }
            }
            members.sort((left, right) -> {
                int onlineOrder = Boolean.compare(right.isGameOnline(), left.isGameOnline());
                return onlineOrder != 0 ? onlineOrder : left.getName().compareToIgnoreCase(right.getName());
            });
            clientThread.invoke(() -> replaceMemberMapPoints(mapPoints));
            JsonObject partyResult = request("GET", "/v1/parties?activeOnly=1", null);
            List<ClanParty> parties = new ArrayList<>();
            partyResult.getAsJsonArray("parties").forEach(entry -> parties.add(gson.fromJson(entry, ClanParty.class)));
            com.google.gson.JsonElement activePartyJson = partyResult.get("activeParty");
            ActiveParty activeParty = activePartyJson != null && activePartyJson.isJsonObject()
                ? gson.fromJson(activePartyJson, ActiveParty.class) : null;
            if (loggedOut) return;
            currentParty = activeParty;
            clientThread.invoke(() -> replaceRallyMapPoint(activeParty));
            clientThread.invoke(() -> updatePings(activeParty));
            partyOverlay.update(activeParty, this::setPartyReady);
            EventPermissions permissions = cachedPermissions;
            JsonObject eventResult = request("GET", "/v1/events", null);
            List<ClanEvent> events = new ArrayList<>();
            eventResult.getAsJsonArray("events").forEach(entry -> events.add(gson.fromJson(entry, ClanEvent.class)));
            bossEvents = events;
            eventOverlay.update(events, this::updateEventReady);
            List<ClanActivity> activity = new ArrayList<>();
            request("GET", "/v1/activity", null).getAsJsonArray("activity").forEach(entry -> activity.add(gson.fromJson(entry, ClanActivity.class)));
            List<ClanDrop> drops = new ArrayList<>();
            request("GET", "/v1/drop-of-week", null).getAsJsonArray("drops").forEach(entry -> drops.add(gson.fromJson(entry, ClanDrop.class)));
            List<ClanInvite> invites = new ArrayList<>();
            request("GET", "/v1/invites", null).getAsJsonArray("invites").forEach(entry -> invites.add(gson.fromJson(entry, ClanInvite.class)));
            JsonObject pollResult = request("GET", "/v1/polls", null);
            List<ClanPoll> polls = new ArrayList<>(); pollResult.getAsJsonArray("polls").forEach(entry -> polls.add(gson.fromJson(entry, ClanPoll.class)));
            int newest = invites.stream().mapToInt(entry -> entry.id).max().orElse(0);
            List<ClanInvite> newInvites = new ArrayList<>();
            if (config.invitePopups())
                invites.stream().filter(entry -> entry.id > lastInviteId && entry.response == null && !name.equalsIgnoreCase(entry.host)).forEach(newInvites::add);
            lastInviteId = Math.max(lastInviteId, newest);
            final ClanProfile currentProfile = myProfile;
            SwingUtilities.invokeLater(() -> { if (panel != null && !loggedOut && tokenVerified) { panel.setState(true, config.sharePresence(), config.shareLocation(), "Connected"); panel.setMyProfile(currentProfile); panel.setClanSettings(settings); panel.setMembers(members); panel.setParties(parties, activeParty); panel.setEventPermissions(permissions); panel.setEvents(events); panel.setActivity(activity); panel.setDrops(drops); panel.setInvites(invites); panel.setPolls(polls, settings.canManage); } });
            for (ClanInvite invite : newInvites)
                if (config.invitePopups()) inviteOverlay.show(invite.host, invite.boss, invite.note, false);
        }
        catch (Exception ex) { showStatus(ex.getMessage()); }
    }

    private void createParty(String name) { showPending("Creating party…"); io.submit(() -> { try { JsonObject input = new JsonObject(); input.addProperty("name", name); request("POST", "/v1/parties", input); actionDone("Party created"); } catch (Exception ex) { showActionError(ex.getMessage()); } }); }
    private void saveClanSettings(ClanAdminSettings settings) { io.submit(() -> { try { JsonObject input = new JsonObject(); input.addProperty("dropThreshold", settings.dropThreshold); input.addProperty("autoDrops", settings.autoDrops); input.addProperty("autoClues", settings.autoClues); input.addProperty("autoDeaths", settings.autoDeaths); input.addProperty("autoLevels", settings.autoLevels); input.addProperty("autoAchievements", settings.autoAchievements); input.addProperty("inviteExpiryMinutes", settings.inviteExpiryMinutes); input.addProperty("maxEventCapacity", settings.maxEventCapacity); input.addProperty("eventHorizonDays", settings.eventHorizonDays); input.addProperty("defaultProfilePublic", settings.defaultProfilePublic); input.addProperty("defaultLocationSharing", settings.defaultLocationSharing); input.addProperty("feedModeration", settings.feedModeration); request("PUT", "/v1/clan-settings", input); actionDone("Clan settings saved"); } catch (Exception ex) { showActionError(ex.getMessage()); } }); }
    private void setClanRole(int id, String role) { io.submit(() -> { try { JsonObject input = new JsonObject(); input.addProperty("role", role); request("PUT", "/v1/clan-settings/members/" + id + "/role", input); actionDone("Clan role updated"); } catch (Exception ex) { showActionError(ex.getMessage()); } }); }
    private void openProfile(int id) { io.submit(() -> { try { ClanProfile details = gson.fromJson(request("GET", "/v1/profiles/" + id, null), ClanProfile.class); SwingUtilities.invokeLater(() -> { if (panel != null) panel.showProfile(details, false); }); } catch (Exception ex) { showActionError(ex.getMessage()); } }); }
    private void saveProfile(ClanProfile details) { io.submit(() -> { try { JsonObject input = new JsonObject(); input.addProperty("partyStatus", details.partyStatus); input.addProperty("preferredActivity", details.preferredActivity); input.addProperty("profileDescription", details.profileDescription); request("PUT", "/v1/me", input); actionDone("Profile saved"); SwingUtilities.invokeLater(() -> { if (panel != null) panel.setMyProfile(details); }); } catch (Exception ex) { showActionError(ex.getMessage()); } }); }
    private void joinParty(int id) { showPending("Joining party…"); io.submit(() -> { try { request("POST", "/v1/parties/" + id + "/members", new JsonObject()); actionDone("Joined party"); } catch (Exception ex) { showActionError(ex.getMessage()); } }); }
    private void joinPartyCode(String code) { showPending("Joining party…"); io.submit(() -> { try { JsonObject input = new JsonObject(); input.addProperty("code", code); request("POST", "/v1/parties/join", input); actionDone("Joined party"); } catch (Exception ex) { showActionError(ex.getMessage()); } }); }
    private void startPartyReadyCheck(int id) { io.submit(() -> { try { request("POST", "/v1/parties/" + id + "/ready-check", new JsonObject()); actionDone("Party ready check started"); } catch (Exception ex) { showActionError(ex.getMessage()); } }); }
    private void setPartyRole(int partyId, ActiveParty.Member member) { String role = "admin".equals(member.role) ? "member" : "admin"; io.submit(() -> { try { JsonObject input = new JsonObject(); input.addProperty("role", role); request("PUT", "/v1/parties/" + partyId + "/members/" + member.id + "/role", input); actionDone(role.equals("admin") ? "Party admin promoted" : "Party admin removed"); } catch (Exception ex) { showActionError(ex.getMessage()); } }); }
    private void removePartyMember(int partyId, ActiveParty.Member member) { io.submit(() -> { try { request("DELETE", "/v1/parties/" + partyId + "/members/" + member.id, null); actionDone(member.name + " removed from party"); } catch (Exception ex) { showActionError(ex.getMessage()); } }); }
    private void setPartyReady(int id, boolean ready) { io.submit(() -> { try { JsonObject input = new JsonObject(); input.addProperty("ready", ready); request("PUT", "/v1/parties/" + id + "/ready", input); actionDone(ready ? "Marked ready" : "Marked not ready"); } catch (Exception ex) { showActionError(ex.getMessage()); } }); }
    private void leaveParty(int id) { io.submit(() -> { try { if (id < 0) { request("DELETE", "/v1/parties/" + (-id), null); actionDone("Party removed from your list"); } else { request("DELETE", "/v1/parties/" + id + "/members", null); actionDone("Left party"); } } catch (Exception ex) { showActionError(ex.getMessage()); } }); }
    private void postActivity(String kind, String message) { io.submit(() -> { try { if ("poll_create".equals(kind)) { JsonObject input = gson.fromJson(message, JsonObject.class); request("POST", "/v1/polls", input); } else if (kind.startsWith("poll_vote:")) { String[] parts=kind.split(":"); JsonObject input=new JsonObject(); input.addProperty("optionId",Integer.parseInt(message)); request("PUT", "/v1/polls/"+parts[1]+"/vote", input); } else if (kind.startsWith("poll_close:")) request("POST", "/v1/polls/"+kind.substring("poll_close:".length())+"/close", new JsonObject()); else { JsonObject input = new JsonObject(); input.addProperty("kind", kind); input.addProperty("message", message); request("POST", "/v1/activity", input); } actionDone("Poll updated"); } catch (Exception ex) { showStatus(ex.getMessage()); } }); }
    private void createInvite(String boss, String note) { io.submit(() -> { try { JsonObject input = new JsonObject(); input.addProperty("boss", boss); input.addProperty("note", note); request("POST", "/v1/invites", input); if (config.invitePopups()) inviteOverlay.showCreated(boss, note); actionDone("Invite sent and boss party created"); } catch (Exception ex) { showActionError(ex.getMessage()); } }); }
    private void respondInvite(int id, String response) { io.submit(() -> { try { JsonObject input = new JsonObject(); input.addProperty("response", response); JsonObject result = request("PUT", "/v1/invites/" + id + "/response", input); boolean joinedParty = "accepted".equals(response) && result.has("partyId") && !result.get("partyId").isJsonNull(); actionDone("accepted".equals(response) ? joinedParty ? "Invite accepted; joined boss party" : "Invite accepted" : "Invite declined"); } catch (Exception ex) { showActionError(ex.getMessage()); } }); }
    private void createEvent(ClanEventDraft draft) { io.submit(() -> { try { JsonObject input = new JsonObject(); input.addProperty("title", draft.title); input.addProperty("startsAt", draft.startsAt); input.addProperty("capacity", draft.capacity); input.addProperty("bossTarget", draft.bossTarget); input.addProperty("competitionDays", draft.competitionDays); input.addProperty("accessMode", draft.accessMode); request("POST", "/v1/events", input); actionDone("Event created"); } catch (Exception ex) { showActionError(ex.getMessage()); } }); }
    private void cancelEvent(int id) { io.submit(() -> { try { request("DELETE", "/v1/events/" + id, null); actionDone("Event cancelled"); } catch (Exception ex) { showActionError(ex.getMessage()); } }); }
    private void setEventPermission(int memberId, boolean allowed) { io.submit(() -> { try { JsonObject input = new JsonObject(); input.addProperty("canCreateEvents", allowed); request("PUT", "/v1/event-permissions/" + memberId, input); actionDone(allowed ? "Event permission granted" : "Event permission removed"); } catch (Exception ex) { showActionError(ex.getMessage()); } }); }
    private void updateEventMembership(int id, boolean join) { showPending(join ? "Joining event…" : "Leaving event…"); io.submit(() -> { try { request(join ? "POST" : "DELETE", "/v1/events/" + id + "/members", join ? new JsonObject() : null); actionDone(join ? "Signed up" : "Left event"); } catch (Exception ex) { showActionError(ex.getMessage()); } }); }
    private void updateEventReady(int id, boolean ready) { io.submit(() -> { try { JsonObject input = new JsonObject(); input.addProperty("ready", ready); request("PUT", "/v1/events/" + id + "/ready", input); actionDone(ready ? "Marked ready" : "Marked not ready"); } catch (Exception ex) { showActionError(ex.getMessage()); } }); }
    private void startReadyCheck(int id) { io.submit(() -> { try { request("POST", "/v1/events/" + id + "/ready-check", new JsonObject()); actionDone("Ready check started"); } catch (Exception ex) { showActionError(ex.getMessage()); } }); }

    private void enableDevTestPlayer()
    {
        if (config.inviteCode() == null || config.inviteCode().trim().isEmpty())
        {
            SwingUtilities.invokeLater(() -> { if (panel != null) panel.setFeedback("Enter the clan invite code first"); });
            return;
        }
        devTestEnabled = true;
        refreshRequested = true;
        SwingUtilities.invokeLater(() -> { if (panel != null) panel.setFeedback("Starting DEV TEST player presence"); });
    }

    private void syncDevTestPlayer(String code) throws Exception
    {
        if (devTestToken == null || devTestToken.isEmpty())
        {
            JsonObject registration = new JsonObject();
            registration.addProperty("name", "Lucipurr DEV TEST");
            registration.addProperty("inviteCode", code);
            devTestToken = request("POST", "/v1/register", registration, null).get("token").getAsString();
            configManager.setConfiguration("lucipurrclan", "devTestToken", devTestToken);
        }
        JsonObject location = new JsonObject();
        location.addProperty("shareLocation", true);
        location.addProperty("world", 301);
        location.addProperty("x", 3222);
        location.addProperty("y", 3218);
        location.addProperty("plane", 0);
        request("PUT", "/v1/presence", location, devTestToken);
    }

    private void actionDone(String message)
    {
        settingsExpiry = 0;
        refreshRequested = true;
        SwingUtilities.invokeLater(() -> { if (panel != null) panel.setFeedback(message); });
    }

    private JsonObject request(String method, String path, JsonObject body) throws Exception
    {
        if (!tokenVerified) throw new Exception("Waiting to verify the member token for this player");
        return request(method, path, body, token);
    }

    private JsonObject request(String method, String path, JsonObject body, String authToken) throws Exception
    {
        for (int attempt = 0; ; attempt++)
        {
            try { return requestOnce(method, path, body, authToken); }
            catch (ServiceUnavailableException ex)
            {
                if (!"GET".equals(method) || attempt >= 3 || loggedOut || !running) throw ex;
                try
                {
                    return retryScheduler.schedule(() -> requestOnce(method, path, body, authToken),
                        750L << attempt, TimeUnit.MILLISECONDS).get();
                }
                catch (ExecutionException retryError)
                {
                    Throwable cause = retryError.getCause();
                    if (cause instanceof ServiceUnavailableException) continue;
                    if (cause instanceof Exception) throw (Exception)cause;
                    throw new Exception(cause);
                }
            }
        }
    }

    private static final class ServiceUnavailableException extends Exception
    {
        ServiceUnavailableException() { super("Clan service temporarily unavailable"); }
    }

    private JsonObject requestOnce(String method, String path, JsonObject body, String authToken) throws Exception
    {
        if (loggedOut && !("DELETE".equals(method) && "/v1/presence".equals(path))) throw new Exception("Logged out of clan service");
        Request.Builder builder = new Request.Builder().url(API + path).header("Accept", "application/json");
        if (authToken != null && !authToken.isEmpty()) builder.header("Authorization", "Bearer " + authToken);
        RequestBody requestBody = body == null ? null
            : RequestBody.create(MediaType.parse("application/json; charset=utf-8"), gson.toJson(body));
        if (requestBody == null && ("POST".equals(method) || "PUT".equals(method) || "PATCH".equals(method)))
            requestBody = RequestBody.create(null, new byte[0]);
        builder.method(method, requestBody);
        OkHttpClient boundedClient = okHttpClient.newBuilder()
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(5, TimeUnit.SECONDS)
            .writeTimeout(5, TimeUnit.SECONDS)
            .build();
        try (Response response = boundedClient.newCall(builder.build()).execute())
        {
            int status = response.code();
            if (status == 503) throw new ServiceUnavailableException();
            String responseText = response.body() == null ? "{}" : response.body().string();
            JsonObject result = gson.fromJson(responseText, JsonObject.class);
            if (result == null) result = new JsonObject();
            if (status >= 400) throw new Exception(result.has("error") ? result.get("error").getAsString() : "HTTP " + status);
            return result;
        }
    }

    private void showStatus(String message) { SwingUtilities.invokeLater(() -> { if (panel != null) panel.setState(false, config.sharePresence(), config.shareLocation(), message); }); }

    private void showActionError(String message) { SwingUtilities.invokeLater(() -> { if (panel != null) panel.setFeedback(message); }); }

    private void showPending(String message) { SwingUtilities.invokeLater(() -> { if (panel != null) panel.setFeedback(message); }); }

    private void replaceMemberMapPoints(List<WorldMapPoint> points)
    {
        if (!running || client.getGameState() != GameState.LOGGED_IN) return;
        clearMemberMapPoints();
        for (WorldMapPoint point : points)
        {
            worldMapPointManager.add(point);
            memberMapPoints.add(point);
        }
    }

    private void clearMemberMapPoints()
    {
        for (WorldMapPoint point : memberMapPoints) worldMapPointManager.remove(point);
        memberMapPoints.clear();
    }

    private void replaceRallyMapPoint(ActiveParty party)
    {
        if (!running || client.getGameState() != GameState.LOGGED_IN) return;
        clearRallyMapPoint();
        if (party == null || party.rallyX == null || party.rallyY == null || party.rallyWorld == null) return;
        BufferedImage icon = new BufferedImage(28, 28, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = icon.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(new Color(35, 16, 28, 230)); g.fillOval(0, 0, 27, 27);
        g.setColor(new Color(87, 220, 130)); g.fillOval(4, 4, 20, 20);
        g.setColor(Color.WHITE); g.fillOval(10, 10, 8, 8); g.dispose();
        rallyMapPoint = new WorldMapPoint(new WorldPoint(party.rallyX, party.rallyY, party.rallyPlane == null ? 0 : party.rallyPlane), icon);
        rallyMapPoint.setName("Party rally point");
        rallyMapPoint.setTooltip(party.name + " · World " + party.rallyWorld);
        rallyMapPoint.setSnapToEdge(true);
        rallyMapPoint.setJumpOnClick(true);
        worldMapPointManager.add(rallyMapPoint);
    }

    private void clearRallyMapPoint()
    {
        if (rallyMapPoint != null) { worldMapPointManager.remove(rallyMapPoint); rallyMapPoint = null; }
    }

    private void updatePings(ActiveParty party)
    {
        int partyId = party == null ? 0 : party.id;
        if (pingPartyId != partyId) { clearPings(); pingPartyId = partyId; }
        if (party == null || party.pings == null) return;
        for (ActiveParty.Ping ping : party.pings)
        {
            if (!seenPings.add(ping.id) || ping.age >= 30) continue;
            WorldMapPoint marker = new WorldMapPoint(new WorldPoint(ping.x, ping.y, ping.plane), pingImage(0));
            marker.setName("Party ping");
            marker.setTooltip(ping.sender + " · World " + ping.world);
            marker.setSnapToEdge(true); marker.setJumpOnClick(true);
            worldMapPointManager.add(marker);
            pingMapPoints.put(ping.id, marker);
            pingExpires.put(ping.id, System.currentTimeMillis() + Math.max(0, 30 - ping.age) * 1000L);
            pingOverlay.show(ping.sender + " pinged the map · World " + ping.world);
        }
    }

    @Subscribe public void onClientTick(net.runelite.api.events.ClientTick event)
    {
        if (pingMapPoints.isEmpty()) return;
        long now = System.currentTimeMillis();
        java.util.Iterator<Map.Entry<Long, WorldMapPoint>> it = pingMapPoints.entrySet().iterator();
        BufferedImage frame = pingImage((int)((now / 180) % 8));
        while (it.hasNext()) {
            Map.Entry<Long, WorldMapPoint> entry = it.next();
            if (now >= pingExpires.getOrDefault(entry.getKey(), 0L)) { worldMapPointManager.remove(entry.getValue()); pingExpires.remove(entry.getKey()); it.remove(); }
            else entry.getValue().setImage(frame);
        }
    }

    private BufferedImage pingImage(int frame)
    {
        BufferedImage image = new BufferedImage(48, 48, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int radius = 10 + frame;
        g.setColor(new Color(125, 208, 194, 210 - frame * 17));
        g.setStroke(new java.awt.BasicStroke(3f)); g.drawOval(24 - radius, 24 - radius, radius * 2, radius * 2);
        g.setColor(new Color(255, 204, 103)); g.fillOval(18, 18, 12, 12); g.dispose();
        return image;
    }

    private void clearPings()
    {
        for (WorldMapPoint point : pingMapPoints.values()) worldMapPointManager.remove(point);
        pingMapPoints.clear(); pingExpires.clear(); seenPings.clear(); pingPartyId = 0; pingOverlay.clear();
    }

    private static BufferedImage createMemberMapIcon()
    {
        BufferedImage image = new BufferedImage(28, 28, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = image.createGraphics();
        graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        graphics.setColor(new Color(25, 18, 24, 220));
        graphics.fillOval(0, 0, 27, 27);
        graphics.setColor(new Color(237, 171, 47));
        graphics.fillOval(3, 3, 21, 21);
        graphics.setColor(new Color(95, 38, 52));
        graphics.fillOval(9, 9, 9, 9);
        graphics.dispose();
        return image;
    }

    private void refreshPanel()
    {
        LucipurrClanPanel current = panel;
        if (current == null) return;
        boolean hasCode = config.inviteCode() != null && !config.inviteCode().trim().isEmpty();
        GameState state = client.getGameState();
        String message = loggedOut ? "Logged out of clan service" : !hasCode ? "Enter your clan invite code in settings"
            : state != GameState.LOGGED_IN ? "Log in to connect to the clan hub"
            : "Connecting to clan service";
        SwingUtilities.invokeLater(() -> {
            if (panel != current) return;
            current.setState(false, config.sharePresence(), config.shareLocation(), message);
        });
    }
}

