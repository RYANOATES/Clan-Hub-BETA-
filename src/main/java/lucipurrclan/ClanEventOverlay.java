package lucipurrclan;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.event.MouseEvent;
import java.util.List;
import java.time.Instant;
import java.time.Duration;
import java.util.function.BiConsumer;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.Client;
import net.runelite.client.input.MouseListener;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;

@Singleton
final class ClanEventOverlay extends Overlay implements MouseListener
{
    private final Client client;
    private volatile ClanEvent event;
    private volatile BiConsumer<Integer, Boolean> onReady;
    private volatile Rectangle readyBounds = new Rectangle();

    @Inject ClanEventOverlay(Client client)
    {
        this.client = client;
        setPosition(OverlayPosition.TOP_LEFT);
        setLayer(OverlayLayer.ABOVE_SCENE);
        setMovable(true);
    }

    void update(List<ClanEvent> events, BiConsumer<Integer, Boolean> readyAction)
    {
        event = events.stream()
            .filter(e -> e.participating && (isActiveCompetition(e) || withinDisplayWindow(e)))
            .sorted((left, right) -> Boolean.compare(isActiveCompetition(right), isActiveCompetition(left)))
            .findFirst().orElse(null);
        onReady = readyAction;
    }

    private static boolean isActiveCompetition(ClanEvent event)
    {
        if (!event.bossEvent || event.startsAt == null || event.competitionEndsAt == null) return false;
        try
        {
            Instant now = Instant.now();
            return !Instant.parse(event.startsAt).isAfter(now) && Instant.parse(event.competitionEndsAt).isAfter(now);
        }
        catch (RuntimeException ex) { return false; }
    }

    static boolean withinDisplayWindow(ClanEvent event)
    {
        return withinDisplayWindow(event, Instant.now());
    }

    static boolean withinDisplayWindow(ClanEvent event, Instant now)
    {
        if (event.startsAt == null) return false;
        try
        {
            Duration untilStart = Duration.between(now, Instant.parse(event.startsAt));
            return untilStart.compareTo(Duration.ofMinutes(30)) <= 0 && untilStart.compareTo(Duration.ofHours(-2)) >= 0;
        }
        catch (RuntimeException ex) { return false; }
    }

    void clear() { event = null; readyBounds = new Rectangle(); }

    @Override public Dimension render(Graphics2D g)
    {
        ClanEvent current = event;
        if (current == null || !withinDisplayWindow(current) || client.getCanvasWidth() < 260) { readyBounds = new Rectangle(); return null; }
        int width = 210;
        int x = 0;
        int y = 0;
        boolean leaderboard = current.bossEvent && current.clanWide;
        int rows = Math.min(leaderboard ? 5 : current.capacity, 10);
        int height = 45 + rows * 17 + (!leaderboard && current.readyCheckStarted ? 38 : 0);
        g.setColor(new Color(29, 13, 27, 230)); g.fillRoundRect(x, y, width, height, 10, 10);
        g.setColor(new Color(247, 164, 74)); g.drawRoundRect(x, y, width, height, 10, 10);
        g.drawString(current.title == null ? "CLAN EVENT" : current.title, x + 10, y + 18);
        int joined = current.attendees == null ? 0 : current.attendees.size();
        if (leaderboard)
        {
            int myKills = current.attendees == null ? 0 : current.attendees.stream()
                .filter(a -> a.name != null && a.name.equalsIgnoreCase(client.getLocalPlayer() == null ? "" : client.getLocalPlayer().getName()))
                .mapToInt(a -> a.killCount).findFirst().orElse(0);
            g.drawString(current.bossTarget + " · Your KC " + myKills, x + 10, y + 35);
        }
        else g.drawString("Slots " + joined + "/" + current.capacity, x + 10, y + 35);
        for (int i = 0; i < rows; i++)
        {
            ClanEvent.Attendee attendee = i < joined ? current.attendees.get(i) : null;
            g.setColor(attendee == null ? new Color(150, 135, 140) : Color.WHITE);
            String row = attendee == null ? "Open" : attendee.name + (leaderboard ? " · " + attendee.killCount + " KC" : (attendee.ready ? "  ✓" : ""));
            g.drawString((i + 1) + ". " + row, x + 10, y + 52 + i * 17);
        }
        if (current.readyCheckStarted && !leaderboard)
        {
            int ready = (int) current.attendees.stream().filter(a -> a.ready).count();
            int top = y + 43 + rows * 17;
            readyBounds = new Rectangle(x + 8, top, width - 16, 30);
            g.setColor(current.ready ? new Color(31, 126, 61) : new Color(165, 42, 42));
            g.fillRoundRect(readyBounds.x, readyBounds.y, readyBounds.width, readyBounds.height, 7, 7);
            g.setColor(Color.WHITE);
            g.drawString((current.ready ? "READY" : "CLICK READY") + "   " + ready + "/" + joined, x + 18, top + 20);
        }
        else readyBounds = new Rectangle();
        return new Dimension(width, height);
    }

    @Override public MouseEvent mouseClicked(MouseEvent e)
    {
        ClanEvent current = event;
        Rectangle bounds = getBounds();
        if (current != null && current.readyCheckStarted && readyBounds.contains(e.getX() - bounds.x, e.getY() - bounds.y) && onReady != null)
        {
            onReady.accept(current.id, !current.ready);
            e.consume();
        }
        return e;
    }
    @Override public MouseEvent mousePressed(MouseEvent e) { return e; }
    @Override public MouseEvent mouseReleased(MouseEvent e) { return e; }
    @Override public MouseEvent mouseEntered(MouseEvent e) { return e; }
    @Override public MouseEvent mouseExited(MouseEvent e) { return e; }
    @Override public MouseEvent mouseDragged(MouseEvent e) { return e; }
    @Override public MouseEvent mouseMoved(MouseEvent e) { return e; }
}
