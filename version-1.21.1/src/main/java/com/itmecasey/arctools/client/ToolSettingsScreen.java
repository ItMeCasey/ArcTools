package com.itmecasey.arctools.client;

import com.itmecasey.arcdriller.Augments;
import com.itmecasey.arcdriller.Upgrades;
import com.itmecasey.arctools.Gear;
import com.itmecasey.arctools.Kind;
import com.itmecasey.arctools.ToolRules;
import com.itmecasey.arctools.menu.ToolSettingsMenu;
import com.itmecasey.barelycore.api.client.Canvas;
import com.itmecasey.barelycore.api.client.screen.CoreContainerScreen;
import com.itmecasey.barelycore.api.client.widget.ColorWheel;
import com.itmecasey.barelycore.api.client.widget.GhostSlot;
import com.itmecasey.barelycore.api.client.widget.SlideSwitch;
import com.itmecasey.barelycore.api.client.widget.TextButton;
import com.itmecasey.barelycore.api.client.widget.ValueSlider;
import com.itmecasey.barelycore.api.theme.Theme.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.IntSupplier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/** Sneak and use with a tool: its color, its volume, what can be turned down on it, its filter and its fitted chips. */
public class ToolSettingsScreen extends CoreContainerScreen<ToolSettingsMenu> {
    private static final int WIDTH = 262;
    private static final int HEIGHT = 268;
    private static final int LABEL = 8;
    private static final int CONTROL = 64;
    private static final int WHEEL = 64;
    private static final int WHEEL_X = 176;
    private static final int FILTER_Y = 144;
    private static final int CHIPS_Y = 120;

    private record Label(String setting, int y) {
    }

    private final List<Label> labels = new ArrayList<>();
    private TextButton filter;

