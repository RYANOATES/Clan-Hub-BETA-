package lucipurrclan;

import java.awt.Component;
import java.lang.reflect.Field;
import java.time.YearMonth;
import java.util.Collections;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

public final class CalendarLayoutCheck
{
    public static void main(String[] args) throws Exception
    {
        SwingUtilities.invokeAndWait(() -> {
            try
            {
                LucipurrClanPanel panel = new LucipurrClanPanel(() -> {}, s -> {}, i -> {}, i -> {},
                    s -> {}, i -> {}, (a, b) -> {}, (a, b) -> {}, (a, b) -> {}, member -> {}, party -> {}, i -> {}, i -> {},
                    (a, b) -> {}, (a, b) -> {}, (a, b) -> {}, () -> true, i -> {}, () -> {},
                    i -> {}, (a, b) -> {}, (a, b) -> {}, i -> {}, i -> {}, (a, b) -> {}, i -> {}, details -> {}, settings -> {}, (id, role) -> {});
                ActiveParty party = new ActiveParty();
                party.id = 1;
                party.name = "Test party";
                party.joinCode = "ABC123";
                ActiveParty.Member member = new ActiveParty.Member();
                member.id = 42;
                member.name = "Gear tester";
                member.live = new ActiveParty.LiveState();
                member.live.equipment = new java.util.HashMap<>();
                member.live.equipmentIds = new java.util.HashMap<>();
                party.members = Collections.singletonList(member);
                java.util.List<Integer> icons = new java.util.ArrayList<>();
                panel.setGearIcons((id, tile) -> icons.add(id));
                member.live.equipment.put("HEAD", "Helm");
                member.live.equipmentIds.put("HEAD", 1);
                member.live.equipment.put("WEAPON", "Sword");
                member.live.equipmentIds.put("WEAPON", 2);
                panel.setParties(Collections.emptyList(), party);
                Field inspection = LucipurrClanPanel.class.getDeclaredField("inspectedMember");
                inspection.setAccessible(true);
                inspection.setInt(panel, member.id);
                panel.setParties(Collections.emptyList(), party);
                panel.setParties(Collections.emptyList(), party);
                member.live.equipment.put("WEAPON", "Whip");
                member.live.equipmentIds.put("WEAPON", 3);
                panel.setParties(Collections.emptyList(), party);
                if (!icons.equals(java.util.Arrays.asList(1, 2, 3))) throw new AssertionError("Unexpected sprite reloads: " + icons);
                member.live = null;
                panel.setParties(Collections.emptyList(), party);
                if (inspection.getInt(panel) != 0) throw new AssertionError("Equipment stayed open after opt-out");
                panel.setParties(Collections.emptyList(), null);
                Field month = LucipurrClanPanel.class.getDeclaredField("calendarMonth");
                Field days = LucipurrClanPanel.class.getDeclaredField("calendarDays");
                month.setAccessible(true);
                days.setAccessible(true);
                JPanel grid = (JPanel) days.get(panel);
                for (int m = 1; m <= 12; m++)
                {
                    month.set(panel, YearMonth.of(2026, m));
                    panel.setEvents(Collections.emptyList());
                    for (int width : new int[]{170, 190, 210})
                    {
                        grid.setSize(width, 230);
                        grid.doLayout();
                        for (int i = 7; i < grid.getComponentCount(); i++)
                        {
                            Component cell = grid.getComponent(i);
                            Component header = grid.getComponent(i % 7);
                            if (cell.getX() != header.getX() || cell.getWidth() != header.getWidth()
                                || cell.getX() + cell.getWidth() > width)
                                throw new AssertionError("Calendar column mismatch");
                        }
                    }
                }
                System.out.println("Calendar columns aligned across 12 months and 3 sidebar widths.");
            }
            catch (Exception e) { throw new RuntimeException(e); }
        });
    }
}
