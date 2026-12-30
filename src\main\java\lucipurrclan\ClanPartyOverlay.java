package lucipurrclan;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Font;
import java.awt.Rectangle;
import java.awt.event.MouseEvent;
import java.util.function.BiConsumer;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.Client;
import net.runelite.client.input.MouseListener;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;

@Singleton
final class ClanPartyOverlay extends Overlay implements MouseListener
{
    private final Client client;
    private volatile ActiveParty party;
    private volatile BiConsumer<Integer, Boolean> readyAction;
    private volatile Rectangle readyBounds = new Rectangle();
    private volatile Rectangle compactBounds = new Rectangle();
    private volatile boolean compact = true;

    @Inject ClanPartyOverlay(Client client)
    {
        this.client = client;
        setPosition(OverlayPosition.TOP_RIGHT);
        setLayer(OverlayLayer.ABOVE_SCENE);
        setMovable(true);
    }

    void update(ActiveParty party, BiConsumer<Integer, Boolean> readyAction)
    {
        this.party = party;
        this.readyAction = readyAction;
    }

    void clear() { party = null; readyBounds = new Rectangle(); }

    @Override public Dimension render(Graphics2D g)
    {
        ActiveParty current = party;
        if (current == null || current.members == null || client.getCanvasWidth() < 260) { readyBounds = new Rectangle(); return null; }
        int width = 210, x = 0, y = 0;
        int rows = Math.min(current.members.size(), compact ? 5 : 10);
        boolean showStats = current.members.stream().anyMatch(m -> m.fresh() && m.live.stats != null);
        int rowHeight = compact ? 20 : showStats ? 37 : 23;
        int height = 44 + rows * rowHeight + (current.readyCheckStarted ? 36 : 0);
        g.setColor(new Color(29, 13, 27, 230)); g.fillRoundRect(x, y, width, height, 10, 10);
        g.setColor(new Color(247, 164, 74)); g.drawRoundRect(x, y, width, height, 10, 10);
        drawTrimmed(g, current.name, x + 10, y + 18, width - 20);
        compactBounds = new Rectangle(x + width - 46, y + 6, 36, 20);
        g.setColor(new Color(58, 78, 91)); g.fillRoundRect(compactBounds.x, compactBounds.y, compactBounds.width, compactBounds.height, 6, 6);
        g.setColor(Color.WHITE); g.drawString(compact ? "More" : "Less", compactBounds.x + 5, compactBounds.y + 14);
        g.drawString("Party members " + current.members.size(), x + 10, y + 35);
        for (int i = 0; i < rows; i++)
        {
            ActiveParty.Member member = current.members.get(i);
            int lineY = y + 54 + i * rowHeight;
            if (current.readyCheckStarted)
            {
                g.setFont(g.getFont().deriveFont(Font.BOLD, 20f));
                g.setColor(member.ready ? new Color(85, 221, 118) : new Color(240, 91, 91));
                g.drawString(member.ready ? "✓" : "✕", x + 10, lineY);
            }
            else
            {
                g.setColor(new Color(247, 164, 74));
                g.drawString((i + 1) + ".", x + 10, lineY);
            }
            g.setFont(g.getFont().deriveFont(Font.PLAIN, 12f));
            g.setColor(Color.WHITE);
            drawTrimmed(g, member.name, x + 38, lineY, width - 48);
            if (!compact && member.fresh() && member.live.stats != null) {
                int[] s = member.live.stats;
                g.setColor(new Color(148, 220, 201));
                g.setFont(g.getFont().deriveFont(11f));
                g.drawString("HP " + s[0] + "/" + s[1] + "   Pray " + s[2] + "/" + s[3] + "   Spec " + s[4] + "%", x + 12, lineY + 14);
            }
        }
        if (current.readyCheckStarted)
        {
            int ready = (int)current.members.stream().filter(m -> m.ready).count();
            int top = y + 43 + rows * rowHeight;
            readyBounds = new Rectangle(x + 8, top, width - 16, 30);
            g.setColor(current.myReady ? new Color(31, 126, 61) : new Color(165, 42, 42));
            g.fillRoundRect(readyBounds.x, readyBounds.y, readyBounds.width, readyBounds.height, 7, 7);
            g.setColor(Color.WHITE);
            g.drawString((current.myReady ? "READY" : "CLICK READY") + "   " + ready + "/" + current.members.size(), x + 18, top + 20);
        }
        else readyBounds = new Rectangle();
        return new Dimension(width, height);
    }

    private static void drawTrimmed(Graphics2D g, String value, int x, int y, int maxWidth)
    {
        if (value == null) return;
        while (!value.isEmpty() && g.getFontMetrics().stringWidth(value) > maxWidth)
            value = value.substring(0, value.length() - 1);
        g.drawString(value, x, y);
    }

    @Override public MouseEvent mouseClicked(MouseEvent e)
    {
        ActiveParty current = party;
        Rectangle bounds = getBounds();
        if (current != null && compactBounds.contains(e.getX() - bounds.x, e.getY() - bounds.y))
        {
            compact = !compact;
            e.consume();
            return e;
        }
        if (current != null && current.readyCheckStarted && readyBounds.contains(e.getX() - bounds.x, e.getY() - bounds.y) && readyAction != null)
        {
            readyAction.accept(current.id, !current.myReady);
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
