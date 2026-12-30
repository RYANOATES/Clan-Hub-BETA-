package lucipurrclan;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.List;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.BiConsumer;
import java.util.function.BooleanSupplier;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;
import javax.swing.ImageIcon;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.JScrollPane;
import javax.swing.Scrollable;
import java.awt.Rectangle;
import java.awt.Point;
import javax.swing.ButtonGroup;
import javax.swing.JToggleButton;
import javax.swing.JComboBox;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.JCheckBox;
import javax.swing.JSpinner;
import java.util.prefs.Preferences;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import net.runelite.client.ui.PluginPanel;
import net.runelite.client.util.ImageUtil;

final class LucipurrClanPanel extends PluginPanel
{
    private static final Color GOLD = new Color(242, 192, 105);
    private static final Color MUTED = new Color(193, 207, 215);
    private static final Color CARD = new Color(31, 42, 53);
    private static final Color EDGE = new Color(58, 78, 91);
    private static final Color BACKGROUND = new Color(18, 27, 36);
    private static final Color TEAL = new Color(125, 208, 194);
    private final JLabel connection = new JLabel("Enter your clan invite code in settings", SwingConstants.CENTER);
    private final JLabel presence = new JLabel("Presence sharing is off", SwingConstants.CENTER);
    private final JLabel location = new JLabel("Location sharing is off", SwingConstants.CENTER);
    private final JPanel members = new JPanel();
    private String memberFilter = "All members";
    private String memberSort = "Plugin users first";
    private boolean groupMembersByOnline = true;
    private final JTextField memberSearch = new JTextField();
    private final JLabel memberCount = new JLabel("0 members", SwingConstants.RIGHT);
    private List<ClanMember> memberRoster = new ArrayList<>();
    private boolean showRankList;
    private boolean onlineMembersExpanded = true, offlineMembersExpanded = false;
    private int onlineMembersLimit = 8, offlineMembersLimit = 8;
    private final JPanel profile = new JPanel();
    private final JButton accountButton = new ThemedButton("My account");
    private final JComboBox<String> statusChoice = new JComboBox<>(new String[]{"Available", "Looking for group", "Busy", "Away", "Appear offline"});
    private final JButton sessionButton = new ThemedButton("Log out");
    private Runnable sessionAction = () -> { };
    private Consumer<Boolean> presenceAction = ignored -> { };
    private boolean presenceSharing;
    private final Consumer<Integer> openProfile;
    private final java.util.function.Consumer<ClanProfile> saveProfile;
    private ClanProfile myProfile;
    private boolean updatingStatus;
    private boolean profileActivityExpanded;
    private boolean headerDetailsExpanded = true;
    private static final Preferences UI_PREFS = Preferences.userNodeForPackage(LucipurrClanPanel.class);
    private final JPanel dashboard = new JPanel();
    private final Map<String, JToggleButton> navigationButtons = new HashMap<>();
    private final CardLayout views = new CardLayout();
    private final JPanel cards = new JPanel(views);
    private ActiveParty dashboardParty;
    private List<ClanEvent> dashboardEvents = new ArrayList<>();
    private List<ClanInvite> dashboardInvites = new ArrayList<>();
    private List<ClanActivity> dashboardActivity = new ArrayList<>();
    private List<ClanDrop> weeklyDrops = new ArrayList<>();
    private final JPanel dropRows = new JPanel();
    private final JTextField dropFilter = new JTextField();
    private final JPanel clanSettingsPanel = new JPanel();
    private final JToggleButton clanSettingsButton = new JToggleButton("Clan settings");
    private final Consumer<ClanAdminSettings> saveClanSettings;
    private final BiConsumer<String, String> postActivityAction;
    private final BiConsumer<Integer, String> setClanRole;
    private String clanSettingsSignature = "";
    private final JPanel parties = new JPanel();
    private final JLabel partyTitle = new JLabel("FIND A PARTY");
    private final JButton createPartyButton = new ThemedButton("Create party");
    private final JButton joinCodeButton = new ThemedButton("Join with code");
    private final JPanel partyActions = new JPanel(new GridLayout(2, 1, 0, 4));
    private final Consumer<String> joinPartyCode;
    private final Consumer<Integer> startPartyReadyCheck;
    private final BiConsumer<Integer, Boolean> setPartyReady;
    private final java.util.function.BiConsumer<Integer, ActiveParty.Member> togglePartyAdmin;
    private final java.util.function.BiConsumer<Integer, ActiveParty.Member> removePartyMember;
    private final Consumer<ActiveParty.Member> showPartyMemberOnMap;
    private final Consumer<ActiveParty> showRallyOnMap;
    private final Consumer<Integer> beginRallyPick;
    private final Consumer<Integer> clearRallyPoint;
    private final JPanel events = new JPanel();
    private final JPanel eventPermissionRows = new JPanel();
    private final JButton newEventButton = new ThemedButton("Create event");
    private boolean canCreateEvents;
    private final JPanel calendarDays = new JPanel(new GridLayout(0, 7, 2, 2));
    private final JLabel calendarMonthLabel = new JLabel("", SwingConstants.CENTER);
    private YearMonth calendarMonth = YearMonth.now();
    private LocalDate selectedCalendarDay = LocalDate.now();
    private List<ClanEvent> calendarEvents = new ArrayList<>();
    private final JPanel activity = new JPanel();
    private final JPanel pollsPanel = new JPanel();
    private List<ClanPoll> clanPolls = new ArrayList<>();
    private int feedDisplayMax = 5;
    private boolean canModerateFeed;
    private boolean canModerateEvents;
    private int maxEventCapacity = 100;
    private Consumer<Integer> cancelEvent;
    private final JPanel invites = new JPanel();
    private final JPanel previewOutput = new JPanel();
    private final BiConsumer<Integer, String> respond;
    private final BooleanSupplier invitePopupsEnabled;
    private final Consumer<ClanInvite> previewInviteAlert;
    private final Runnable createTestPlayer;
    private final Consumer<ClanEventDraft> createEvent;
    private final BiConsumer<Integer, Boolean> eventMembership;
    private final BiConsumer<Integer, Boolean> eventReady;
    private final Consumer<Integer> startReadyCheck;
    private final BiConsumer<Integer, Boolean> changeEventPermission;
    private final JLabel feedback = new JLabel(" ", SwingConstants.CENTER);
    private final List<JButton> actionButtons = new ArrayList<>();
    private boolean connected;

