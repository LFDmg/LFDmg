package lfdmg.client26;

import net.minecraft.client.gui.components.PlayerFaceExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.components.Button;
import net.minecraft.world.item.Items;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;


final class Dashboard extends Screen {
    private static final Identifier LOGO = Identifier.fromNamespaceAndPath("lfdmg", "icon.png");
    private static final int PANEL = 0xff191d29, TILE = 0xff242a38, LINE = 0xff394153;
    private static final int WHITE = 0xfff2f5ff, DIM = 0xffacb9d1, MINT = 0xff49ead0, GOLD = 0xffffc452;
    private static final int SELECTED_EDGE = 0xffb2ea73, SELECTED_HOVER = 0xffdaf7a2;
    private static final int SELECTED_TINT = 0x492fac48;
    private final LocalPlayer player;
    private final Inventory inventory;
    private final String version;
    private InventoryView layout;
    private final MenuState state = new MenuState();
    private final ItemStack[] snapshots = new ItemStack[36];
    private final ItemStack sword = new ItemStack(Items.GOLDEN_SWORD);
    Dashboard(LocalPlayer player) {
        super(Component.literal("LFDmg"));
        this.player = player;
        this.inventory = player.getInventory();
        version = FabricLoader.getInstance().getModContainer("lfdmg").orElseThrow()
            .getMetadata().getVersion().getFriendlyString();
    }

    boolean belongsTo(LocalPlayer current) {
        return player == current && inventory == current.getInventory();
    }

    private static void rounded(GuiGraphicsExtractor g, int x, int y, int w, int h, int color) {
        g.fill(x + 3, y, x + w - 3, y + 1, color);
        g.fill(x + 1, y + 1, x + w - 1, y + 3, color);
        g.fill(x, y + 3, x + w, y + h - 3, color);
        g.fill(x + 1, y + h - 3, x + w - 1, y + h - 1, color);
        g.fill(x + 3, y + h - 1, x + w - 3, y + h, color);
    }

    private void label(GuiGraphicsExtractor g, String value, int x, int y, int max, int color) {
        String shown = font.width(value) <= max ? value : font.plainSubstrByWidth(value, max - 7) + "…";
        g.text(font, shown, x, y, color, false);
    }

    @FunctionalInterface
    private interface Draw {
        void paint(GuiGraphicsExtractor graphics, int x, int y, boolean hover);
    }

    private static final class Control extends Button {
        private final Draw draw;
        Control(String title, int x, int y, int w, int h, Runnable action, Draw draw) {
            super(x, y, w, h, Component.literal(title), button -> action.run(), DEFAULT_NARRATION);
            this.draw = draw;
        }
        @Override protected void extractContents(GuiGraphicsExtractor g, int mx, int my, float delta) {
            draw.paint(g, getX(), getY(), isHoveredOrFocused());
        }
    }

    @Override public boolean isPauseScreen() { return false; }

    @Override protected void init() {
        refreshSelections();
        layout = InventoryView.fit(width, height);
        int x = layout.left(), y = layout.top(), w = layout.width();
        addRenderableWidget(new Control("Close", x + w - 32, y + 8, 23, 23, this::onClose,
            (g, bx, by, hover) -> {
                rounded(g, bx, by, 23, 23, hover ? 0xff944659 : LINE);
                g.text(font, "×", bx + 9, by + 7, WHITE, false);
            }));
        if (state.page() == MenuState.Page.HOME) {
            home();
        } else {
            addRenderableWidget(new Control("Back", x + 8, y + 6, 36, 28, () -> {
                state.back();
                rebuildWidgets();
            }, (g, bx, by, hover) -> {
                rounded(g, bx, by, 36, 28, hover ? LINE : TILE);
                arrow(g, bx + 10, by + 13, -1, WHITE);
            }));
            if (state.page() == MenuState.Page.SELECT_ITEM) picker();
        }
    }

    private static void arrow(GuiGraphicsExtractor g, int x, int y, int direction, int color) {
        g.fill(x, y, x + 16, y + 2, color);
        for (int i = 0; i < 7; i++) {
            int dx = direction == 1 ? 14 - i : i;
            g.fill(x + dx, y - i, x + dx + 2, y - i + 2, color);
            g.fill(x + dx, y + i, x + dx + 2, y + i + 2, color);
        }
    }

    private void home() {
        int w = layout.width() - 16;
        addRenderableWidget(new Control("Select Item", layout.left() + 8, layout.top() + 46, w, 52, () -> {
            state.open(MenuState.Page.SELECT_ITEM);
            rebuildWidgets();
        }, (g, x, y, hover) -> {
            rounded(g, x, y, w, 52, hover ? MINT : 0xff286263);
            rounded(g, x + 1, y + 1, w - 2, 50, hover ? 0xff215251 : 0xff16383f);
            rounded(g, x + 10, y + 10, 32, 32, 0xff10262f);
            g.item(sword, x + 18, y + 18);
            g.text(font, "Select Item", x + 51, y + 13, WHITE, false);
            g.text(font, "Choose gear from your inventory", x + 51, y + 29, MINT, false);
            arrow(g, x + w - 32, y + 25, 1, MINT);
        }));
    }

    private void toggle(int slot) {
        if (slot < 0) return;
        ItemStack stack = inventory.getItem(slot);
        if (!state.contains(slot) && stack.isEmpty()) return;
        state.toggle(slot);
        snapshots[slot] = state.contains(slot) ? stack.copy() : null;
    }

