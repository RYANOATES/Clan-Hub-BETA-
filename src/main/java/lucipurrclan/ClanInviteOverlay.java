package lucipurrclan;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.Client;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;

@Singleton
final class ClanInviteOverlay extends Overlay
{
    private static final long DISPLAY_MILLIS = 9000;
    private static final Color BACKGROUND = new Color(30, 18, 28, 225);
    private static final Color GOLD = new Color(245, 198, 87);
    private final Client client;
    private final Queue<Alert> pending = new ConcurrentLinkedQueue<>();
    private Alert current;

    @Inject
    ClanInviteOverlay(Client client)
    {
        this.client = client;
        setPosition(OverlayPosition.TOP_CENTER);
        setLayer(OverlayLayer.ABOVE_SCENE);
        setPriority(PRIORITY_HIGH);
        setMovable(true);
    }

    void show(String host, String boss, String note, boolean demo)
    {
        pending.add(new Alert(host, boss, note, demo));
    }

    void showCreated(String boss, String note)
    {
        pending.add(new Alert("You", boss, note, false));
    }

    void clear()
    {
        pending.clear();
        current = null;
    }

    @Override
    public Dimension render(Graphics2D graphics)
    {
        long now = System.currentTimeMillis();
        if (current == null || now - current.startedAt >= DISPLAY_MILLIS)
        {
            current = pending.poll();
            if (current != null) current.startedAt = now;
        }
        if (current == null) return null;

        int canvasWidth = client.getCanvasWidth();
        if (canvasWidth < 230) return null;
        int width = Math.min(365, canvasWidth - 30);
        int height = 83;
        int x = 0;
        int y = 0;
        boolean created = "You".equals(current.host);
        boolean bright = (now / 450) % 2 == 0;

        graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        graphics.setColor(BACKGROUND);
        graphics.fillRoundRect(x, y, width, height, 14, 14);
        graphics.setColor(bright ? GOLD : new Color(132, 82, 65));
        graphics.setStroke(new java.awt.BasicStroke(bright ? 3f : 2f));
        graphics.drawRoundRect(x, y, width, height, 14, 14);

        graphics.setFont(graphics.getFont().deriveFont(Font.BOLD, 14f));
        graphics.setColor(bright ? GOLD : new Color(224, 185, 102));
        graphics.drawString(current.demo ? "DEMO CLAN INVITE" : created ? "CLAN INVITE SENT" : "NEW CLAN INVITE", x + 14, y + 22);
        graphics.setFont(graphics.getFont().deriveFont(Font.PLAIN, 12f));
        graphics.setColor(Color.WHITE);
        drawTrimmed(graphics, created ? "You invited the clan to " + current.boss : current.host + " invited you to " + current.boss, x + 14, y + 43, width - 28);
        graphics.setColor(new Color(211, 198, 187));
        drawTrimmed(graphics, created ? (current.note.isEmpty() ? "Your invite is now live" : current.note) : current.note.isEmpty() ? "Open Lucipurr > Invites to respond" : current.note + "  |  Open Invites to respond",
            x + 14, y + 64, width - 28);
        return new Dimension(width, height);
    }

    private void drawTrimmed(Graphics2D graphics, String value, int x, int y, int maxWidth)
    {
        FontMetrics metrics = graphics.getFontMetrics();
        while (!value.isEmpty() && metrics.stringWidth(value) > maxWidth)
            value = value.substring(0, value.length() - 1);
        graphics.drawString(value, x, y);
    }

    private static final class Alert
    {
        private final String host;
        private final String boss;
        private final String note;
        private final boolean demo;
        private long startedAt;

        private Alert(String host, String boss, String note, boolean demo)
        {
            this.host = host == null ? "Clanmate" : host;
            this.boss = boss == null ? "a boss trip" : boss;
            this.note = note == null ? "" : note;
            this.demo = demo;
        }
    }
}
