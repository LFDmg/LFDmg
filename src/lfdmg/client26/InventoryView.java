package lfdmg.client26;

/** Layout uses Minecraft GUI coordinates. The fourth row represents the hotbar. */
public record InventoryView(int left, int top, int width, int height, int pitch) {
    public static InventoryView fit(int width, int height) {
        int w = Math.min(544, width - 12);
        int pitch = Math.clamp(Math.min((w - 146) / 9, (height - 154) / 4), 18, 32);
        int h = 110 + 4 * pitch;
        return new InventoryView((width - w) / 2, (height - h) / 2, w, h, pitch);
    }
    public int gridX() { return left + 14; }
    public int gridY() { return top + 67; }
    public int x(int slot) { return gridX() + slot % 9 * pitch; }
    public int y(int slot) { return gridY() + (slot < 9 ? 3 * pitch + 5 : (slot / 9 - 1) * pitch); }
    public int rightX() { return left + 27 + 9 * pitch; }
    public int rightWidth() { return left + width - 8 - rightX(); }
    public int selectedPitch() { return Math.min((rightWidth() - 8) / 6, (height - 77) / 6); }
    public int selectedX(int index) {
        return rightX() + (rightWidth() - 6 * selectedPitch()) / 2 + index % 6 * selectedPitch();
    }
    public int selectedY(int index) { return gridY() + index / 6 * selectedPitch(); }

    public static int iconSize(int slotSize) { return Math.clamp(slotSize - 2, 16, 24); }

    public int hoveredSlot(int i, double mx, double my, MenuState state) {
        if (inside(mx - x(i), my - y(i), pitch)) return i;
        if (inside(mx - selectedX(i), my - selectedY(i), selectedPitch())) return state.slotAt(i);
        return -1;
    }
    private static boolean inside(double dx, double dy, int pitch) {
        return dx >= 0 && dx < pitch - 1 && dy >= 0 && dy < pitch - 1;
    }
}