    @Override public void tick() {
        if (!belongsTo(minecraft.player)) {
            onClose();
            return;
        }
        refreshSelections();
    }

    private void refreshSelections() {
        for (int i = 0; i < snapshots.length; i++) {
            if (snapshots[i] != null && !ItemStack.isSameItemSameComponents(snapshots[i], inventory.getItem(i)))
                toggle(i);
        }
    }

    private void picker() {
        int size = layout.pitch() - 1, rightSize = layout.selectedPitch() - 1;
        for (int i = 0; i < 36; i++) {
            int index = i;
            addRenderableWidget(new Control("Inventory " + (i + 1), layout.x(i), layout.y(i), size, size,
                () -> toggle(index), (g, x, y, hover) -> slot(g, x, y, size, index, false, hover)));
            addRenderableWidget(new Control("Remove item " + (i + 1), layout.selectedX(i), layout.selectedY(i),
                rightSize, rightSize, () -> toggle(state.slotAt(index)),
                (g, x, y, hover) -> slot(g, x, y, rightSize, state.slotAt(index), true, hover)));
        }
    }

    private void slot(GuiGraphicsExtractor g, int x, int y, int size, int index, boolean right, boolean hover) {
        boolean selected = !right && state.contains(index);
        int border = selected ? (hover ? SELECTED_HOVER : SELECTED_EDGE)
            : hover ? GOLD : right && index >= 0 ? MINT : !right && index < 9 ? 0xff48516a : LINE;
        rounded(g, x, y, size, size, border);
        rounded(g, x + 1, y + 1, size - 2, size - 2, hover && !selected ? 0xff423626 : 0xff141925);
        if (index < 0) return;
        ItemStack stack = inventory.getItem(index);
        if (stack.isEmpty()) return;

        int iconSize = InventoryView.iconSize(size);
        float scale = iconSize / 16f;
        var pose = g.pose();
        pose.pushMatrix();
        pose.translate(x + (size - iconSize) / 2f, y + (size - iconSize) / 2f);
        pose.scale(scale, scale);
        g.item(stack, 0, 0);
        g.itemDecorations(font, stack, 0, 0, selected ? "" : null);
        pose.popMatrix();

        if (selected) {
            g.fill(x + 2, y + 2, x + size - 2, y + size - 2, SELECTED_TINT);
            int checkX = x + size - 8, checkY = y + size - 6;
            g.fill(checkX - 1, checkY - 2, checkX + 7, checkY + 5, 0xd91c3023);
            g.fill(checkX, checkY, checkX + 2, checkY + 2, SELECTED_EDGE);
            g.fill(checkX + 2, checkY + 2, checkX + 4, checkY + 4, SELECTED_EDGE);
            g.fill(checkX + 4, checkY, checkX + 5, checkY + 3, SELECTED_EDGE);
            g.fill(checkX + 5, checkY - 1, checkX + 6, checkY + 2, SELECTED_EDGE);
            if (stack.getCount() > 1) {
                String count = Integer.toString(stack.getCount());
                g.text(font, count, x + size - 2 - font.width(count), y + 2, WHITE, true);
            }
        }
    }

    private void playerHeader(GuiGraphicsExtractor g, int right, int y) {
        String name = player.getName().getString();
        int maxName = 90;
        int labelWidth = Math.min(font.width(name), maxName);
        PlayerFaceExtractor.extractRenderState(g, player.getSkin(), right - labelWidth - 21, y + 12, 16);
        label(g, name, right - labelWidth, y + 16, maxName, WHITE);
    }

    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
        int x = layout.left(), y = layout.top(), w = layout.width();
        int h = state.page() == MenuState.Page.HOME ? 108 : layout.height();
        rounded(g, x - 1, y - 1, w + 2, h + 2, LINE);
        rounded(g, x, y, w, h, PANEL);
        g.fill(x + 8, y + 39, x + w - 8, y + 40, LINE);
        boolean home = state.page() == MenuState.Page.HOME;
        if (home) {
            g.blit(RenderPipelines.GUI_TEXTURED, LOGO, x + 9, y + 6, 0, 0, 28, 28, 28, 28);
            g.text(font, "LFDmg", x + 44, y + 9, WHITE, false);
            g.text(font, version, x + 44, y + 22, DIM, false);

        } else {
            g.text(font, "Select Item", x + 53, y + 15, WHITE, false);
            rounded(g, x + 8, y + 45, layout.pitch() * 9 + 12, layout.pitch() * 4 + 33, TILE);
            rounded(g, layout.rightX(), y + 45, layout.rightWidth(), h - 51, TILE);
            g.text(font, "Inventory", x + 16, y + 52, WHITE, false);
            g.text(font, "Selected Items", layout.rightX() + 6, y + 52, MINT, false);
            String count = state.count() + "/36";
            g.text(font, count, x + w - 14 - font.width(count), y + 52, DIM, false);
        }
        playerHeader(g, x + w - 42, y);
        super.extractRenderState(g, mx, my, delta);
        if (!home) {
            for (int i = 0; i < 36; i++) {
                int slot = layout.hoveredSlot(i, mx, my, state);
                if (slot >= 0 && !inventory.getItem(slot).isEmpty()) {
                    g.setTooltipForNextFrame(font, inventory.getItem(slot), mx, my);
                    break;
                }
            }
        }
    }
}
