package lucipurrclan;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics2D;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;

@Singleton
final class ClanPingOverlay extends Overlay
{
    private final Queue<String> pending = new ConcurrentLinkedQueue<>();
    private String current;
    private long until;

    @Inject ClanPingOverlay() { setPosition(OverlayPosition.BOTTOM_RIGHT); setLayer(OverlayLayer.ABOVE_SCENE); setMovable(true); }
    void show(String message) { pending.add(message); }
    void clear() { pending.clear(); current = null; until = 0; }

    @Override public Dimension render(Graphics2D g)
    {
        long now = System.currentTimeMillis();
        if (current == null || now >= until) { current = pending.poll(); until = now + 5000; }
        if (current == null) return null;
        int width = 260, height = 55;
        g.setColor(new Color(20, 29, 37, 235)); g.fillRoundRect(0, 0, width, height, 10, 10);
        g.setColor((now / 350) % 2 == 0 ? new Color(125, 208, 194) : new Color(242, 192, 105));
        g.drawRoundRect(0, 0, width - 1, height - 1, 10, 10);
        g.setFont(g.getFont().deriveFont(Font.BOLD, 13f)); g.drawString("PARTY MAP PING", 10, 20);
        g.setColor(Color.WHITE); g.setFont(g.getFont().deriveFont(Font.PLAIN, 12f));
        String text = current;
        while (!text.isEmpty() && g.getFontMetrics().stringWidth(text) > width - 20) text = text.substring(0, text.length() - 1);
        g.drawString(text, 10, 40);
        return new Dimension(width, height);
    }
}
