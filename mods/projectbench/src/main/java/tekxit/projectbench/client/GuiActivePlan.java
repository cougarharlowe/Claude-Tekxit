package tekxit.projectbench.client;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.math.BlockPos;
import org.lwjgl.input.Mouse;
import tekxit.projectbench.client.gui.GuiScreenBase;
import tekxit.projectbench.client.printer.Printer;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

final class GuiActivePlan extends GuiScreenBase {
    private final List<GhostRenderer.Ghost> rows = new ArrayList<>();
    private int page;
    private int perPage;

    GuiActivePlan(GuiScreen parent) { super(parent); }

    @Override public void initGui() {
        super.initGui();
        rows.clear();
        rows.addAll(ActivePlans.choices());
        perPage = Math.max(1, (height - 104) / 24);
        page = Math.max(0, Math.min(page, Math.max(0, rows.size() - 1) / perPage));
        int x = width / 2 - 150;
        addButton(new GuiButton(0, x, 34, 300, 20, I18n.format("projectbench.active.all")));
        for (int i = 0; i < perPage && page * perPage + i < rows.size(); i++) {
            GhostRenderer.Ghost g = rows.get(page * perPage + i);
            BlockPos a = g.placement.anchor;
            String label = I18n.format(g.shared ? "projectbench.active.shared" : "projectbench.active.personal");
            String coords = "  " + a.getX() + " " + a.getY() + " " + a.getZ();
            String name = fontRenderer.trimStringToWidth(g.survey, 275 - fontRenderer.getStringWidth(label + coords));
            addButton(new GuiButton(10 + i, x, 60 + 24 * i, 300, 20,
                    (ActivePlans.selected(g) ? "§a> " : "") + label + "  " + name + coords));
        }
        addButton(new GuiButton(1, x, height - 30, 52, 20, "<")).enabled = page > 0;
        addButton(new GuiButton(2, x + 56, height - 30, 52, 20, ">")).enabled = (page + 1) * perPage < rows.size();
        addButton(new GuiButton(3, x + 200, height - 30, 100, 20, I18n.format("gui.cancel")));
    }

    @Override public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel != 0) { page += wheel < 0 ? 1 : -1; initGui(); }
    }

    @Override protected void actionPerformed(GuiButton b) {
        if (b.id == 1 || b.id == 2) {
            page += b.id == 1 ? -1 : 1;
            initGui();
            return;
        }
        if (b.id != 3) {
            ActivePlans.select(b.id == 0 ? null : rows.get(page * perPage + b.id - 10));
            Printer.refresh();
        }
        mc.displayGuiScreen(parentScreen);
    }

    @Override public void drawScreen(int x, int y, float pt) {
        drawDefaultBackground();
        drawCenteredString(fontRenderer, I18n.format("projectbench.key.activePlan"), width / 2, 6, 0xFFCC66);
        drawCenteredString(fontRenderer, I18n.format("projectbench.active.help"), width / 2, 20, 0xDDDDDD);
        if (rows.isEmpty()) drawCenteredString(fontRenderer, I18n.format("projectbench.active.empty"), width / 2, 68, 0xBBBBBB);
        super.drawScreen(x, y, pt);
    }
}