    LucipurrClanPanel(Runnable openSettings, Consumer<String> createParty, Consumer<Integer> joinParty, Consumer<Integer> leaveParty, Consumer<String> joinPartyCode, Consumer<Integer> startPartyReadyCheck, BiConsumer<Integer, Boolean> setPartyReady, java.util.function.BiConsumer<Integer, ActiveParty.Member> togglePartyAdmin, java.util.function.BiConsumer<Integer, ActiveParty.Member> removePartyMember, Consumer<ActiveParty.Member> showPartyMemberOnMap, Consumer<ActiveParty> showRallyOnMap, Consumer<Integer> beginRallyPick, Consumer<Integer> clearRallyPoint, BiConsumer<String, String> postActivity, BiConsumer<String, String> createInvite, BiConsumer<Integer, String> respond, BooleanSupplier invitePopupsEnabled, Consumer<ClanInvite> previewInviteAlert, Runnable createTestPlayer, Consumer<ClanEventDraft> createEvent, BiConsumer<Integer, Boolean> eventMembership, BiConsumer<Integer, Boolean> eventReady, Consumer<Integer> startReadyCheck, Consumer<Integer> cancelEvent, BiConsumer<Integer, Boolean> changeEventPermission, Consumer<Integer> openProfile, java.util.function.Consumer<ClanProfile> saveProfile, Consumer<ClanAdminSettings> saveClanSettings, BiConsumer<Integer, String> setClanRole)
    {
        memberFilter = UI_PREFS.get("memberFilter", memberFilter);
        memberSort = UI_PREFS.get("memberSort", memberSort);
        groupMembersByOnline = UI_PREFS.getBoolean("groupMembersByOnline", groupMembersByOnline);
        feedDisplayMax = UI_PREFS.getInt("feedDisplayMax", feedDisplayMax);
        this.respond = respond;
        this.invitePopupsEnabled = invitePopupsEnabled;
        this.previewInviteAlert = previewInviteAlert;
        this.createTestPlayer = createTestPlayer;
        this.createEvent = createEvent;
        this.eventMembership = eventMembership;
        this.eventReady = eventReady;
        this.startReadyCheck = startReadyCheck;
        this.cancelEvent = cancelEvent;
        this.joinPartyCode = joinPartyCode;
        this.startPartyReadyCheck = startPartyReadyCheck;
        this.setPartyReady = setPartyReady;
        this.togglePartyAdmin = togglePartyAdmin;
        this.removePartyMember = removePartyMember;
        this.showPartyMemberOnMap = showPartyMemberOnMap;
        this.showRallyOnMap = showRallyOnMap;
        this.beginRallyPick = beginRallyPick;
        this.clearRallyPoint = clearRallyPoint;
        this.changeEventPermission = changeEventPermission;
        this.openProfile = openProfile;
        this.saveProfile = saveProfile;
        this.saveClanSettings = saveClanSettings;
        this.postActivityAction = postActivity;
        this.setClanRole = setClanRole;
        setLayout(new BorderLayout(0, 8));
        setBorder(BorderFactory.createEmptyBorder(10, 8, 10, 8));
        setBackground(BACKGROUND);

        JPanel header = new JPanel();
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        header.setBackground(getBackground());

        BufferedImage crest = ImageUtil.loadImageResource(getClass(), "/lucipurrclan/lucipurr-crest.png");
        JLabel emblem = new JLabel(new ImageIcon(ImageUtil.resizeImage(crest, 42, 42)));
        JPanel identity = new JPanel(new BorderLayout(8, 0));
        identity.setBackground(BACKGROUND);
        identity.setMaximumSize(new Dimension(210, 50));
        identity.setAlignmentX(CENTER_ALIGNMENT);
        identity.add(emblem, BorderLayout.WEST);
        JPanel identityText = new JPanel();
        identityText.setLayout(new BoxLayout(identityText, BoxLayout.Y_AXIS));
        identityText.setBackground(BACKGROUND);
        JLabel title = new JLabel("CLAN HUB BETA");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 18f));
        title.setForeground(GOLD);
        identityText.add(title);
        JLabel subtitle = new JLabel("LUCIPURR CLAN");
        subtitle.setFont(subtitle.getFont().deriveFont(Font.BOLD, 10f));
        subtitle.setForeground(TEAL);
        identityText.add(subtitle);
        identity.add(identityText, BorderLayout.CENTER);
        header.add(identity);
        header.add(Box.createVerticalStrut(10));
        JPanel accountBar = new JPanel(new GridLayout(3, 1, 0, 4));
        accountBar.setBackground(getBackground());
        accountBar.setMaximumSize(new Dimension(210, 88));
        accountButton.addActionListener(e -> { if (myProfile != null) showProfile(myProfile, true); });
        statusChoice.addActionListener(e -> {
            if (!updatingStatus && myProfile != null && connected) {
                String chosen = (String)statusChoice.getSelectedItem();
                if ("Appear offline".equals(chosen)) presenceAction.accept(false);
                else {
                    if (!presenceSharing) presenceAction.accept(true);
                    myProfile.partyStatus = chosen;
                    saveProfile.accept(myProfile);
                }
            }
        });
        accountBar.add(accountButton);
        accountBar.add(statusChoice);
        sessionButton.addActionListener(e -> sessionAction.run());
        accountBar.add(sessionButton);
        statusChoice.setBackground(CARD);
        statusChoice.setForeground(MUTED);
        statusChoice.setFont(statusChoice.getFont().deriveFont(Font.BOLD, 11f));
        header.add(accountBar);
        header.add(Box.createVerticalStrut(6));

        JPanel statusCard = card();
        statusCard.setLayout(new GridLayout(0, 1, 0, 2));
        statusCard.setPreferredSize(new Dimension(210, 78));
        statusCard.setMaximumSize(new Dimension(210, 78));
        statusCard.setAlignmentX(CENTER_ALIGNMENT);
        style(connection);
        style(presence);
        style(location);
        statusCard.add(connection);
        statusCard.add(presence);
        statusCard.add(location);
        JButton statusDetails = new ThemedButton("Hide connection details");
        statusDetails.setAlignmentX(CENTER_ALIGNMENT);
        header.add(statusCard);
        header.add(Box.createVerticalStrut(6));

        JButton settings = new ThemedButton("Open plugin settings");
        settings.setAlignmentX(CENTER_ALIGNMENT);
        settings.setMaximumSize(new Dimension(210, 28));
        settings.addActionListener(e -> openSettings.run());
        headerDetailsExpanded = UI_PREFS.getBoolean("headerDetailsExpanded", true);
        statusCard.setVisible(headerDetailsExpanded);
        settings.setVisible(headerDetailsExpanded);
        statusDetails.setText(headerDetailsExpanded ? "Hide connection details" : "Show connection details");
        statusDetails.addActionListener(e -> {
            headerDetailsExpanded = !headerDetailsExpanded;
            UI_PREFS.putBoolean("headerDetailsExpanded", headerDetailsExpanded);
            statusCard.setVisible(headerDetailsExpanded);
            settings.setVisible(headerDetailsExpanded);
            statusDetails.setText(headerDetailsExpanded ? "Hide connection details" : "Show connection details");
            revalidate();
        });
        header.add(settings);
        header.add(statusDetails);
        style(feedback);
        feedback.setAlignmentX(CENTER_ALIGNMENT);
        header.add(feedback);
        add(header, BorderLayout.NORTH);

        cards.setBackground(getBackground());

        JPanel dashboardTab = tab();
        dashboardTab.add(sectionTitle("CLAN DASHBOARD"));
        dashboard.setLayout(new BoxLayout(dashboard, BoxLayout.Y_AXIS));
        dashboard.setBackground(getBackground());
        dashboard.setAlignmentX(LEFT_ALIGNMENT);
        dashboardTab.add(dashboard);
        cards.add(scroll(dashboardTab), "Dashboard");

        JPanel partyTab = tab();
        partyTitle.setForeground(GOLD);
        partyTitle.setFont(partyTitle.getFont().deriveFont(Font.BOLD, 17f));
        partyTitle.setAlignmentX(LEFT_ALIGNMENT);
        partyTab.add(partyTitle);
        JPanel party = card();
        party.setLayout(new BorderLayout(0, 8));
        parties.setLayout(new BoxLayout(parties, BoxLayout.Y_AXIS));
        parties.setBackground(CARD);
        party.add(parties, BorderLayout.CENTER);
        actionButtons.add(createPartyButton);
        createPartyButton.addActionListener(e -> {
            String name = javax.swing.JOptionPane.showInputDialog(this, "Party name:");
            if (name != null && !name.trim().isEmpty()) { setFeedback("Creating party…"); createParty.accept(name.trim()); }
        });
        joinCodeButton.addActionListener(e -> {
            String code = javax.swing.JOptionPane.showInputDialog(this, "Enter the six-character party code:");
            if (code != null && !code.trim().isEmpty()) { setFeedback("Joining party…"); joinPartyCode.accept(code.trim()); }
        });
        actionButtons.add(joinCodeButton);
        partyActions.setBackground(CARD);
        partyActions.add(createPartyButton);
        partyActions.add(joinCodeButton);
        party.add(partyActions, BorderLayout.SOUTH);
        partyTab.add(party);
        cards.add(scroll(partyTab), "Parties");

        JPanel eventTab = tab();
        eventTab.add(sectionTitle("BOSS & RAID SIGNUPS"));
        JPanel calendarHeader = new JPanel(new BorderLayout(4, 0));
        calendarHeader.setBackground(getBackground());
        calendarHeader.setAlignmentX(LEFT_ALIGNMENT);
        JButton previousMonth = new ThemedButton("‹");
        previousMonth.setToolTipText("Previous month");
        previousMonth.addActionListener(e -> changeCalendarMonth(-1));
        JButton nextMonth = new ThemedButton("›");
        nextMonth.setToolTipText("Next month");
        nextMonth.addActionListener(e -> changeCalendarMonth(1));
        calendarMonthLabel.setForeground(GOLD);
        calendarHeader.add(previousMonth, BorderLayout.WEST);
        calendarHeader.add(calendarMonthLabel, BorderLayout.CENTER);
        calendarHeader.add(nextMonth, BorderLayout.EAST);
        eventTab.add(calendarHeader);
        calendarDays.setBackground(getBackground());
        JPanel calendarWidth = new JPanel(new BorderLayout());
        calendarWidth.setBackground(getBackground());
        calendarWidth.setAlignmentX(LEFT_ALIGNMENT);
        calendarWidth.setMaximumSize(new Dimension(Integer.MAX_VALUE, 230));
        calendarWidth.add(calendarDays, BorderLayout.CENTER);
        eventTab.add(calendarWidth);
        eventTab.add(sectionTitle("EVENTS ON SELECTED DAY"));
        newEventButton.setAlignmentX(LEFT_ALIGNMENT);
        newEventButton.putClientProperty("requiresEventPermission", true);
        actionButtons.add(newEventButton);
        newEventButton.addActionListener(e -> promptCreateEvent());
        eventTab.add(newEventButton);
        events.setLayout(new BoxLayout(events, BoxLayout.Y_AXIS));
        events.setBackground(CARD);
        events.setAlignmentX(LEFT_ALIGNMENT);
        events.setBorder(BorderFactory.createEmptyBorder(8, 6, 8, 6));
        eventTab.add(events);
        eventPermissionRows.setLayout(new BoxLayout(eventPermissionRows, BoxLayout.Y_AXIS));
        eventPermissionRows.setBackground(CARD);
        eventPermissionRows.setAlignmentX(LEFT_ALIGNMENT);
        eventTab.add(eventPermissionRows);
        cards.add(scroll(eventTab), "Events");

        JPanel memberTab = tab();
        memberTab.add(sectionTitle("CLAN MEMBERS"));
        JPanel memberTools = new JPanel(new BorderLayout(4, 5));
        memberTools.setBackground(getBackground());
        memberTools.setAlignmentX(LEFT_ALIGNMENT);
        memberTools.setMaximumSize(new Dimension(Integer.MAX_VALUE, 78));
        memberSearch.setToolTipText("Search members by name");
        memberSearch.setForeground(MUTED);
        memberSearch.setBackground(CARD);
        memberSearch.setCaretColor(TEAL);
        memberSearch.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(EDGE), BorderFactory.createEmptyBorder(5, 7, 5, 7)));
        memberCount.setForeground(MUTED);
        memberCount.setFont(memberCount.getFont().deriveFont(Font.PLAIN, 10f));
        JPanel searchRow = new JPanel(new BorderLayout(4, 0));
        searchRow.setBackground(getBackground());
        searchRow.add(memberSearch, BorderLayout.CENTER);
        searchRow.add(memberCount, BorderLayout.SOUTH);
        JPanel memberControls = new JPanel(new BorderLayout(4, 0));
        memberControls.setBackground(getBackground());
        JPanel iconButtons = new JPanel(new GridLayout(1, 2, 4, 0));
        iconButtons.setBackground(getBackground());
        JButton filterButton = memberMenuButton(true);
        JButton sortButton = memberMenuButton(false);
        iconButtons.add(filterButton);
        iconButtons.add(sortButton);
        memberControls.add(searchRow, BorderLayout.CENTER);
        memberControls.add(iconButtons, BorderLayout.EAST);
        memberTools.add(memberControls, BorderLayout.CENTER);
        memberSearch.getDocument().addDocumentListener(new DocumentListener()
        {
            @Override public void insertUpdate(DocumentEvent e) { renderMembers(); }
            @Override public void removeUpdate(DocumentEvent e) { renderMembers(); }
            @Override public void changedUpdate(DocumentEvent e) { renderMembers(); }
        });
        memberTab.add(memberTools);
        memberTab.add(Box.createVerticalStrut(6));
        JButton ranksButton = new ThemedButton("Rank lists");
        ranksButton.setAlignmentX(LEFT_ALIGNMENT);
        ranksButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));
        ranksButton.addActionListener(e -> { showRankList = !showRankList; renderMembers(); });
        memberTab.add(ranksButton);
        memberTab.add(Box.createVerticalStrut(6));
        members.setLayout(new BoxLayout(members, BoxLayout.Y_AXIS));
        members.setBackground(CARD);
        members.setAlignmentX(LEFT_ALIGNMENT);
        members.setBorder(BorderFactory.createEmptyBorder(8, 6, 8, 6));
        JLabel empty = new JLabel("<html><div style='width:145px;text-align:center'>Members appear here when the clan service connects.</div></html>", SwingConstants.CENTER);
        empty.setAlignmentX(CENTER_ALIGNMENT);
        style(empty);
        members.add(empty);
        memberTab.add(members);
        cards.add(scroll(memberTab), "Members");
        JPanel profileTab = tab();
        profileTab.add(sectionTitle("MEMBER PROFILE"));
        JButton backToMembers = new ThemedButton("← Members");
        backToMembers.addActionListener(e -> views.show(cards, "Members"));
        profileTab.add(backToMembers);
        profile.setLayout(new BoxLayout(profile, BoxLayout.Y_AXIS));
        profile.setBackground(getBackground());
        profileTab.add(profile);
        cards.add(scroll(profileTab), "Profile");

        JPanel inviteTab = tab();
        inviteTab.add(sectionTitle("ACTIVE BOSS INVITES"));
        JButton inviteButton = new ThemedButton("Invite clan to boss");
        actionButtons.add(inviteButton);
        inviteButton.addActionListener(e -> {
            String boss = javax.swing.JOptionPane.showInputDialog(this, "Boss or activity:");
            if (boss == null || boss.trim().isEmpty()) return;
            String note = javax.swing.JOptionPane.showInputDialog(this, "Trip details (optional):");
            if (note == null) return;
            setFeedback("Sending clan invite…");
            createInvite.accept(boss.trim(), note.trim());
        });
        inviteTab.add(inviteButton);
        invites.setLayout(new BoxLayout(invites, BoxLayout.Y_AXIS)); invites.setBackground(CARD); inviteTab.add(invites);
        cards.add(scroll(inviteTab), "Invites");

        JPanel feedTab = tab();
        JPanel dropSection = foldoutSection("DROP OF THE WEEK");
        JComboBox<Integer> feedLimit = new JComboBox<>(new Integer[]{3, 5, 10, 15, 20});
        feedLimit.setSelectedItem(feedDisplayMax); feedLimit.setMaximumSize(new Dimension(Integer.MAX_VALUE, 27));
        feedLimit.setSelectedItem(feedDisplayMax);
        feedLimit.addActionListener(e -> { feedDisplayMax = (Integer)feedLimit.getSelectedItem(); UI_PREFS.putInt("feedDisplayMax", feedDisplayMax); renderDrops(); renderActivity(); });
        JLabel feedLimitLabel = new JLabel("<html><div style='width:155px'>Maximum items in each feed</div></html>");
        style(feedLimitLabel); feedLimitLabel.setAlignmentX(LEFT_ALIGNMENT); foldoutBody(dropSection).add(feedLimitLabel); foldoutBody(dropSection).add(feedLimit);
        dropRows.setLayout(new BoxLayout(dropRows, BoxLayout.Y_AXIS));
        dropRows.setBackground(CARD);
        dropRows.setAlignmentX(LEFT_ALIGNMENT);
        dropRows.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));
        foldoutBody(dropSection).add(dropRows);
        feedTab.add(dropSection);
        JPanel activitySection = foldoutSection("RECENT CLAN UPDATES");
        JLabel feedHint = new JLabel("<html><div style='width:150px'>Automatic game posts are optional in Clan Hub Beta settings.</div></html>");
        style(feedHint);
        feedHint.setAlignmentX(LEFT_ALIGNMENT);
        foldoutBody(activitySection).add(feedHint);
        foldoutBody(activitySection).add(Box.createVerticalStrut(6));
        activity.setLayout(new BoxLayout(activity, BoxLayout.Y_AXIS)); activity.setBackground(CARD); activity.setAlignmentX(LEFT_ALIGNMENT); activity.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE)); foldoutBody(activitySection).add(activity);
        feedTab.add(Box.createVerticalStrut(8)); feedTab.add(activitySection);
        JPanel pollsSection = foldoutSection("CLAN POLLS");
        pollsPanel.setLayout(new BoxLayout(pollsPanel, BoxLayout.Y_AXIS)); pollsPanel.setBackground(getBackground()); pollsPanel.setAlignmentX(LEFT_ALIGNMENT); foldoutBody(pollsSection).add(pollsPanel);
        feedTab.add(Box.createVerticalStrut(8)); feedTab.add(pollsSection);
        cards.add(scroll(feedTab), "Feed");

        JPanel previewTab = tab();
        previewTab.add(sectionTitle("LOCAL FEATURE PREVIEW"));
        JLabel note = new JLabel("<html><div style='width:175px'>Examples only. Nothing here is sent to the clan or database.</div></html>");
        style(note);
        previewTab.add(note);
        previewTab.add(Box.createVerticalStrut(8));
        JButton testPlayer = new ThemedButton("Add / refresh API test player");
        testPlayer.setAlignmentX(LEFT_ALIGNMENT);
        testPlayer.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));
        testPlayer.addActionListener(e -> createTestPlayer.run());
        previewTab.add(testPlayer);
        previewTab.add(Box.createVerticalStrut(4));
        for (String kind : new String[]{"Invite alert", "Update", "Drop", "Death", "Clue", "Member and party"})
        {
            JButton sample = new ThemedButton("Preview " + kind.toLowerCase());
            sample.setAlignmentX(LEFT_ALIGNMENT);
            sample.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));
            sample.addActionListener(e -> preview(kind));
            previewTab.add(sample);
            previewTab.add(Box.createVerticalStrut(4));
        }
        previewOutput.setLayout(new BoxLayout(previewOutput, BoxLayout.Y_AXIS));
        previewOutput.setBackground(CARD);
        previewOutput.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        previewTab.add(previewOutput);
        cards.add(scroll(previewTab), "Preview");
        JPanel clanSettingsTab = tab();
        clanSettingsTab.add(sectionTitle("CLAN SETTINGS"));
        clanSettingsPanel.setLayout(new BoxLayout(clanSettingsPanel, BoxLayout.Y_AXIS));
        clanSettingsPanel.setBackground(BACKGROUND);
        clanSettingsPanel.setAlignmentX(LEFT_ALIGNMENT);
        clanSettingsTab.add(clanSettingsPanel);
        cards.add(scroll(clanSettingsTab), "Clan Settings");
        JPanel navigation = new JPanel(new GridLayout(3, 2, 5, 5));
        navigation.setBackground(getBackground());
        ButtonGroup selection = new ButtonGroup();
        for (String section : new String[]{"Dashboard", "Members", "Parties", "Events", "Invites", "Feed"})
        {
            JToggleButton button = new JToggleButton(section);
            button.setForeground(MUTED);
            button.setBackground(CARD);
            button.setFocusPainted(false);
            button.setFont(button.getFont().deriveFont(Font.BOLD, 12f));
            button.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(EDGE), BorderFactory.createEmptyBorder(6, 2, 6, 2)));
            button.addActionListener(e -> { views.show(cards, section); updateNavigationStyle(); });
            navigationButtons.put(section, button);
            selection.add(button);
            navigation.add(button);
            if ("Dashboard".equals(section)) button.setSelected(true);
        }
        JPanel body = new JPanel(new BorderLayout(0, 8));
        body.setBackground(getBackground());
        JPanel navigationArea = new JPanel(new BorderLayout(0, 4));
        navigationArea.setBackground(getBackground());
        navigationArea.add(navigation, BorderLayout.CENTER);
        JToggleButton previewButton = new JToggleButton("Preview features · local only");
        previewButton.setForeground(MUTED);
        previewButton.setBackground(CARD);
        previewButton.setFocusPainted(false);
        previewButton.setFont(previewButton.getFont().deriveFont(10f));
        previewButton.setBorder(BorderFactory.createEmptyBorder(5, 2, 5, 2));
        previewButton.addActionListener(e -> { views.show(cards, "Preview"); updateNavigationStyle(); });
        selection.add(previewButton);
        clanSettingsButton.setVisible(false);
        clanSettingsButton.setForeground(GOLD);
        clanSettingsButton.setBackground(CARD);
        clanSettingsButton.setFocusPainted(false);
        clanSettingsButton.setFont(clanSettingsButton.getFont().deriveFont(Font.BOLD, 11f));
        clanSettingsButton.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(EDGE), BorderFactory.createEmptyBorder(5, 2, 5, 2)));
        clanSettingsButton.addActionListener(e -> { views.show(cards, "Clan Settings"); updateNavigationStyle(); });
        selection.add(clanSettingsButton);
        JPanel extras = new JPanel();
        extras.setLayout(new BoxLayout(extras, BoxLayout.Y_AXIS));
        extras.setBackground(BACKGROUND);
        clanSettingsButton.setAlignmentX(LEFT_ALIGNMENT);
        previewButton.setAlignmentX(LEFT_ALIGNMENT);
        clanSettingsButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 27));
        previewButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 24));
        extras.add(clanSettingsButton);
        extras.add(Box.createVerticalStrut(3));
        extras.add(previewButton);
        navigationArea.add(extras, BorderLayout.SOUTH);
        body.add(navigationArea, BorderLayout.NORTH);
        body.add(cards, BorderLayout.CENTER);
        add(body, BorderLayout.CENTER);
        views.show(cards, "Dashboard");
        updateNavigationStyle();
        this.joinParty = joinParty;
        this.leaveParty = leaveParty;
        setActionsEnabled(false);
        refreshDashboard();
    }

    private final Consumer<Integer> joinParty;
    private final Consumer<Integer> leaveParty;

    private void updateNavigationStyle()
    {
        for (JToggleButton button : navigationButtons.values())
        {
            button.setBackground(button.isSelected() ? TEAL : CARD);
            button.setForeground(button.isSelected() ? BACKGROUND : MUTED);
        }
        clanSettingsButton.setBackground(clanSettingsButton.isSelected() ? TEAL : CARD);
        clanSettingsButton.setForeground(clanSettingsButton.isSelected() ? BACKGROUND : GOLD);
    }

    private JPanel tab()
    {
        JPanel panel = new WidthTrackingPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBackground(getBackground());
        panel.setBorder(BorderFactory.createEmptyBorder(10, 5, 10, 5));
        return panel;
    }

    private static final class WidthTrackingPanel extends JPanel implements Scrollable
    {
        @Override public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
        @Override public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) { return 12; }
        @Override public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) { return Math.max(24, visibleRect.height - 24); }
        @Override public boolean getScrollableTracksViewportWidth() { return true; }
        @Override public boolean getScrollableTracksViewportHeight() { return false; }
    }

    private JScrollPane scroll(JPanel panel)
    {
        JScrollPane scroll = new JScrollPane(panel);
        scroll.setBorder(null);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getVerticalScrollBar().setUnitIncrement(12);
        return scroll;
    }

    private Point viewportPosition(java.awt.Component component)
    {
        javax.swing.JViewport viewport = (javax.swing.JViewport)javax.swing.SwingUtilities.getAncestorOfClass(javax.swing.JViewport.class, component);
        return viewport == null ? null : viewport.getViewPosition();
    }

    private void restoreViewport(java.awt.Component component, Point position)
    {
        if (position == null) return;
        javax.swing.SwingUtilities.invokeLater(() -> {
            javax.swing.JViewport viewport = (javax.swing.JViewport)javax.swing.SwingUtilities.getAncestorOfClass(javax.swing.JViewport.class, component);
            if (viewport == null) return;
            Dimension view = viewport.getViewSize();
            Dimension extent = viewport.getExtentSize();
            viewport.setViewPosition(new Point(Math.min(position.x, Math.max(0, view.width - extent.width)),
                Math.min(position.y, Math.max(0, view.height - extent.height))));
        });
    }

    private JPanel emptyState(String heading, String detail)
    {
        JPanel state = new JPanel();
        state.setLayout(new BoxLayout(state, BoxLayout.Y_AXIS));
        state.setBackground(CARD);
        state.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(EDGE), BorderFactory.createEmptyBorder(8, 8, 8, 8)));
        state.setAlignmentX(LEFT_ALIGNMENT);
        state.setMaximumSize(new Dimension(Integer.MAX_VALUE, 76));
        JLabel title = new JLabel(heading);
        title.setForeground(GOLD);
        title.setFont(title.getFont().deriveFont(Font.BOLD, 12f));
        title.setAlignmentX(LEFT_ALIGNMENT);
        JLabel hint = new JLabel("<html><div style='width:150px'>" + escape(detail) + "</div></html>");
        style(hint);
        hint.setAlignmentX(LEFT_ALIGNMENT);
        state.add(title);
        state.add(Box.createVerticalStrut(3));
        state.add(hint);
        return state;
    }

    private JPanel foldoutSection(String title)
    {
        JPanel section = new JPanel();
        section.setLayout(new BoxLayout(section, BoxLayout.Y_AXIS));
        section.setBackground(getBackground());
        section.setAlignmentX(LEFT_ALIGNMENT);
        JButton toggle = new ThemedButton("▾  " + title);
        toggle.setHorizontalAlignment(SwingConstants.LEFT);
        toggle.setAlignmentX(LEFT_ALIGNMENT);
        toggle.setMaximumSize(new Dimension(Integer.MAX_VALUE, 29));
        JPanel body = new JPanel();
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setBackground(getBackground());
        body.setAlignmentX(LEFT_ALIGNMENT);
        toggle.addActionListener(e -> {
            body.setVisible(!body.isVisible());
            toggle.setText((body.isVisible() ? "▾  " : "▸  ") + title);
            section.revalidate();
            section.repaint();
        });
        section.add(toggle);
        section.add(body);
        section.putClientProperty("foldoutBody", body);
        return section;
    }

    private JPanel foldoutBody(JPanel section)
    {
        return (JPanel)section.getClientProperty("foldoutBody");
    }

    void setFeedback(String message)
    {
        feedback.setText(message == null || message.isEmpty() ? " " : message);
        feedback.setForeground(message == null || message.isEmpty() ? MUTED : GOLD);
    }

    private void setActionsEnabled(boolean value)
    {
        connected = value;
        for (JButton button : actionButtons) button.setEnabled(value && !Boolean.FALSE.equals(button.getClientProperty("requiresLocation"))
            && (!Boolean.TRUE.equals(button.getClientProperty("requiresEventPermission")) || canCreateEvents));
    }

    private void preview(String kind)
    {
        previewOutput.removeAll();
        String sample;
        switch (kind)
        {
            case "Invite alert":
                sample = "<b>Vorkath trip</b> by Demo clanmate<br>World 317 · Need one more";
                if (invitePopupsEnabled.getAsBoolean())
                {
                    ClanInvite demo = new ClanInvite();
                    demo.id = -1; demo.host = "Demo clanmate"; demo.boss = "Vorkath trip";
                    demo.note = "World 317 · Need one more";
                    previewInviteAlert.accept(demo);
                    setFeedback("Demo alert shown on game screen");
                }
                else setFeedback("Alert off; invite stays in panel");
                break;
            case "Drop": sample = "<b>Demo clanmate</b> · drop<br>Received a rare boss drop!"; break;
            case "Death": sample = "<b>Demo clanmate</b> · death<br>Died at the boss. Going again?"; break;
            case "Clue": sample = "<b>Demo clanmate</b> · clue<br>Completed an elite clue scroll."; break;
            case "Member and party": sample = "<b>Demo clanmate</b> · Online<br>World 317 · 3200, 3200<br><br><b>Vorkath team</b> (2 members)"; break;
            default: sample = "<b>Demo clanmate</b> · update<br>Ready for a boss trip tonight.";
        }
        JLabel card = new JLabel("<html><div style='width:165px'>" + sample + "</div></html>");
        style(card);
        previewOutput.add(card);
        previewOutput.revalidate();
        previewOutput.repaint();
    }

    void setActivity(List<ClanActivity> entries)
    {
        dashboardActivity = new ArrayList<>(entries);
        renderActivity();
        refreshDashboard();
    }

    private void renderActivity()
    {
        Point scrollPosition = viewportPosition(activity);
        activity.removeAll();
        for (ClanActivity entry : dashboardActivity.subList(0, Math.min(feedDisplayMax, dashboardActivity.size())))
        {
            JPanel row = card(); row.setLayout(new BorderLayout(4, 2));
            JPanel text = new JPanel(); text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS)); text.setOpaque(false);
            JLabel title = new JLabel(escape(entry.kind == null ? "CLAN UPDATE" : entry.kind.toUpperCase(java.util.Locale.ROOT)) + " · " + escape(entry.name));
            title.setForeground(GOLD); title.setFont(title.getFont().deriveFont(Font.BOLD, 10f)); title.setAlignmentX(LEFT_ALIGNMENT);
            JLabel message = new JLabel("<html><div style='width:145px'>" + escape(entry.message) + "</div></html>"); style(message); message.setAlignmentX(LEFT_ALIGNMENT);
            text.add(title); text.add(Box.createVerticalStrut(3)); text.add(message);
            if (entry.createdAt != null && !entry.createdAt.isEmpty()) { JLabel time = new JLabel(feedTime(entry.createdAt)); time.setForeground(MUTED); time.setFont(time.getFont().deriveFont(10f)); text.add(time); }
            row.add(text, BorderLayout.CENTER);
            if (canModerateFeed) { JButton remove = new ThemedButton("×"); remove.setToolTipText("Remove this clan update"); remove.addActionListener(e -> postActivityAction.accept("moderate_remove", Integer.toString(entry.id))); row.add(remove, BorderLayout.EAST); }
            row.setAlignmentX(LEFT_ALIGNMENT); row.setMaximumSize(new Dimension(Integer.MAX_VALUE, Math.max(50, row.getPreferredSize().height)));
            activity.add(row);
        }
        if (dashboardActivity.isEmpty()) activity.add(emptyState("No clan updates yet", "Automatic clan posts will appear here."));
        activity.revalidate(); activity.repaint();
        restoreViewport(activity, scrollPosition);
    }

    void setPolls(List<ClanPoll> entries, boolean manager)
    {
        Point scrollPosition = viewportPosition(pollsPanel);
        clanPolls = new ArrayList<>(entries); pollsPanel.removeAll();
        if (manager)
        {
            JButton create = new ThemedButton("Create poll"); create.addActionListener(e -> {
                String question=javax.swing.JOptionPane.showInputDialog(this,"Poll question:"); if(question==null||question.trim().isEmpty())return;
                String raw=javax.swing.JOptionPane.showInputDialog(this,"Enter 2–6 options separated by commas:"); if(raw==null)return;
                String[] values=raw.split(","); if(values.length<2||values.length>6){setFeedback("Enter between 2 and 6 options");return;}
                com.google.gson.JsonObject input=new com.google.gson.JsonObject(); input.addProperty("question",question.trim()); com.google.gson.JsonArray choices=new com.google.gson.JsonArray(); for(String value:values)choices.add(value.trim()); input.add("options",choices); setFeedback("Creating poll…"); postActivityAction.accept("poll_create",input.toString());
            }); create.setEnabled(connected); pollsPanel.add(create);
        }
        for(ClanPoll poll:clanPolls)
        {
            JPanel card=card(); card.setLayout(new BoxLayout(card,BoxLayout.Y_AXIS));
            JLabel question=new JLabel("<html><div style='width:150px'><b>"+escape(poll.question)+"</b><br>By "+escape(poll.creator)+(poll.closed?" · CLOSED":" · OPEN")+"</div></html>"); style(question); card.add(question);
            int totalVotes = poll.options == null ? 0 : poll.options.stream().mapToInt(option -> option.votes).sum();
            if(poll.options!=null)for(ClanPoll.Option option:poll.options){
                int percent = totalVotes == 0 ? 0 : option.votes * 100 / totalVotes;
                JButton vote=new ThemedButton((option.id == (poll.myVote == null ? -1 : poll.myVote) ? "✓ " : "") + option.text+" · "+option.votes+" ("+percent+"%)");
                vote.setAlignmentX(LEFT_ALIGNMENT); vote.setEnabled(connected&&!poll.closed); vote.setToolTipText("Vote for " + option.text + " · " + percent + "% of " + totalVotes + " votes");
                vote.addActionListener(e->{setFeedback("Vote sent…");postActivityAction.accept("poll_vote:"+poll.id,Integer.toString(option.id));}); card.add(vote);
                javax.swing.JProgressBar bar = new javax.swing.JProgressBar(0, 100); bar.setValue(percent); bar.setStringPainted(false); bar.setForeground(option.id == (poll.myVote == null ? -1 : poll.myVote) ? TEAL : EDGE); bar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 5)); card.add(bar);
            }
            if(manager&&!poll.closed){JButton close=new ThemedButton("Close poll");close.setAlignmentX(LEFT_ALIGNMENT);close.addActionListener(e->{setFeedback("Closing poll…");postActivityAction.accept("poll_close:"+poll.id,"");});card.add(close);}
            pollsPanel.add(card); pollsPanel.add(Box.createVerticalStrut(5));
        }
        if (clanPolls.isEmpty()) pollsPanel.add(emptyState("No clan polls yet", "A clan poll will appear here when one is created."));
        pollsPanel.revalidate(); pollsPanel.repaint();
        restoreViewport(pollsPanel, scrollPosition);
    }

    void setDrops(List<ClanDrop> entries)
    {
        weeklyDrops = new ArrayList<>(entries);
        renderDrops();
        refreshDashboard();
    }

    private void renderDrops()
    {
        Point scrollPosition = viewportPosition(dropRows);
        dropRows.removeAll();
        int shown = 0;
        for (ClanDrop drop : weeklyDrops)
        {
            JPanel row = card(); row.setLayout(new BoxLayout(row, BoxLayout.Y_AXIS));
            JLabel item = new JLabel("<html><div style='width:155px'><b>" + escape(drop.itemName) + "</b></div></html>");
            item.setForeground(GOLD); item.setFont(item.getFont().deriveFont(Font.BOLD, 13f)); item.setAlignmentX(LEFT_ALIGNMENT);
            JLabel value = new JLabel(formatGp(drop.valueGp) + (drop.quantity > 1 ? " · ×" + drop.quantity : "")); style(value); value.setAlignmentX(LEFT_ALIGNMENT);
            JLabel owner = new JLabel("" + escape(drop.name) + " · " + escape(drop.source)); style(owner); owner.setAlignmentX(LEFT_ALIGNMENT);
            row.add(item); row.add(value); row.add(owner);
            if (drop.createdAt != null && !drop.createdAt.isEmpty()) { JLabel time = new JLabel(feedTime(drop.createdAt)); time.setForeground(MUTED); time.setFont(time.getFont().deriveFont(10f)); time.setAlignmentX(LEFT_ALIGNMENT); row.add(time); }
            row.setAlignmentX(LEFT_ALIGNMENT); row.setMaximumSize(new Dimension(Integer.MAX_VALUE, row.getPreferredSize().height));
            dropRows.add(row);
            if (++shown == feedDisplayMax) break;
        }
        if (shown == 0)
        {
            dropRows.add(emptyState("No valuable drops yet", "Drops over the clan threshold show up here automatically."));
        }
        dropRows.revalidate(); dropRows.repaint();
        restoreViewport(dropRows, scrollPosition);
    }

    private static String formatGp(long amount)
    {
        return String.format(java.util.Locale.UK, "%,d gp", amount);
    }

    private static String feedTime(String value)
    {
        try { return Instant.parse(value).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("d MMM · HH:mm")); }
        catch (RuntimeException ignored) { return value; }
    }

    void setInvites(List<ClanInvite> entries)
    {
        Point scrollPosition = viewportPosition(invites);
        dashboardInvites = new ArrayList<>(entries);
        invites.removeAll();
        actionButtons.removeIf(button -> button.getClientProperty("inviteAction") != null);
        for (ClanInvite entry : entries)
        {
            JPanel row = card();
            row.setLayout(new BorderLayout(0, 4));
            row.setAlignmentX(LEFT_ALIGNMENT);
            String accepted = entry.accepted == null || entry.accepted.isEmpty() ? "None" : escape(String.join(", ", entry.accepted));
            String declined = entry.declined == null || entry.declined.isEmpty() ? "None" : escape(String.join(", ", entry.declined));
            int acceptedCount = entry.accepted == null ? 0 : entry.accepted.size();
            int declinedCount = entry.declined == null ? 0 : entry.declined.size();
            String expiry = "";
            try { expiry = "<br>Expires " + escape(LocalDateTime.parse(entry.expiresAt.replace(' ', 'T')).atZone(java.time.ZoneOffset.UTC).withZoneSameInstant(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("d MMM, HH:mm"))); }
            catch (RuntimeException ignored) { }
            JLabel label = new JLabel("<html><div style='width:140px'><b>" + escape(entry.boss) + "</b> by " + escape(entry.host)
                + (entry.note == null || entry.note.isEmpty() ? "" : "<br>" + escape(entry.note))
                + expiry
                + "<br><font color='#9bd39b'>Going (" + acceptedCount + "): " + accepted + "</font>"
                + "<br><font color='#b8aeb0'>Declined (" + declinedCount + "): " + declined + "</font></div></html>");
            style(label); row.add(label, BorderLayout.CENTER);
            JPanel buttons = new JPanel(); buttons.setBackground(CARD);
            if (entry.response == null)
            {
                JButton accept = new ThemedButton(entry.partyId == null ? "Accept" : "Accept & join"); accept.addActionListener(e -> { setFeedback("Accepting invite…"); respond.accept(entry.id, "accepted"); }); accept.putClientProperty("inviteAction", true); accept.setEnabled(connected); actionButtons.add(accept); buttons.add(accept);
                JButton decline = new ThemedButton("Decline"); decline.addActionListener(e -> { setFeedback("Declining invite…"); respond.accept(entry.id, "declined"); }); decline.putClientProperty("inviteAction", true); decline.setEnabled(connected); actionButtons.add(decline); buttons.add(decline);
            }
            else { JLabel responseLabel = new JLabel("accepted".equals(entry.response) ? "Accepted" : "Declined"); style(responseLabel); buttons.add(responseLabel); }
            row.add(buttons, BorderLayout.SOUTH); invites.add(row);
            row.setMaximumSize(new Dimension(Integer.MAX_VALUE, row.getPreferredSize().height));
            invites.add(Box.createVerticalStrut(6));
        }
        if (entries.isEmpty()) invites.add(emptyState("No active invites", "Boss and activity invites from your clan will appear here."));
        invites.revalidate(); invites.repaint();
        restoreViewport(invites, scrollPosition);
        refreshDashboard();
    }

    private String escape(String text)
    {
        return text == null ? "" : text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private BiConsumer<Integer, JLabel> gearIcons;
    private int inspectedMember;
    private javax.swing.Timer gearExpiry;
    private java.util.List<Object> partyLayout;
    private JPanel openGearGrid;

    private java.util.List<Object> partyLayout(ActiveParty party)
    {
        java.util.List<Object> layout = new java.util.ArrayList<>();
        java.util.Collections.addAll(layout, connected, inspectedMember, party.id, party.name, party.myMemberId,
            party.ownerId, party.myRole, party.myReady, party.isOwner, party.readyCheckStarted, party.joinCode,
            party.rallyWorld, party.rallyX, party.rallyY, party.rallyPlane);
        if (party.members != null) for (ActiveParty.Member m : party.members) {
            java.util.Collections.addAll(layout, m.id, m.name, m.role, m.ready, m.world, m.x, m.y, m.plane,
                m.live != null && m.live.equipment != null);
        }
        return layout;
    }

    void setGearIcons(BiConsumer<Integer, JLabel> loader) { gearIcons = loader; }

    private JPanel equipmentGrid(ActiveParty.LiveState live)
    {
        String[] slots = {null, "HEAD", null, "CAPE", "AMULET", "AMMO", "WEAPON", "BODY", "SHIELD",
            null, "LEGS", null, "GLOVES", "BOOTS", "RING"};
        JPanel grid = new JPanel(new GridLayout(5, 3, 2, 2));
        openGearGrid = grid;
        grid.setOpaque(false);
        for (String slot : slots) {
            JLabel tile = equipmentTile(slot, live);
            grid.add(tile);
        }
        JPanel center = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.CENTER, 0, 3));
        center.setOpaque(false);
        center.add(grid);
        return center;
    }

    private void updateEquipment(JPanel grid, ActiveParty.LiveState live)
    {
        boolean changed = false;
        for (int i = 0; i < grid.getComponentCount(); i++) {
            JLabel tile = (JLabel)grid.getComponent(i);
            String slot = (String)tile.getClientProperty("slot");
            if (slot == null) continue;
            Integer id = live.equipmentIds == null ? null : live.equipmentIds.get(slot);
            if (java.util.Objects.equals(tile.getClientProperty("itemId"), id)
                && java.util.Objects.equals(tile.getClientProperty("itemName"), live.equipment.get(slot))) continue;
            grid.remove(i);
            grid.add(equipmentTile(slot, live), i);
            changed = true;
        }
        if (changed) { grid.revalidate(); grid.repaint(); }
    }

    private JLabel equipmentTile(String slot, ActiveParty.LiveState live)
    {
        JLabel tile = new JLabel("", SwingConstants.CENTER);
        tile.setPreferredSize(new Dimension(37, 32));
        if (slot != null) {
            tile.putClientProperty("slot", slot);
            String name = live.equipment.get(slot);
            Integer id = live.equipmentIds == null ? null : live.equipmentIds.get(slot);
            String title = slot.charAt(0) + slot.substring(1).toLowerCase(java.util.Locale.ROOT);
            tile.setOpaque(true);
            tile.setBackground(new Color(29, 41, 51));
            tile.setBorder(BorderFactory.createLineBorder(EDGE));
            tile.putClientProperty("itemId", id);
            tile.putClientProperty("itemName", name);
            tile.setToolTipText(title + " · " + (name == null ? "Empty" : name));
            if (id != null && gearIcons != null) gearIcons.accept(id, tile);
            else {
                tile.setText(title);
                tile.setFont(tile.getFont().deriveFont(9f));
                tile.setForeground(name == null ? MUTED : GOLD);
            }
        }
        return tile;
    }

    void setParties(List<ClanParty> roster, ActiveParty active)
    {
        Point scrollPosition = viewportPosition(parties);
        if (gearExpiry != null) gearExpiry.stop();
        if (active == null || dashboardParty == null || dashboardParty.id != active.id || active.members == null
            || active.members.stream().noneMatch(m -> m.id == inspectedMember && m.live != null && m.live.equipment != null))
            inspectedMember = 0;
        dashboardParty = active;
        java.util.List<Object> layout = active == null ? null : partyLayout(active);
        boolean reuse = layout != null && layout.equals(partyLayout);
        partyLayout = layout;
        if (inspectedMember != 0 && active != null) {
            ActiveParty.Member inspected = active.members.stream().filter(m -> m.id == inspectedMember).findFirst().get();
            if (reuse && openGearGrid != null) updateEquipment(openGearGrid, inspected.live);
        }
        if (reuse) { restoreViewport(parties, scrollPosition); return; }
        openGearGrid = null;
        parties.removeAll();
        actionButtons.removeIf(button -> button.getClientProperty("partyAction") != null);
        boolean inParty = active != null;
        createPartyButton.setVisible(!inParty);
        joinCodeButton.setVisible(!inParty);
        partyActions.setVisible(!inParty);
        partyTitle.setText(inParty ? "<html><div style='width:175px'>" + escape(active.name) + "</div></html>" : "FIND A PARTY");
        if (inParty)
        {
            int count = active.members == null ? 0 : active.members.size();
            int readyCount = active.members == null ? 0 : (int)active.members.stream().filter(member -> member.ready).count();
            JLabel summary = new JLabel(active.readyCheckStarted
                ? "READY CHECK  " + readyCount + "/" + count
                : "PARTY MEMBERS  " + count);
            summary.setForeground(active.readyCheckStarted ? new Color(255, 190, 95) : GOLD);
            summary.setFont(summary.getFont().deriveFont(Font.BOLD, 13f));
            summary.setAlignmentX(LEFT_ALIGNMENT);
            parties.add(summary);
            parties.add(Box.createVerticalStrut(8));
            if (active.members != null)
                for (ActiveParty.Member member : active.members)
                {
                    JPanel row = new JPanel(new BorderLayout(7, 0));
                    row.setBackground(new Color(39, 53, 66));
                    row.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(EDGE), BorderFactory.createEmptyBorder(5, 7, 5, 7)));
                    row.setAlignmentX(LEFT_ALIGNMENT);
                    row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 70));
                    JLabel status = new JLabel(active.readyCheckStarted ? (member.ready ? "✓" : "✕") : "•", SwingConstants.CENTER);
                    status.setFont(status.getFont().deriveFont(Font.BOLD, 23f));
                    status.setForeground(active.readyCheckStarted
                        ? (member.ready ? new Color(85, 221, 118) : new Color(240, 91, 91)) : GOLD);
                    status.setPreferredSize(new Dimension(26, 26));
                    row.add(status, BorderLayout.WEST);
                    JPanel details = new JPanel();
                    details.setLayout(new BoxLayout(details, BoxLayout.Y_AXIS));
                    details.setOpaque(false);
                    JLabel person = new JLabel(member.name);
                    person.setFont(person.getFont().deriveFont(Font.BOLD, 15f));
                    person.setForeground(Color.WHITE);
                    details.add(person);
                    JLabel place = new JLabel(ClanPlaceNames.describe(member));
                    place.setFont(place.getFont().deriveFont(Font.PLAIN, 11f));
                    place.setForeground(MUTED);
                    details.add(place);
                    row.add(details, BorderLayout.CENTER);
                    JLabel role = new JLabel(member.role == null ? "MEMBER" : member.role.toUpperCase(java.util.Locale.ROOT));
                    role.setFont(role.getFont().deriveFont(Font.BOLD, 9f));
                    role.setForeground("admin".equals(member.role) || "creator".equals(member.role) ? GOLD : MUTED);
                    details.add(role);
                    JButton map = new ThemedButton("Map");
                    compactPartyButton(map, 42);
                    map.setToolTipText(member.x == null || member.y == null ? "Location is not shared" : "Show " + member.name + " on the world map");
                    map.putClientProperty("requiresLocation", member.x != null && member.y != null);
                    map.setEnabled(connected && member.x != null && member.y != null);
                    map.addActionListener(e -> showPartyMemberOnMap.accept(member));
                    map.putClientProperty("partyAction", true); actionButtons.add(map);
                    row.add(map, BorderLayout.EAST);
                    boolean canRemove = member.id != active.myMemberId && member.id != active.ownerId
                        && (active.isOwner || ("admin".equals(active.myRole) && "member".equals(member.role)));
                    if (canRemove)
                    {
                        JButton manage = new ThemedButton("⋯");
                        compactPartyButton(manage, 26);
                        manage.setToolTipText("Manage " + member.name);
                        manage.addActionListener(e -> {
                            JPopupMenu menu = new JPopupMenu();
                            if (active.isOwner)
                            {
                                JMenuItem roleAction = new JMenuItem("admin".equals(member.role) ? "Remove admin" : "Make admin");
                                roleAction.addActionListener(click -> togglePartyAdmin.accept(active.id, member));
                                menu.add(roleAction);
                            }
                            JMenuItem remove = new JMenuItem("Remove from party");
                            remove.addActionListener(click -> removePartyMember.accept(active.id, member));
                            menu.add(remove);
                            menu.show(manage, 0, manage.getHeight());
                        });
                        manage.putClientProperty("partyAction", true); manage.setEnabled(connected); actionButtons.add(manage);
                        JPanel memberActions = new JPanel(new GridLayout(1, 2, 2, 0));
                        memberActions.setOpaque(false); memberActions.add(manage); memberActions.add(map);
                        row.add(memberActions, BorderLayout.EAST);
                    }
                    if (member.live != null && member.live.equipment != null) {
                        boolean expanded = inspectedMember == member.id;
                        JButton gear = new ThemedButton(expanded ? "Hide equipment" : "Show equipment");
                        gear.setToolTipText(member.fresh() ? "Equipment snapshot is current" : "Showing last shared equipment snapshot");
                        gear.addActionListener(e -> {
                            inspectedMember = expanded ? 0 : member.id;
                            setParties(roster, dashboardParty);
                        });
                        JPanel inspection = new JPanel(new BorderLayout());
                        inspection.setOpaque(false);
                        inspection.add(gear, BorderLayout.NORTH);
                        if (!member.fresh()) { JLabel stale = new JLabel("Last shared snapshot · may be out of date"); style(stale); inspection.add(stale, BorderLayout.SOUTH); }
                        if (expanded) {
                            inspection.add(equipmentGrid(member.live), BorderLayout.CENTER);
                        }
                        row.add(inspection, BorderLayout.SOUTH);
                        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, row.getPreferredSize().height));
                    }
                    parties.add(row);
                    parties.add(Box.createVerticalStrut(5));
                }
            JLabel rally = new JLabel("RALLY  " + (active.rallyX == null ? "Not set" : ClanPlaceNames.describe(active.rallyWorld, active.rallyX, active.rallyY)));
            rally.setForeground(GOLD);
            rally.setAlignmentX(LEFT_ALIGNMENT);
            parties.add(Box.createVerticalStrut(7));
            parties.add(rally);
            JLabel pingHint = new JLabel("<html><div style='width:165px'>Right-click the world map to ping your party.</div></html>");
            style(pingHint); pingHint.setAlignmentX(LEFT_ALIGNMENT); parties.add(pingHint);
            if (active.rallyX != null && active.rallyY != null)
            {
                JButton showRally = new ThemedButton("Show rally on map");
                showRally.addActionListener(e -> showRallyOnMap.accept(active));
                showRally.putClientProperty("partyAction", true); showRally.setEnabled(connected); actionButtons.add(showRally); parties.add(showRally);
            }
            if (active.isOwner || "admin".equals(active.myRole))
            {
                JButton chooseRally = new ThemedButton("Choose rally on map");
                chooseRally.addActionListener(e -> beginRallyPick.accept(active.id));
                chooseRally.putClientProperty("partyAction", true); chooseRally.setEnabled(connected); actionButtons.add(chooseRally); parties.add(chooseRally);
                if (active.rallyX != null)
                {
                    JButton clearRally = new ThemedButton("Clear rally");
                    clearRally.addActionListener(e -> clearRallyPoint.accept(active.id));
                    clearRally.putClientProperty("partyAction", true); clearRally.setEnabled(connected); actionButtons.add(clearRally); parties.add(clearRally);
                }
            }
            JLabel code = new JLabel("JOIN CODE  " + (active.joinCode == null ? "" : active.joinCode));
            code.setForeground(MUTED);
            code.setFont(code.getFont().deriveFont(Font.BOLD, 12f));
            code.setAlignmentX(LEFT_ALIGNMENT);
            parties.add(Box.createVerticalStrut(8));
            parties.add(code);
            JButton copyCode = new ThemedButton("Copy join code");
            copyCode.setToolTipText("Copy the party join code to your clipboard");
            copyCode.addActionListener(e -> {
                if (active.joinCode != null && !active.joinCode.isEmpty()) {
                    java.awt.Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new java.awt.datatransfer.StringSelection(active.joinCode), null);
                    setFeedback("Party code copied");
                }
            });
            parties.add(copyCode);
            parties.add(Box.createVerticalStrut(8));
            JButton leave = new ThemedButton("Leave party");
            leave.addActionListener(e -> {
                if (javax.swing.JOptionPane.showConfirmDialog(this, "Leave " + active.name + "?", "Leave party", javax.swing.JOptionPane.YES_NO_OPTION) == javax.swing.JOptionPane.YES_OPTION)
                    leaveParty.accept(active.id);
            });
            leave.putClientProperty("partyAction", true); leave.setEnabled(connected); actionButtons.add(leave); parties.add(leave);
            if (active.isOwner || "admin".equals(active.myRole))
            {
                JButton check = new ThemedButton("Start ready check");
                check.addActionListener(e -> startPartyReadyCheck.accept(active.id));
                check.putClientProperty("partyAction", true); check.setEnabled(connected); actionButtons.add(check); parties.add(check);
            }
            if (active.readyCheckStarted)
            {
                // The on-screen ready box is the primary control; this also works from the panel.
                JButton ready = new ThemedButton("Toggle ready");
                ready.addActionListener(e -> setPartyReady.accept(active.id, !active.myReady));
                ready.putClientProperty("partyAction", true); ready.setEnabled(connected); actionButtons.add(ready); parties.add(ready);
            }
            parties.revalidate(); parties.repaint();
            restoreViewport(parties, scrollPosition);
            refreshDashboard();
            return;
        }
        for (ClanParty entry : roster)
        {
            JPanel row = new JPanel(new BorderLayout(2, 4));
            row.setBackground(CARD);
            row.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(EDGE), BorderFactory.createEmptyBorder(5, 6, 5, 6)));
            row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 58));
            JLabel label = new JLabel("<html><b>" + escape(entry.name) + "</b> · " + entry.memberCount + " members</html>");
            style(label);
            row.add(label, BorderLayout.NORTH);
            JButton join = new ThemedButton("Join");
            compactPartyButton(join, 43);
            join.putClientProperty("partyAction", true); join.setEnabled(connected); actionButtons.add(join);
            join.addActionListener(e -> { setFeedback("Joining party…"); joinParty.accept(entry.id); });
            JPanel actions = new JPanel(new GridLayout(1, 3, 2, 0));
            actions.setBackground(CARD);
            actions.add(join);
            JButton leave = new ThemedButton("Leave");
            compactPartyButton(leave, 47);
            leave.putClientProperty("partyAction", true); leave.setEnabled(connected); actionButtons.add(leave);
            leave.addActionListener(e -> leaveParty.accept(entry.id));
            actions.add(leave);
            JButton remove = new ThemedButton("×");
            compactPartyButton(remove, 24);
            remove.setToolTipText("Remove this party from your list");
            remove.putClientProperty("partyAction", true); remove.setEnabled(connected); actionButtons.add(remove);
            remove.addActionListener(e -> leaveParty.accept(-entry.id));
            actions.add(remove);
            row.add(actions, BorderLayout.SOUTH);
            parties.add(row);
        }
        if (roster.isEmpty()) {
            parties.add(emptyState("No parties yet", "Create a party or join with a code to group up."));
            JButton create = new ThemedButton("Create your first party");
            create.setAlignmentX(LEFT_ALIGNMENT); create.setEnabled(connected);
            create.addActionListener(e -> createPartyButton.doClick());
            parties.add(create);
        }
        parties.revalidate(); parties.repaint();
        restoreViewport(parties, scrollPosition);
        refreshDashboard();
    }


    private void compactPartyButton(JButton button, int width)
    {
        Dimension size = new Dimension(width, 22);
        button.setPreferredSize(size);
        button.setMinimumSize(size);
        button.setMaximumSize(size);
        button.setMargin(new java.awt.Insets(0, 2, 0, 2));
        button.setFont(button.getFont().deriveFont(11f));
    }

    private boolean dashboardRefreshQueued;
    private void refreshDashboard()
    {
        if (dashboardRefreshQueued) return;
        dashboardRefreshQueued = true;
        javax.swing.SwingUtilities.invokeLater(() -> {
            dashboardRefreshQueued = false;
            rebuildDashboard();
        });
    }

    private void rebuildDashboard()
    {
        dashboard.removeAll();
        actionButtons.removeIf(button -> button.getClientProperty("dashboardAction") != null);

        JPanel partyCard = dashboardCard("CURRENT PARTY");
        if (dashboardParty == null) { dashboardLine(partyCard, "You are not in a party."); dashboardAction(partyCard, "Create a party", () -> createPartyButton.doClick()); }
        else
        {
            ActiveParty party = dashboardParty;
            dashboardLine(partyCard, "<b>" + escape(party.name) + "</b>");
            int memberCount = party.members == null ? 0 : party.members.size();
            int readyCount = party.members == null ? 0 : (int)party.members.stream().filter(member -> member.ready).count();
            dashboardLine(partyCard, party.readyCheckStarted ? "Ready check: " + readyCount + "/" + memberCount : "Members: " + memberCount);
            if (party.members != null)
                for (ActiveParty.Member member : party.members)
                    dashboardLine(partyCard, (party.readyCheckStarted
                        ? (member.ready ? "<font color='#55dd76'>✓</font> " : "<font color='#f05b5b'>✕</font> ") : "• ")
                        + "<b>" + escape(member.name) + "</b>");
        ClanEvent currentEvent = dashboardEvents.stream().filter(event -> event.joined || event.participating).findFirst().orElse(null);
        if (currentEvent != null) dashboardLine(partyCard, "<b>Event:</b> " + escape(currentEvent.title) + (currentEvent.bossEvent ? " · " + escape(currentEvent.bossTarget) : ""));
            dashboardLine(partyCard, "Code: <b>" + escape(party.joinCode) + "</b>");
            if (party.isOwner || "admin".equals(party.myRole)) dashboardAction(partyCard, "Start ready check", () -> startPartyReadyCheck.accept(party.id));
            if (party.readyCheckStarted)
                dashboardAction(partyCard, party.myReady ? "Mark not ready" : "Mark ready", () -> setPartyReady.accept(party.id, !party.myReady));
        }
        dashboardLink(partyCard, "Open Parties", "Parties");
        dashboard.add(partyCard);
        dashboard.add(Box.createVerticalStrut(8));

        JPanel eventCard = dashboardCard("UPCOMING EVENTS");
        if (dashboardEvents.isEmpty()) { dashboardLine(eventCard, "No upcoming events."); if (canCreateEvents) dashboardAction(eventCard, "Create an event", () -> newEventButton.doClick()); }
        for (int i = 0; i < Math.min(3, dashboardEvents.size()); i++)
        {
            ClanEvent event = dashboardEvents.get(i);
            String start;
            try { start = Instant.parse(event.startsAt).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("d MMM, HH:mm")); }
            catch (RuntimeException ex) { start = event.startsAt == null ? "" : event.startsAt; }
            dashboardLine(eventCard, "<b>" + escape(event.title) + "</b><br>" + escape(start) + " · " + event.attendeeCount + "/" + event.capacity);
        }
        dashboardLink(eventCard, "Open Events", "Events");
        dashboard.add(eventCard);
        dashboard.add(Box.createVerticalStrut(8));

        JPanel dropsCard = dashboardCard("DROP OF THE WEEK");
        if (weeklyDrops.isEmpty()) dashboardLine(dropsCard, "No valuable drops in the last seven days.");
        for (int i = 0; i < Math.min(3, weeklyDrops.size()); i++)
        {
            ClanDrop drop = weeklyDrops.get(i);
            dashboardLine(dropsCard, "<b>" + escape(drop.itemName) + "</b> · " + formatGp(drop.valueGp) + "<br>" + escape(drop.name));
        }
        dashboardLink(dropsCard, "View weekly drops", "Feed");
        dashboard.add(dropsCard);
        dashboard.add(Box.createVerticalStrut(8));

        JPanel inviteCard = dashboardCard("BOSS INVITES");
        if (dashboardInvites.isEmpty()) { dashboardLine(inviteCard, "No active invites."); dashboardLink(inviteCard, "Invite the clan", "Invites"); }
        for (int i = 0; i < Math.min(2, dashboardInvites.size()); i++)
        {
            ClanInvite invite = dashboardInvites.get(i);
            dashboardLine(inviteCard, "<b>" + escape(invite.boss) + "</b><br>From " + escape(invite.host)
                + (invite.response == null ? " · Awaiting reply" : " · " + escape(invite.response)));
        }
        dashboardLink(inviteCard, "Open Invites", "Invites");
        dashboard.add(inviteCard);
        dashboard.add(Box.createVerticalStrut(8));

        JPanel feedCard = dashboardCard("RECENT ACTIVITY");
        if (dashboardActivity.isEmpty()) dashboardLine(feedCard, "No clan updates yet.");
        for (int i = 0; i < Math.min(3, dashboardActivity.size()); i++)
        {
            ClanActivity entry = dashboardActivity.get(i);
            dashboardLine(feedCard, "<b>" + escape(entry.name) + "</b> · " + escape(entry.kind) + "<br>" + escape(entry.message));
        }
        dashboardLink(feedCard, "Open Feed", "Feed");
        dashboard.add(feedCard);
        dashboard.add(Box.createVerticalStrut(8));

        JPanel pollsCard = dashboardCard("CLAN POLLS");
        if (clanPolls.isEmpty()) dashboardLine(pollsCard, "No active clan polls.");
        for (int i = 0; i < Math.min(2, clanPolls.size()); i++)
        {
            ClanPoll poll = clanPolls.get(i);
            dashboardLine(pollsCard, "<b>" + escape(poll.question) + "</b>" + (poll.closed ? " · Closed" : ""));
            ClanPoll.Option leader = poll.options == null ? null : poll.options.stream().max(java.util.Comparator.comparingInt(option -> option.votes)).orElse(null);
            int votes = poll.options == null ? 0 : poll.options.stream().mapToInt(option -> option.votes).sum();
            dashboardLine(pollsCard, (leader == null ? "No votes yet" : "Leading: " + escape(leader.text)) + " · " + votes + " votes");
        }
        dashboardLink(pollsCard, "Vote or manage polls", "Feed");
        dashboard.add(pollsCard);
        dashboard.revalidate();
        dashboard.repaint();
    }

    private JPanel dashboardCard(String heading)
    {
        JPanel panel = card();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));
        panel.add(sectionTitle(heading));
        panel.add(Box.createVerticalStrut(5));
        return panel;
    }

    private void dashboardLine(JPanel panel, String html)
    {
        JLabel line = new JLabel("<html><div style='width:165px'>" + html + "</div></html>");
        line.setForeground(MUTED);
        line.setFont(line.getFont().deriveFont(13f));
        line.setAlignmentX(LEFT_ALIGNMENT);
        panel.add(line);
        panel.add(Box.createVerticalStrut(5));
    }

    private void dashboardLink(JPanel panel, String text, String section)
    {
        JButton button = new ThemedButton(text);
        button.setAlignmentX(LEFT_ALIGNMENT);
        button.addActionListener(e -> {
            JToggleButton tab = navigationButtons.get(section);
            if (tab != null) tab.doClick();
        });
        panel.add(button);
    }

    private void dashboardAction(JPanel panel, String text, Runnable action)
    {
        JButton button = new ThemedButton(text);
        button.setAlignmentX(LEFT_ALIGNMENT);
        button.setEnabled(connected);
        button.putClientProperty("dashboardAction", true);
        actionButtons.add(button);
        button.addActionListener(e -> action.run());
        panel.add(button);
        panel.add(Box.createVerticalStrut(4));
    }

    private void promptCreateEvent()
    {
        LocalDateTime suggested = LocalDateTime.of(selectedCalendarDay, LocalDateTime.now().plusHours(1).toLocalTime()).withSecond(0).withNano(0);
        String defaultTime = suggested.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
        String[] formats = {"Boss of the Week", "Boss competition", "Boss trip", "Learner raid", "Skilling event", "Social event", "Custom"};
        String[] bosses = {"Abyssal Sire", "Alchemical Hydra", "Amoxliatl", "Araxxor",
            "Ahrim the Blighted", "Barrelchest", "Brutus", "Bryophyta", "Callisto", "Calvar'ion", "Cerberus", "Chaos Elemental",
            "Chaos Fanatic", "Commander Zilyana", "Corporeal Beast", "Crazy Archaeologist",
            "Dagannoth Prime", "Dagannoth Rex", "Dagannoth Supreme", "Dharok the Wretched", "Deranged Archaeologist",
            "Doom of Mokhaiotl", "Duke Sucellus", "Eclipse Moon", "General Graardor",
            "Giant Mole", "Grotesque Guardians", "Guthan the Infested", "Hespori", "The Hueycoatl", "Kalphite Queen",
            "Karil the Tainted", "King Black Dragon", "Kree'arra", "K'ril Tsutsaroth", "Leviathan", "Mimic",
            "Nex", "Nightmare", "Phantom Muspah", "Sarachnis", "Scorpia", "Scurrius",
            "Skotizo", "Spindel", "Tempoross", "The Gauntlet", "The Corrupted Gauntlet", "The Great Olm",
            "The Maiden of Sugadinti", "The Pestilent Bloat", "Nylocas Vasilias", "Sotetseg", "Xarpus",
            "Verzik Vitur", "Tekton", "Vasa Nistirio", "Vespula", "The Wardens",
            "Thermonuclear Smoke Devil", "TzKal-Zuk", "TzTok-Jad", "Vardorvis", "Venenatis",
            "Vet'ion", "Vorkath", "The Whisperer", "Wintertodt", "Yama", "Zalcano", "Zulrah",
            "Torag the Corrupted", "Verac the Defiled",
            "Other (type name)"};
        JComboBox<String> format = new JComboBox<>(formats);
        JComboBox<String> boss = new JComboBox<>(bosses);
        boss.setEditable(true);
        JTextField title = new JTextField("Zulrah Boss of the Week", 18);
        java.util.Date initialStart = java.util.Date.from(suggested.atZone(ZoneId.systemDefault()).toInstant());
        JSpinner start = new JSpinner(new javax.swing.SpinnerDateModel(initialStart, new java.util.Date(), null, java.util.Calendar.MINUTE));
        start.setEditor(new JSpinner.DateEditor(start, "yyyy-MM-dd HH:mm"));
        java.util.Set<Integer> capacityChoices = new java.util.TreeSet<>(java.util.Arrays.asList(2, 3, 5, 10, 15, 20, maxEventCapacity));
        capacityChoices.removeIf(limit -> limit > maxEventCapacity);
        JComboBox<Integer> capacity = new JComboBox<>(capacityChoices.toArray(new Integer[0]));
        capacity.setSelectedItem(Math.min(5, maxEventCapacity));
        JComboBox<Integer> days = new JComboBox<>(new Integer[]{1, 3, 7, 14, 30});
        days.setSelectedItem(7);
        JLabel capacityLabel = new JLabel("Player limit");
        JLabel startLabel = new JLabel("Start (local time)");
        JLabel daysLabel = new JLabel("Competition days");
        JLabel accessLabel = new JLabel("Who can take part");
        JComboBox<String> access = new JComboBox<>(new String[]{"Clan-wide (boss kills count without joining)",
            "Invite the whole clan (members accept to join)"});
        JPanel form = new JPanel(new GridLayout(0, 2, 6, 6));
        form.add(new JLabel("Event type")); form.add(format);
        form.add(new JLabel("Boss target")); form.add(boss);
        form.add(new JLabel("Event title")); form.add(title);
        form.add(startLabel); form.add(start);
        form.add(capacityLabel); form.add(capacity);
        form.add(daysLabel); form.add(days);
        form.add(accessLabel); form.add(access);
        Runnable updateFields = () -> {
            boolean competition = format.getSelectedIndex() <= 1;
            boolean clanWideCompetition = competition && access.getSelectedIndex() == 0;
            boss.setEnabled(competition); days.setEnabled(competition); daysLabel.setEnabled(competition);
            access.setEnabled(competition); accessLabel.setEnabled(competition);
            capacity.setEnabled(!clanWideCompetition); capacityLabel.setEnabled(!clanWideCompetition);
            capacity.setToolTipText(clanWideCompetition ? "Clan-wide events track every plugin member automatically" : null);
        };
        format.addActionListener(e -> {
            boolean competition = format.getSelectedIndex() <= 1;
            if ("Boss trip".equals(format.getSelectedItem())) title.setText("Boss trip");
            else if ("Learner raid".equals(format.getSelectedItem())) title.setText("Learner raid");
            else if ("Skilling event".equals(format.getSelectedItem())) title.setText("Skilling event");
            else if ("Social event".equals(format.getSelectedItem())) title.setText("Clan social");
            updateFields.run();
        });
        access.addActionListener(e -> updateFields.run());
        boss.addActionListener(e -> {
            if (format.getSelectedIndex() == 0 || format.getSelectedIndex() == 1)
                title.setText(boss.getSelectedItem() + " Boss of the Week");
        });
        format.setSelectedIndex(0);
        boss.setSelectedItem("Zulrah");
        updateFields.run();
        if (javax.swing.JOptionPane.showConfirmDialog(this, form, "Create clan event",
            javax.swing.JOptionPane.OK_CANCEL_OPTION, javax.swing.JOptionPane.PLAIN_MESSAGE) != javax.swing.JOptionPane.OK_OPTION) return;
        try
        {
            int playerLimit = (Integer)capacity.getSelectedItem();
            if (playerLimit < 2 || playerLimit > maxEventCapacity) throw new IllegalArgumentException();
            LocalDateTime localStart = LocalDateTime.ofInstant(((java.util.Date)start.getValue()).toInstant(), ZoneId.systemDefault());
            if (!localStart.isAfter(LocalDateTime.now())) throw new IllegalArgumentException();
            String startsAt = localStart.atZone(ZoneId.systemDefault()).toOffsetDateTime().format(DateTimeFormatter.ISO_OFFSET_DATE_TIME);
            boolean competition = format.getSelectedIndex() <= 1;
            String bossTarget = competition ? String.valueOf(boss.getSelectedItem()).trim() : "";
            createEvent.accept(new ClanEventDraft(title.getText().trim(), startsAt, playerLimit,
                bossTarget, competition ? (Integer)days.getSelectedItem() : 7,
                competition && access.getSelectedIndex() == 1 ? "invite" : "clan"));
            setFeedback("Creating event…");
        }
        catch (RuntimeException ex)
        {
            setFeedback("Check the event title, future start time, and player limit.");
            javax.swing.JOptionPane.showMessageDialog(this, "Enter a title, a future local start time, and a player limit from 2 to " + maxEventCapacity + ".", "Check event details", javax.swing.JOptionPane.WARNING_MESSAGE);
        }
    }

    void setEvents(List<ClanEvent> roster)
    {
        Point scrollPosition = viewportPosition(events);
        dashboardEvents = new ArrayList<>(roster);
        events.removeAll();
        actionButtons.removeIf(button -> button.getClientProperty("eventAction") != null);
        calendarEvents = new ArrayList<>(roster);
        List<ClanEvent> competitions = roster.stream().filter(event -> event.bossEvent && event.competitionEndsAt != null).collect(java.util.stream.Collectors.toList());
        refreshCalendar();
        List<ClanEvent> dayEvents = new ArrayList<>();
        for (ClanEvent event : roster)
        {
            try
            {
                LocalDate eventDay = Instant.parse(event.startsAt).atZone(ZoneId.systemDefault()).toLocalDate();
                if (eventDay.equals(selectedCalendarDay)) dayEvents.add(event);
            }
            catch (RuntimeException ignored) { }
        }
        for (ClanEvent event : dayEvents)
        {
            JPanel card = card();
            card.setLayout(new BorderLayout(0, 5));
            card.setAlignmentX(LEFT_ALIGNMENT);
            String localTime;
            try { localTime = Instant.parse(event.startsAt).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("dd MMM, HH:mm")); }
            catch (RuntimeException ex) { localTime = event.startsAt; }
            StringBuilder attendeeText = new StringBuilder();
            if (event.attendees != null)
                for (int i = 0; i < Math.min(5, event.attendees.size()); i++)
                {
                    ClanEvent.Attendee attendee = event.attendees.get(i);
                    if (attendeeText.length() > 0) attendeeText.append(", ");
                    attendeeText.append(attendee.name).append(attendee.ready ? " ✓" : "")
                        .append(event.bossEvent ? " · " + attendee.killCount + " KC" : "");
                }
            if (event.attendees != null && event.attendees.size() > 5)
                attendeeText.append(" +").append(event.attendees.size() - 5).append(" more");
            String attendance = event.bossEvent && event.clanWide ? "Clan-wide leaderboard · automatic KC tracking"
                : event.attendeeCount + "/" + event.capacity + " players";
            JLabel details = new JLabel("<html><div style='width:140px'><b>" + escape(event.title) + "</b><br>" + escape(localTime)
                + " · " + attendance + "<br>Host: " + escape(event.host)
                + (event.bossEvent ? "<br><b>" + escape(event.bossTarget) + " championship</b>" : "")
                + (event.bossEvent ? (event.clanWide ? "<br>Clan-wide · no signup needed" : "<br>Invite-only · accept to join")
                    : (event.clanWide ? "<br>Clan-wide event" : "<br>Invite-only · accept to join"))
                + (attendeeText.length() == 0 ? "" : "<br>Players: " + escape(attendeeText.toString())) + "</div></html>");
            style(details);
            card.add(details, BorderLayout.CENTER);
            JPanel controls = new JPanel();
            controls.setLayout(new BoxLayout(controls, BoxLayout.Y_AXIS));
            controls.setBackground(CARD);
            boolean automaticCompetition = event.bossEvent && event.clanWide;
            if (!automaticCompetition) {
                JButton signup = new ThemedButton(event.joined ? "Leave" : (event.invited ? "Accept invite" : "Join"));
                signup.setEnabled(connected && (event.joined || event.attendeeCount < event.capacity));
                signup.setAlignmentX(LEFT_ALIGNMENT); signup.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));
                signup.putClientProperty("eventAction", true); actionButtons.add(signup);
                signup.addActionListener(e -> { setFeedback(event.joined ? "Leaving event…" : "Joining event…"); eventMembership.accept(event.id, !event.joined); });
                controls.add(signup);
            }
            if (event.joined && event.readyCheckStarted && !automaticCompetition)
            {
                JButton ready = new ThemedButton(event.ready ? "Not ready" : "Ready");
                ready.setEnabled(connected);
                ready.setAlignmentX(LEFT_ALIGNMENT); ready.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));
                ready.putClientProperty("eventAction", true); actionButtons.add(ready);
                ready.addActionListener(e -> { setFeedback(event.ready ? "Updating ready status…" : "Marked ready…"); eventReady.accept(event.id, !event.ready); });
                controls.add(ready);
            }
            if (event.isHost)
            {
                JButton start = new ThemedButton(event.readyCheckStarted ? "Restart ready check" : "Start ready check");
                start.setEnabled(connected);
                start.addActionListener(e -> {
                    if (!event.readyCheckStarted || javax.swing.JOptionPane.showConfirmDialog(this,
                        "Restarting clears every member's ready status. Restart the check?", "Restart ready check",
                        javax.swing.JOptionPane.YES_NO_OPTION) == javax.swing.JOptionPane.YES_OPTION)
                    { setFeedback("Starting ready check…"); startReadyCheck.accept(event.id); }
                });
                start.putClientProperty("eventAction", true); actionButtons.add(start);
                start.setAlignmentX(LEFT_ALIGNMENT); start.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));
                controls.add(start);
            }
            if (canModerateEvents || event.isHost)
            {
                JButton cancel = new ThemedButton("Cancel event"); cancel.setEnabled(connected);
                cancel.putClientProperty("eventAction", true); actionButtons.add(cancel);
                cancel.addActionListener(e -> { if (javax.swing.JOptionPane.showConfirmDialog(this, "Cancel " + event.title + " for everyone?", "Cancel event", javax.swing.JOptionPane.YES_NO_OPTION) == javax.swing.JOptionPane.YES_OPTION) { setFeedback("Cancelling event…"); cancelEvent.accept(event.id); } });
                cancel.setAlignmentX(LEFT_ALIGNMENT); cancel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));
                controls.add(cancel);
            }
            card.add(controls, BorderLayout.SOUTH);
            events.add(card);
            events.add(Box.createVerticalStrut(5));
        }
        if (dayEvents.isEmpty()) events.add(emptyState("No events on " + selectedCalendarDay.format(DateTimeFormatter.ofPattern("d MMM")), "Choose another date or create an event."));
        if (!competitions.isEmpty()) addCompetitionLeaderboards(competitions);
        events.revalidate(); events.repaint();
        restoreViewport(events, scrollPosition);
        refreshDashboard();
    }

    private void addCompetitionLeaderboards(List<ClanEvent> competitions)
    {
        events.add(Box.createVerticalStrut(8));
        JPanel resultsSection = foldoutSection("EVENT LEADERBOARDS & RESULTS");
        events.add(resultsSection);
        JPanel resultsBody = foldoutBody(resultsSection);
        JLabel hint = new JLabel("Current standings and the last 30 days of results");
        style(hint);
        hint.setAlignmentX(LEFT_ALIGNMENT);
        resultsBody.add(hint);
        resultsBody.add(Box.createVerticalStrut(4));
        for (ClanEvent competition : competitions)
        {
            JPanel card = new JPanel();
            card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
            card.setBackground(CARD);
            card.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(TEAL), BorderFactory.createEmptyBorder(7, 8, 7, 8)));
            card.setAlignmentX(LEFT_ALIGNMENT);
            card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 230));
            JLabel heading = new JLabel("<html><b>" + escape(competition.title) + "</b><br>" + escape(competition.bossTarget) + " · "
                + (competition.completed ? "FINISHED" : competition.clanWide ? "CLAN WIDE" : "INVITE EVENT") + "</html>");
            style(heading);
            heading.setAlignmentX(LEFT_ALIGNMENT);
            card.add(heading);
            if (!competition.completed && competition.startsAt != null && competition.competitionEndsAt != null) {
                try {
                    long start = Instant.parse(competition.startsAt).toEpochMilli();
                    long end = Instant.parse(competition.competitionEndsAt).toEpochMilli();
                    long now = System.currentTimeMillis();
                    int progress = (int)Math.max(0, Math.min(100, (now - start) * 100 / Math.max(1, end - start)));
                    javax.swing.JProgressBar bar = new javax.swing.JProgressBar(0, 100);
                    bar.setValue(progress); bar.setStringPainted(true); bar.setString(progress + "% elapsed");
                    bar.setForeground(TEAL); bar.setAlignmentX(LEFT_ALIGNMENT); card.add(bar);
                } catch (RuntimeException ignored) { }
            }
            card.add(Box.createVerticalStrut(5));
            List<ClanEvent.Attendee> standings = competition.attendees == null
                ? new ArrayList<>() : new ArrayList<>(competition.attendees);
            standings.sort((a, b) -> Integer.compare(b.killCount, a.killCount));
            if (standings.isEmpty())
            {
                JLabel empty = new JLabel("No members registered yet");
                style(empty);
                empty.setAlignmentX(LEFT_ALIGNMENT);
                card.add(empty);
            }
            else
            {
                int limit = Math.min(10, standings.size());
                for (int i = 0; i < limit; i++)
                {
                    ClanEvent.Attendee player = standings.get(i);
                    String medal = i == 0 ? "★  " : i == 1 ? "◆  " : i == 2 ? "●  " : "    ";
                    JLabel line = new JLabel(String.format("%s%02d   %s   ·   %d KC", medal, i + 1, escape(player.name), player.killCount));
                    style(line);
                    if (i == 0) line.setForeground(GOLD);
                    line.setAlignmentX(LEFT_ALIGNMENT);
                    card.add(line);
                }
                if (standings.size() > limit)
                {
                    JLabel more = new JLabel("+ " + (standings.size() - limit) + " more members");
                    style(more);
                    more.setAlignmentX(LEFT_ALIGNMENT);
                    card.add(more);
                }
            }
            resultsBody.add(card);
            resultsBody.add(Box.createVerticalStrut(5));
        }
    }

    private void changeCalendarMonth(int amount)
    {
        calendarMonth = calendarMonth.plusMonths(amount);
        selectedCalendarDay = calendarMonth.atDay(1);
        setEvents(calendarEvents);
    }

    private void refreshCalendar()
    {
        calendarMonthLabel.setText(calendarMonth.format(DateTimeFormatter.ofPattern("MMMM yyyy")));
        calendarDays.removeAll();
        // Header and dates share one layout, so their column bounds are identical.
        for (String weekday : new String[]{"M", "T", "W", "T", "F", "S", "S"})
        {
            JLabel label = new JLabel(weekday, SwingConstants.CENTER);
            label.setForeground(MUTED);
            calendarDays.add(label);
        }
        int offset = calendarMonth.atDay(1).getDayOfWeek().getValue() - 1;
        for (int i = 0; i < offset; i++) calendarDays.add(new JLabel(""));
        for (int day = 1; day <= calendarMonth.lengthOfMonth(); day++)
        {
            LocalDate date = calendarMonth.atDay(day);
            int count = 0;
            for (ClanEvent event : calendarEvents)
            {
                try { if (Instant.parse(event.startsAt).atZone(ZoneId.systemDefault()).toLocalDate().equals(date)) count++; }
                catch (RuntimeException ignored) { }
            }
            JButton button = new ThemedButton("<html><center>" + day + (count == 0 ? "" : "<br><font color='#debE6f'>" + count + " •</font>") + "</center></html>");
            button.setMargin(new java.awt.Insets(1, 0, 1, 0));
            button.setPreferredSize(new Dimension(24, 32));
            button.setMinimumSize(new Dimension(24, 32));
            button.setFocusPainted(false);
            button.setBackground(date.equals(selectedCalendarDay) ? EDGE : CARD);
            button.setForeground(date.equals(LocalDate.now()) ? GOLD : MUTED);
            button.setToolTipText(count == 0 ? date.toString() : count + " event(s) · " + date);
            button.addActionListener(e -> { selectedCalendarDay = date; setEvents(calendarEvents); });
            calendarDays.add(button);
        }
        int cells = offset + calendarMonth.lengthOfMonth();
        int trailing = (7 - cells % 7) % 7;
        for (int i = 0; i < trailing; i++) calendarDays.add(new JLabel(""));
        calendarDays.revalidate();
        calendarDays.repaint();
    }

    private JPanel card()
    {
        JPanel panel = new RoundedCard();
        panel.setBorder(BorderFactory.createEmptyBorder(11, 9, 11, 9));
        panel.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));
        panel.setAlignmentX(LEFT_ALIGNMENT);
        return panel;
    }

    private static final class RoundedCard extends JPanel
    {
        RoundedCard() { setOpaque(false); setBackground(CARD); }
        @Override protected void paintComponent(Graphics graphics)
        {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(CARD);
            g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
            g.setColor(EDGE);
            g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
            g.dispose();
            super.paintComponent(graphics);
        }
    }

    private static final class ThemedButton extends JButton
    {
        ThemedButton(String text)
        {
            super(text);
            setContentAreaFilled(false);
            setFocusPainted(false);
            setRolloverEnabled(true);
            setForeground(MUTED);
            setBackground(CARD);
            setFont(getFont().deriveFont(Font.BOLD, 11f));
            setBorder(BorderFactory.createEmptyBorder(5, 7, 5, 7));
        }

        @Override protected void paintComponent(Graphics graphics)
        {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(!isEnabled() ? CARD : getModel().isRollover() ? EDGE : getBackground());
            g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 8, 8);
            g.setColor(EDGE);
            g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 8, 8);
            g.dispose();
            super.paintComponent(graphics);
        }
    }

    private JLabel sectionTitle(String text)
    {
        JLabel label = new JLabel(text);
        label.setForeground(TEAL);
        label.setFont(label.getFont().deriveFont(Font.BOLD, 12f));
        label.setBorder(BorderFactory.createEmptyBorder(0, 0, 5, 0));
        label.setAlignmentX(LEFT_ALIGNMENT);
        return label;
    }

    private void style(JLabel label)
    {
        label.setForeground(MUTED);
        label.setFont(label.getFont().deriveFont(13f));
    }

    void setState(boolean connected, boolean sharePresence, boolean shareLocation, String message)
    {
        presenceSharing = sharePresence;
        setActionsEnabled(connected);
        accountButton.setEnabled(connected && myProfile != null);
        statusChoice.setEnabled(connected && myProfile != null);
        connection.setText(connected ? "Connected to Clan Hub Beta" : message);
        presence.setText("Presence sharing: " + (sharePresence ? "ON" : "OFF"));
        location.setText("Location sharing: " + (!sharePresence ? "OFF (offline)" : !shareLocation ? "OFF" : connected ? "ON" : "PAUSED"));
    }

    private JButton memberMenuButton(boolean filter)
    {
        BufferedImage image = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(TEAL);
        g.setStroke(new java.awt.BasicStroke(1.6f, java.awt.BasicStroke.CAP_ROUND, java.awt.BasicStroke.JOIN_ROUND));
        if (filter) {
            g.drawLine(2, 3, 14, 3); g.drawLine(2, 3, 6, 8); g.drawLine(14, 3, 10, 8);
            g.drawLine(6, 8, 6, 12); g.drawLine(6, 12, 10, 14); g.drawLine(10, 14, 10, 8);
        } else {
            g.drawLine(2, 4, 12, 4); g.drawLine(2, 8, 9, 8); g.drawLine(2, 12, 6, 12);
            g.drawLine(12, 8, 12, 13); g.drawLine(10, 11, 12, 13); g.drawLine(14, 11, 12, 13);
        }
        g.dispose();
        JButton button = new ThemedButton("");
        button.setIcon(new ImageIcon(image));
        button.setToolTipText(filter ? "Filter by" : "Sort by");
        button.setPreferredSize(new Dimension(32, 28));
        button.setMargin(new java.awt.Insets(2, 2, 2, 2));
        button.addActionListener(e -> {
            JPopupMenu menu = new JPopupMenu();
            String[] options = filter ? new String[]{"All members", "Online", "Offline", "Plugin connected", "Plugin offline", "No plugin code"}
                : new String[]{"Plugin users first", "Name A–Z", "Name Z–A", "Clan rank", "Toggle online grouping"};
            ButtonGroup choices = new ButtonGroup();
            for (String option : options) {
                javax.swing.JRadioButtonMenuItem item = new javax.swing.JRadioButtonMenuItem(option, option.equals(filter ? memberFilter : memberSort));
                choices.add(item);
                item.addActionListener(action -> { if (filter) { memberFilter = option; UI_PREFS.put("memberFilter", option); } else if ("Toggle online grouping".equals(option)) { groupMembersByOnline = !groupMembersByOnline; UI_PREFS.putBoolean("groupMembersByOnline", groupMembersByOnline); } else { memberSort = option; UI_PREFS.put("memberSort", option); } renderMembers(); });
                menu.add(item);
            }
            menu.show(button, 0, button.getHeight());
        });
        return button;
    }

    void setMembers(List<ClanMember> roster)
    {
        memberRoster = roster == null ? new ArrayList<>() : new ArrayList<>(roster);
        renderMembers();
    }

    private void renderMembers()
    {
        members.removeAll();
        actionButtons.removeIf(button -> button.getClientProperty("memberAction") != null);
        List<ClanMember> filtered = new ArrayList<>();
        String mode = memberFilter;
        String query = memberSearch.getText().trim().toLowerCase(java.util.Locale.ROOT);
        for (ClanMember member : memberRoster)
        {
            boolean registered = member.getId() > 0;
            boolean pluginConnected = registered && member.isPluginConnected();
            boolean matchesMode = "Online".equals(mode) ? member.isGameOnline()
                : "Offline".equals(mode) ? !member.isGameOnline()
                : "Plugin connected".equals(mode) ? pluginConnected
                : "Plugin offline".equals(mode) ? registered && !member.isPluginConnected()
                : "No plugin code".equals(mode) ? !registered : true;
            if (matchesMode && (query.isEmpty() || member.getName().toLowerCase(java.util.Locale.ROOT).contains(query))) filtered.add(member);
        }
        memberCount.setText(filtered.size() + "/" + memberRoster.size() + " · " + memberFilter + " · " + memberSort);
        if (showRankList)
        {
            java.util.Map<Integer, ClanMember> gameRanks = new java.util.TreeMap<>(java.util.Collections.reverseOrder());
            java.util.Map<Integer, Integer> gameCounts = new java.util.HashMap<>();
            java.util.Map<String, Integer> pluginRanks = new java.util.TreeMap<>(String.CASE_INSENSITIVE_ORDER);
            for (ClanMember person : memberRoster)
            {
                String pluginRank = person.getId() == 0 ? "Not linked" : person.getClanRole();
                gameRanks.putIfAbsent(person.getGameRankOrder(), person);
                gameCounts.merge(person.getGameRankOrder(), 1, Integer::sum);
                pluginRanks.merge(pluginRank, 1, Integer::sum);
            }
            members.add(sectionTitle("PLUGIN RANKS"));
            for (Map.Entry<String, Integer> entry : pluginRanks.entrySet()) { JLabel line = new JLabel(entry.getKey() + " · " + entry.getValue()); style(line); members.add(line); }
            members.add(sectionTitle("CLAN RANKS"));
            for (Map.Entry<Integer, ClanMember> entry : gameRanks.entrySet()) {
                ClanMember person = entry.getValue();
                String title = person.getGameClanRank() == null ? "Unknown" : person.getGameClanRank();
                JLabel line = new JLabel("<html><div style='width:140px'>" + escape(title) + " · " + gameCounts.get(entry.getKey()) + "</div></html>");
                if (person.getGameRankIcon() != null) line.setIcon(new ImageIcon(person.getGameRankIcon()));
                line.setIconTextGap(5); line.setAlignmentX(LEFT_ALIGNMENT); style(line); members.add(line);
            }
            members.add(Box.createVerticalStrut(8));
        }
        if (filtered.isEmpty())
        {
            String message = memberRoster.isEmpty() ? "Clan roster unavailable. Join the clan chat to see its members." : "No members match these filters.";
            JLabel empty = new JLabel("<html><div style='width:145px;text-align:center'>" + message + "</div></html>", SwingConstants.CENTER);
            empty.setAlignmentX(CENTER_ALIGNMENT);
            style(empty);
            members.add(empty);
        }
        else
        {
            for (boolean onlineGroup : (groupMembersByOnline ? new boolean[]{true, false} : new boolean[]{true}))
            {
                List<ClanMember> group = new ArrayList<>();
                for (ClanMember candidate : filtered) if (!groupMembersByOnline || candidate.isGameOnline() == onlineGroup) group.add(candidate);
                group.sort((a, b) -> {
                    if ("Name Z–A".equals(memberSort)) return b.getName().compareToIgnoreCase(a.getName());
                    if ("Clan rank".equals(memberSort)) {
                        int rankOrder = Integer.compare(b.getGameRankOrder(), a.getGameRankOrder());
                        if (rankOrder != 0) return rankOrder;
                    }
                    if ("Plugin users first".equals(memberSort)) {
                        int linkedOrder = Boolean.compare(b.getId() > 0, a.getId() > 0);
                        if (linkedOrder != 0) return linkedOrder;
                    }
                    return a.getName().compareToIgnoreCase(b.getName());
                });
                if (group.isEmpty()) continue;
                boolean expanded = !groupMembersByOnline || (onlineGroup ? onlineMembersExpanded : offlineMembersExpanded);
                JButton heading = new ThemedButton((expanded ? "− " : "+ ") + (groupMembersByOnline ? (onlineGroup ? "Online" : "Offline") : "All matching members") + "  (" + group.size() + ")");
                heading.setHorizontalAlignment(SwingConstants.LEFT);
                heading.setAlignmentX(LEFT_ALIGNMENT);
                heading.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));
                heading.addActionListener(e -> { if (onlineGroup) onlineMembersExpanded = !onlineMembersExpanded; else offlineMembersExpanded = !offlineMembersExpanded; renderMembers(); });
                members.add(heading);
                if (!expanded) continue;
                int limit = onlineGroup ? onlineMembersLimit : offlineMembersLimit;
                for (ClanMember member : group.subList(0, Math.min(limit, group.size())))
                {
                JPanel row = new JPanel(new BorderLayout(0, 4));
                row.setBackground(CARD);
                row.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(EDGE), BorderFactory.createEmptyBorder(5, 6, 5, 6)));
                row.setAlignmentX(LEFT_ALIGNMENT);
                String role = "";
                String activityText = member.getPreferredActivity() == null || member.getPreferredActivity().isEmpty() ? "" : " · " + member.getPreferredActivity();
                String nameColor = member.isGameOnline() ? "#7dd0a5" : "#e49b9b";
                String nameText = "<html><div style='width:115px'><b><font color='" + nameColor + "'>" + escape(member.getName()) + "</font></b>" + role + "</div></html>";
                JButton details = new ThemedButton(nameText);
                if (member.getGameRankIcon() != null) details.setIcon(new ImageIcon(member.getGameRankIcon()));
                details.setIconTextGap(4);
                details.setHorizontalAlignment(SwingConstants.LEFT);
                details.setMargin(new java.awt.Insets(2, 3, 2, 3));
                boolean registered = member.getId() > 0;
                details.setEnabled(connected && registered);
                details.setToolTipText(registered ? "Open " + member.getName() + "'s profile" : "No plugin membership code linked");
                details.addActionListener(e -> openProfile.accept(member.getId()));
                if (registered) row.add(details, BorderLayout.NORTH);
                else
                {
                    JLabel nameLabel = new JLabel(nameText);
                    if (member.getGameRankIcon() != null) nameLabel.setIcon(new ImageIcon(member.getGameRankIcon()));
                    nameLabel.setIconTextGap(4);
                    nameLabel.setBorder(BorderFactory.createEmptyBorder(3, 4, 3, 4));
                    nameLabel.setToolTipText("No plugin membership code linked");
                    row.add(nameLabel, BorderLayout.NORTH);
                }
                String pluginState = !registered ? "Plugin not linked" : member.isPluginConnected() ? "Plugin connected" : "Plugin offline";
                String gameState = member.isGameOnline() ? "Online" + (member.getWorld() == null ? "" : " · World " + member.getWorld()) : "Offline";
                String memberStatus = registered && member.isPluginConnected() ? member.getStatus() + activityText : "";
                String gameChip = "<b><font color='" + (member.isGameOnline() ? "#7dd0a5" : "#e49b9b") + "'> " + escape(gameState) + " </font></b>";
                String pluginChip = "<b><font color='" + (member.isPluginConnected() ? "#7dd0a5" : registered ? "#e7b96b" : "#9ba7b0") + "'> " + escape(pluginState) + " </font></b>";
                JLabel status = new JLabel("<html><div style='width:150px'>" + gameChip + " · " + pluginChip
                    + (memberStatus.isEmpty() ? "" : "<br>" + escape(memberStatus))
                    + (member.getPartyName() == null || !member.isPluginConnected() ? "" : " · Party: " + escape(member.getPartyName())) + "</div></html>");
                style(status);
                JPanel info = new JPanel();
                info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));
                info.setBackground(CARD);
                status.setAlignmentX(LEFT_ALIGNMENT);
                info.add(status);
                JLabel rankLine = new JLabel("<html><div style='width:125px'>Clan rank: " + escape(member.getGameClanRank() == null ? "Unknown" : member.getGameClanRank()) + "</div></html>");
                if (member.getGameRankIcon() != null) rankLine.setIcon(new ImageIcon(member.getGameRankIcon()));
                rankLine.setIconTextGap(4); rankLine.setAlignmentX(LEFT_ALIGNMENT); style(rankLine);
                info.add(rankLine);
                row.add(info, BorderLayout.CENTER);
                JButton map = new ThemedButton("Map");
                compactPartyButton(map, 42);
                boolean locationAvailable = member.getX() != null && member.getY() != null;
                map.setEnabled(connected && member.isGameOnline() && member.isPluginConnected() && locationAvailable);
                map.setToolTipText(!registered ? "No plugin membership code linked" : !member.isPluginConnected() ? "Plugin offline" : locationAvailable ? "Show " + member.getName() + " on the world map" : "Location is not shared");
                map.putClientProperty("requiresLocation", member.isGameOnline() && member.isPluginConnected() && locationAvailable);
                map.addActionListener(e -> {
                    ActiveParty.Member target = new ActiveParty.Member();
                    target.name = member.getName(); target.world = member.getWorld(); target.x = member.getX();
                    target.y = member.getY(); target.plane = member.getPlane();
                    showPartyMemberOnMap.accept(target);
                });
                map.putClientProperty("memberAction", true);
                actionButtons.add(map);
                JPanel mapHolder = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT, 0, 0));
                mapHolder.setBackground(CARD);
                mapHolder.add(map);
                row.add(mapHolder, BorderLayout.SOUTH);
                row.setMaximumSize(new Dimension(Integer.MAX_VALUE, Math.max(60, row.getPreferredSize().height)));
                members.add(row);
                members.add(Box.createVerticalStrut(4));
                }
                if (group.size() > limit)
                {
                    JButton more = new ThemedButton("Show more (" + (group.size() - limit) + " remaining)");
                    more.setAlignmentX(LEFT_ALIGNMENT);
                    more.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));
                    more.addActionListener(e -> { if (onlineGroup) onlineMembersLimit += 8; else offlineMembersLimit += 8; renderMembers(); });
                    members.add(more);
                }
                members.add(Box.createVerticalStrut(8));
            }
        }
        members.revalidate();
        members.repaint();
    }

    void setMyProfile(ClanProfile details)
    {
        myProfile = details;
        updatingStatus = true;
        statusChoice.setSelectedItem(presenceSharing ? details.partyStatus : "Appear offline");
        updatingStatus = false;
        accountButton.setEnabled(connected);
        statusChoice.setEnabled(connected);
    }

    void setAccountActions(Runnable sessionAction, Consumer<Boolean> presenceAction)
    {
        this.sessionAction = sessionAction;
        this.presenceAction = presenceAction;
    }

    void setLoggedOut(boolean loggedOut)
    {
        sessionButton.setText(loggedOut ? "Log in" : "Log out");
    }

    void setClanSettings(ClanAdminSettings settings)
    {
        if (settings != null) maxEventCapacity = Math.max(2, settings.maxEventCapacity);
        canModerateFeed = settings != null && settings.canManage;
        canModerateEvents = settings != null && settings.canManage;
        renderActivity();
        boolean canManage = settings != null && settings.canManage;
        clanSettingsButton.setVisible(canManage);
        if (!canManage)
        {
            if (clanSettingsButton.isSelected()) navigationButtons.get("Dashboard").doClick();
            clanSettingsSignature = "";
            return;
        }
        StringBuilder signature = new StringBuilder();
        signature.append(settings.dropThreshold).append(':').append(settings.autoDrops).append(':').append(settings.autoClues)
            .append(':').append(settings.autoDeaths).append(':').append(settings.autoLevels).append(':').append(settings.autoAchievements)
            .append(':').append(settings.inviteExpiryMinutes).append(':').append(settings.maxEventCapacity).append(':').append(settings.eventHorizonDays)
            .append(':').append(settings.defaultProfilePublic).append(':').append(settings.defaultLocationSharing).append(':').append(settings.feedModeration);
        if (settings.audit != null) for (ClanAdminSettings.AuditEntry entry : settings.audit) signature.append('|').append(entry.createdAt).append(entry.details);
        if (settings.members != null) for (ClanAdminSettings.Member person : settings.members)
            signature.append('|').append(person.id).append(':').append(person.clanRole);
        if (signature.toString().equals(clanSettingsSignature)) return;
        clanSettingsSignature = signature.toString();
        renderClanSettings(settings);
    }

    private void renderClanSettings(ClanAdminSettings settings)
    {
        clanSettingsPanel.removeAll();
        JPanel options = card();
        options.setLayout(new BoxLayout(options, BoxLayout.Y_AXIS));
        options.add(sectionTitle("AUTOMATIC FEED"));
        JLabel thresholdLabel = new JLabel("Minimum drop value (gp)");
        style(thresholdLabel); thresholdLabel.setAlignmentX(LEFT_ALIGNMENT); options.add(thresholdLabel);
        JTextField threshold = new JTextField(Long.toString(settings.dropThreshold));
        threshold.setMaximumSize(new Dimension(Integer.MAX_VALUE, 27));
        threshold.setBackground(BACKGROUND); threshold.setForeground(MUTED); threshold.setCaretColor(GOLD);
        options.add(threshold);
        JCheckBox drops = adminCheck("Valuable drops", settings.autoDrops, options);
        JCheckBox clues = adminCheck("Clue rewards", settings.autoClues, options);
        JCheckBox deaths = adminCheck("Deaths", settings.autoDeaths, options);
        JCheckBox levels = adminCheck("Skill levels", settings.autoLevels, options);
        JCheckBox achievements = adminCheck("Achievements & pets", settings.autoAchievements, options);
        options.add(Box.createVerticalStrut(8));
        JLabel expiryLabel = new JLabel("Boss invite lifetime");
        style(expiryLabel); expiryLabel.setAlignmentX(LEFT_ALIGNMENT); options.add(expiryLabel);
        JComboBox<Integer> expiry = new JComboBox<>(new Integer[]{30, 60, 120, 240, 480});
        expiry.setSelectedItem(settings.inviteExpiryMinutes);
        expiry.setMaximumSize(new Dimension(Integer.MAX_VALUE, 27));
        expiry.setBackground(CARD); expiry.setForeground(MUTED);
        options.add(expiry);
        JButton save = new ThemedButton("Save clan settings");
        save.setAlignmentX(LEFT_ALIGNMENT);
        save.addActionListener(e -> {
            long minimum;
            try { minimum = Long.parseLong(threshold.getText().trim()); }
            catch (NumberFormatException ex) { setFeedback("Enter a valid drop value"); return; }
            if (minimum < 0 || minimum > 2000000000L) { setFeedback("Drop value must be 0 to 2 billion gp"); return; }
            ClanAdminSettings changed = new ClanAdminSettings();
            changed.dropThreshold = minimum;
            changed.autoDrops = drops.isSelected(); changed.autoClues = clues.isSelected(); changed.autoDeaths = deaths.isSelected();
            changed.autoLevels = levels.isSelected(); changed.autoAchievements = achievements.isSelected();
            changed.inviteExpiryMinutes = (Integer)expiry.getSelectedItem();
            changed.maxEventCapacity = settings.maxEventCapacity; changed.eventHorizonDays = settings.eventHorizonDays;
            changed.defaultProfilePublic = settings.defaultProfilePublic; changed.defaultLocationSharing = settings.defaultLocationSharing;
            saveClanSettings.accept(changed);
        });
        options.add(Box.createVerticalStrut(8)); options.add(save);
        JPanel eventRules = foldoutSection("EVENT & PRIVACY RULES");
        JPanel eventBody = foldoutBody(eventRules);
        JLabel capacityLabel = new JLabel("Maximum event players"); style(capacityLabel); capacityLabel.setAlignmentX(LEFT_ALIGNMENT); eventBody.add(capacityLabel);
        JComboBox<Integer> capacity = new JComboBox<>(new Integer[]{5, 10, 15, 20, 30, 50, 100}); capacity.setSelectedItem(settings.maxEventCapacity); capacity.setMaximumSize(new Dimension(Integer.MAX_VALUE, 27)); eventBody.add(capacity);
        JLabel horizonLabel = new JLabel("Schedule up to (days ahead)"); style(horizonLabel); horizonLabel.setAlignmentX(LEFT_ALIGNMENT); eventBody.add(horizonLabel);
        JComboBox<Integer> horizon = new JComboBox<>(new Integer[]{1, 3, 7, 14, 30, 60, 90}); horizon.setSelectedItem(settings.eventHorizonDays); horizon.setMaximumSize(new Dimension(Integer.MAX_VALUE, 27)); eventBody.add(horizon);
        JCheckBox publicProfiles = adminCheck("Make member profiles public by default", settings.defaultProfilePublic, eventBody);
        JCheckBox locationDefault = adminCheck("Allow location sharing by default", settings.defaultLocationSharing, eventBody);
        JCheckBox moderation = adminCheck("Allow admins to remove feed posts", settings.feedModeration, eventBody);
        JButton saveLimits = new ThemedButton("Save event & privacy rules"); saveLimits.setAlignmentX(LEFT_ALIGNMENT);
        saveLimits.addActionListener(e -> { ClanAdminSettings changed = new ClanAdminSettings(); changed.dropThreshold = settings.dropThreshold; changed.autoDrops = settings.autoDrops; changed.autoClues = settings.autoClues; changed.autoDeaths = settings.autoDeaths; changed.autoLevels = settings.autoLevels; changed.autoAchievements = settings.autoAchievements; changed.inviteExpiryMinutes = settings.inviteExpiryMinutes; changed.maxEventCapacity = (Integer)capacity.getSelectedItem(); changed.eventHorizonDays = (Integer)horizon.getSelectedItem(); changed.defaultProfilePublic = publicProfiles.isSelected(); changed.defaultLocationSharing = locationDefault.isSelected(); changed.feedModeration = moderation.isSelected(); saveClanSettings.accept(changed); });
        eventBody.add(Box.createVerticalStrut(6)); eventBody.add(saveLimits);
        clanSettingsPanel.add(options);
        clanSettingsPanel.add(Box.createVerticalStrut(6));
        clanSettingsPanel.add(eventRules);
        clanSettingsPanel.add(Box.createVerticalStrut(10));
        clanSettingsPanel.add(sectionTitle("MEMBER ROLES"));
        JLabel roleHint = new JLabel("<html><div style='width:130px'>Clan admins manage clan settings and events. Party admins only manage their party.</div></html>");
        style(roleHint); clanSettingsPanel.add(roleHint);
        if (settings.members != null) for (ClanAdminSettings.Member person : settings.members)
        {
            JPanel row = card(); row.setLayout(new BoxLayout(row, BoxLayout.Y_AXIS));
            JLabel name = new JLabel(person.name + " · " + person.clanRole);
            style(name); name.setAlignmentX(LEFT_ALIGNMENT); row.add(name);
            boolean protectedRole = "developer".equals(person.clanRole) || "creator".equals(person.clanRole)
                || (myProfile != null && myProfile.name.equalsIgnoreCase(person.name));
            if (!protectedRole)
            {
                String nextRole = "admin".equals(person.clanRole) ? "member" : "admin";
                JButton change = new ThemedButton("admin".equals(nextRole) ? "Make clan admin" : "Remove clan admin");
                change.setAlignmentX(LEFT_ALIGNMENT);
                change.addActionListener(e -> setClanRole.accept(person.id, nextRole));
                row.add(change);
            }
            clanSettingsPanel.add(row);
            clanSettingsPanel.add(Box.createVerticalStrut(5));
        }
        if (settings.audit != null && !settings.audit.isEmpty())
        {
            clanSettingsPanel.add(Box.createVerticalStrut(8)); clanSettingsPanel.add(sectionTitle("RECENT ADMIN CHANGES"));
            for (ClanAdminSettings.AuditEntry entry : settings.audit)
            {
                JLabel audit = new JLabel("<html><div style='width:130px; overflow-wrap:anywhere'>" + escape(entry.createdAt) + " · " + escape(entry.actor) + "<br>" + escape(entry.details) + "</div></html>");
                style(audit); audit.setAlignmentX(LEFT_ALIGNMENT); clanSettingsPanel.add(audit); clanSettingsPanel.add(Box.createVerticalStrut(4));
            }
        }
        clanSettingsPanel.revalidate(); clanSettingsPanel.repaint();
    }

    private JCheckBox adminCheck(String text, boolean selected, JPanel parent)
    {
        JCheckBox check = new JCheckBox("<html><div style='width:125px'>" + escape(text) + "</div></html>", selected);
        check.setBackground(CARD); check.setForeground(MUTED);
        check.setAlignmentX(LEFT_ALIGNMENT);
        check.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        check.setFont(check.getFont().deriveFont(12f));
        parent.add(check);
        return check;
    }

    void showProfile(ClanProfile details, boolean own)
    {
        profile.removeAll();
        profile.add(sectionTitle(details.name == null ? "PROFILE" : details.name.toUpperCase()));
        if ("developer".equals(details.clanRole)) profileLine("Developer");
        else if ("creator".equals(details.clanRole)) profileLine("Clan creator");
        else if ("admin".equals(details.clanRole)) profileLine("Clan admin");
        profileLine("Recovery ID: " + details.memberId);
        profileLine("Status: " + details.partyStatus);
        if (details.partyName != null) profileLine("In party: " + details.partyName);
        if (details.preferredActivity != null && !details.preferredActivity.isEmpty()) profileLine("Looking to do: " + details.preferredActivity);
        profileLine(details.profileDescription == null || details.profileDescription.isEmpty() ? "No description yet" : details.profileDescription);
        if (own)
        {
            JButton edit = new ThemedButton("Edit profile");
            edit.addActionListener(e -> editMyProfile());
            profile.add(edit);
        }
        profile.add(sectionTitle("RECENT ACTIVITY"));
        if (details.recentActivity == null || details.recentActivity.isEmpty()) profile.add(emptyState("No recent posts", "Shared clan activity will appear here."));
        else
        {
            int visible = profileActivityExpanded ? details.recentActivity.size() : Math.min(5, details.recentActivity.size());
            for (int i = 0; i < visible; i++)
            {
                ClanActivity entry = details.recentActivity.get(i);
                JPanel row = card();
                row.setLayout(new BoxLayout(row, BoxLayout.Y_AXIS));
                JLabel kind = new JLabel(escape(entry.kind == null ? "Activity" : entry.kind.toUpperCase(java.util.Locale.ROOT)));
                kind.setForeground(GOLD); kind.setFont(kind.getFont().deriveFont(Font.BOLD, 10f)); kind.setAlignmentX(LEFT_ALIGNMENT);
                JLabel message = new JLabel("<html><div style='width:165px'>" + escape(entry.message) + "</div></html>"); style(message); message.setAlignmentX(LEFT_ALIGNMENT);
                row.add(kind); row.add(Box.createVerticalStrut(3)); row.add(message);
                profile.add(row); profile.add(Box.createVerticalStrut(4));
            }
            if (details.recentActivity.size() > 5)
            {
                JButton more = new ThemedButton(profileActivityExpanded ? "Show less" : "Show " + (details.recentActivity.size() - 5) + " more");
                more.addActionListener(e -> { profileActivityExpanded = !profileActivityExpanded; showProfile(details, own); });
                profile.add(more);
            }
        }
        profile.revalidate(); profile.repaint();
        views.show(cards, "Profile");
        JToggleButton membersTab = navigationButtons.get("Members");
        if (membersTab != null) { membersTab.setSelected(true); updateNavigationStyle(); }
    }

    private void profileLine(String value)
    {
        JLabel label = new JLabel("<html><div style='width:175px'>" + escape(value) + "</div></html>");
        style(label);
        label.setAlignmentX(LEFT_ALIGNMENT);
        profile.add(label);
        profile.add(Box.createVerticalStrut(6));
    }

    private void editMyProfile()
    {
        if (myProfile == null) return;
        JComboBox<String> status = new JComboBox<>(new String[]{"Available", "Looking for group", "Busy", "Away"});
        status.setSelectedItem(myProfile.partyStatus);
        javax.swing.JTextField activityField = new javax.swing.JTextField(myProfile.preferredActivity == null ? "" : myProfile.preferredActivity, 20);
        JTextArea descriptionField = new JTextArea(myProfile.profileDescription == null ? "" : myProfile.profileDescription, 4, 20);
        descriptionField.setLineWrap(true);
        descriptionField.setWrapStyleWord(true);
        JPanel form = new JPanel(new GridLayout(0, 1, 0, 4));
        form.add(new JLabel("Party status")); form.add(status);
        form.add(new JLabel("What do you want to do?")); form.add(activityField);
        form.add(new JLabel("Public description")); form.add(new JScrollPane(descriptionField));
        if (javax.swing.JOptionPane.showConfirmDialog(this, form, "Edit my account", javax.swing.JOptionPane.OK_CANCEL_OPTION) != javax.swing.JOptionPane.OK_OPTION) return;
        String activityValue = activityField.getText().trim();
        String descriptionValue = descriptionField.getText().trim();
        if (activityValue.length() > 40 || descriptionValue.length() > 240) { setFeedback("Activity max 40 characters; description max 240"); return; }
        ClanProfile updated = new ClanProfile();
        updated.name = myProfile.name;
        updated.clanRole = myProfile.clanRole;
        updated.partyName = myProfile.partyName;
        updated.partyStatus = (String)status.getSelectedItem();
        updated.preferredActivity = activityValue;
        updated.profileDescription = descriptionValue;
        updated.recentActivity = myProfile.recentActivity;
        saveProfile.accept(updated);
        showProfile(updated, true);
    }

    void setEventPermissions(EventPermissions permissions)
    {
        canCreateEvents = permissions != null && permissions.canCreateEvents;
        newEventButton.setEnabled(connected && canCreateEvents);
        newEventButton.setToolTipText(canCreateEvents ? "Create a clan event" : "Ask the clan creator for event permission");
        eventPermissionRows.removeAll();
        actionButtons.removeIf(button -> button.getClientProperty("eventPermissionAction") != null);
        if (permissions != null && permissions.isCreator)
        {
            JLabel heading = new JLabel("EVENT ORGANIZERS");
            heading.setForeground(GOLD);
            heading.setAlignmentX(LEFT_ALIGNMENT);
            eventPermissionRows.add(heading);
            if (permissions.members != null)
                for (EventPermissions.Member member : permissions.members)
                {
                    if ("creator".equals(member.clanRole) || "developer".equals(member.clanRole) || "admin".equals(member.clanRole)) continue;
                    JPanel row = new JPanel(new BorderLayout(3, 0));
                    row.setBackground(CARD);
                    row.setAlignmentX(LEFT_ALIGNMENT);
                    row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
                    JLabel name = new JLabel(member.name);
                    style(name); row.add(name, BorderLayout.CENTER);
                    JButton toggle = new ThemedButton(member.canCreateEvents ? "Revoke" : "Allow");
                    compactPartyButton(toggle, 53);
                    toggle.addActionListener(e -> changeEventPermission.accept(member.id, !member.canCreateEvents));
                    toggle.putClientProperty("eventPermissionAction", true); toggle.setEnabled(connected); actionButtons.add(toggle);
                    row.add(toggle, BorderLayout.EAST);
                    eventPermissionRows.add(row);
                }
        }
        eventPermissionRows.setVisible(permissions != null && permissions.isCreator);
        eventPermissionRows.revalidate(); eventPermissionRows.repaint();
    }
}