    public ToolSettingsScreen(ToolSettingsMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, WIDTH, HEIGHT);
    }

    private ItemStack tool() {
        return menu.tool(minecraft.player);
    }

    private void send(String setting, int value) {
        sendButton(ToolSettingsMenu.button(setting, value));
    }

    private static Component name(String setting) {
        return Component.translatable("gui.arctools." + setting);
    }

    @Override
    protected void initWidgets() {
        labels.clear();
        filter = null;
        Kind kind = Gear.kind(tool());
        if (kind == null) {
            return;
        }
        int y = panelTop() + 18;
        addRenderableWidget(new ColorWheel(panelLeft() + WHEEL_X, y + 12, WHEEL, () -> Gear.color(tool()),
                rgb -> send("color", rgb), name("color")));
        addRenderableWidget(new TextButton(panelLeft() + WHEEL_X, y + 16 + ColorWheel.heightFor(WHEEL), ColorWheel.widthFor(WHEEL),
                name("color.default"), () -> send("color", ToolSettingsMenu.OWN_COLOR)));
        if (kind.digs()) {
            addRenderableWidget(new SlideSwitch(panelLeft() + LABEL, y, () -> Gear.safe(tool()), () -> send("safe", 0), name("safe")));
            y += 17;
        }
        if (kind == Kind.LANTERN) {
            addRenderableWidget(new SlideSwitch(panelLeft() + LABEL, y, () -> Gear.lit(tool()), () -> send("on", 0), name("on")));
            y += 17;
            addRenderableWidget(new SlideSwitch(panelLeft() + LABEL, y, () -> Gear.setting(tool(), "glow", 1) != 0, () -> send("glow", 0), name("glow")));
            y += 17;
        }
        y = slider(y, "volume", 0, 100, () -> Math.round(Gear.volume(tool()) * 100));
        Map<String, Integer> fitted = Gear.fitted(tool());
        Upgrades full = new Upgrades(fitted);
        if (kind.digs() && kind != Kind.AXE) {
            y = slider(y, "width", 1, full.width(), () -> Gear.upgrades(tool()).width());
            y = slider(y, "height", 1, full.height(), () -> Gear.upgrades(tool()).height());
            if (kind != Kind.HOE) {
                y = slider(y, "depth", 1, full.depth(), () -> Gear.upgrades(tool()).depth());
            }
        }
        if (kind == Kind.PICKAXE) {
            y = slider(y, "vein", 0, ToolRules.vein(fitted), () -> Gear.vein(tool()));
        }
        if (kind == Kind.AXE) {
            y = slider(y, "timber", 0, ToolRules.timber(fitted), () -> Gear.timber(tool()));
        }
        if (kind == Kind.LANTERN) {
            slider(y, "light", 1, 15, () -> Gear.lightLevel(tool()));
        }
        if (kind.digs()) {
            filter = addRenderableWidget(new TextButton(panelLeft() + CONTROL, panelTop() + FILTER_Y - 1, 60, Component.empty(),
                    () -> send("filter", 0)));
            labels.add(new Label("filter", panelTop() + FILTER_Y + 1));
            for (int i = 0; i < Gear.FILTER_SLOTS; i++) {
                int slot = i;
                addRenderableWidget(new GhostSlot(panelLeft() + ToolSettingsMenu.INVENTORY_X - 1 + i * 18, panelTop() + FILTER_Y + 16, () -> item(slot),
                        ItemStack.EMPTY, () -> send("item" + slot, 0), name("filter"))
                        .onDrop(stack -> send("item" + slot, BuiltInRegistries.ITEM.getId(stack.getItem()) + 1)));
            }
        }
    }

    private ItemStack item(int slot) {
        String id = Gear.filterItems(tool()).get(slot);
        return id.isEmpty() ? ItemStack.EMPTY : new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(id)));
    }

    /** A slider from {@code least} to what the chips allow; none when they allow nothing to turn. */
    private int slider(int y, String setting, int least, int most, IntSupplier value) {
        if (most <= least) {
            return y;
        }
        addRenderableWidget(new ValueSlider(panelLeft() + CONTROL, y, 104, least, most, value::getAsInt,
                v -> send(setting, v), name(setting)));
        labels.add(new Label(setting, y + 2));
        return y + 14;
    }

    @Override
    protected void updateWidgets() {
        if (filter != null) {
            filter.setMessage(Component.translatable("gui.arctools.filter." + Gear.setting(tool(), "filter", 0)));
        }
    }

    private List<String> shownChips() {
        Kind kind = Gear.kind(tool());
        if (kind == null) {
            return List.of();
        }
        Map<String, Integer> fitted = Gear.fitted(tool());
        return kind.slots.stream().filter(chip -> fitted.getOrDefault(chip, 0) > 0).toList();
    }

    /** The name and level of the fitted chip under the mouse. */
    @Override
    protected void drawLabels(Canvas canvas, int mouseX, int mouseY) {
        super.drawLabels(canvas, mouseX, mouseY);
        int index = 0;
        for (String augment : shownChips()) {
            int left = panelLeft() + LABEL + index++ * 18;
            int top = panelTop() + CHIPS_Y;
            if (mouseX >= left && mouseX < left + 18 && mouseY >= top && mouseY < top + 18) {
                int level = Gear.fitted(tool()).getOrDefault(augment, 0);
                Component chip = new ItemStack(Augments.chip(augment)).getHoverName();
                canvas.tooltip(List.of(level > 1 ? chip.copy().append(" " + level) : chip), mouseX, mouseY);
            }
        }
    }

    @Override
    protected void drawBackground(Canvas canvas, int mouseX, int mouseY, float partialTick) {
        super.drawBackground(canvas, mouseX, mouseY, partialTick);
        int x = panelLeft() + LABEL;
        canvas.text(name("color"), panelLeft() + WHEEL_X, panelTop() + 20, canvas.color(Color.TEXT));
        for (Label label : labels) {
            canvas.text(name(label.setting()), x, label.y(), canvas.color(Color.TEXT));
        }
        int index = 0;
        for (String augment : shownChips()) {
            int left = x + index++ * 18;
            int top = panelTop() + CHIPS_Y;
            int level = Gear.fitted(tool()).getOrDefault(augment, 0);
            canvas.fakeItem(new ItemStack(Augments.chip(augment)), left, top);
            if (level > 1) {
                canvas.nextLayer();
                canvas.fill(left + 9, top + 7, left + 17, top + 17, 0xE0101016);
                canvas.shadowText(Component.literal(Integer.toString(level)), left + 11, top + 9, 0xFFFFFFFF);
            }
        }
    }
}
