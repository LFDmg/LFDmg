package lfdmg.client26;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

public final class MenuState {
    public enum Page { HOME, SELECT_ITEM }
    private final ArrayDeque<Page> pages = new ArrayDeque<>(List.of(Page.HOME));
    private final List<Integer> slots = new ArrayList<>();

    public Page page() { return pages.getFirst(); }
    public void open(Page page) { pages.push(page); }
    public void back() { if (pages.size() > 1) pages.pop(); }
    public int count() { return slots.size(); }
    public boolean contains(int slot) { return slots.contains(slot); }
    public int slotAt(int index) { return index < slots.size() ? slots.get(index) : -1; }
    public void toggle(int slot) {
        if (slot < 0 || slot >= 36) return;
        if (!slots.remove(Integer.valueOf(slot))) slots.add(slot);
    }
}
