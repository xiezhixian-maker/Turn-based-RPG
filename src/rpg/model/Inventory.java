package rpg.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * A very small inventory: a fixed-capacity list of items. Stacking is deliberately
 * not implemented, which keeps the save format and the UI simple.
 */
public class Inventory {

    public static final int CAPACITY = 20;

    private final List<Item> items = new ArrayList<>();

    /** @return false when the inventory is full */
    public boolean add(Item item) {
        if (item == null || isFull()) {
            return false;
        }
        items.add(item);
        return true;
    }

    public boolean remove(Item item) {
        return items.remove(item);
    }

    public List<Item> getItems() {
        return Collections.unmodifiableList(items);
    }

    public int size() {
        return items.size();
    }

    public boolean isEmpty() {
        return items.isEmpty();
    }

    public boolean isFull() {
        return items.size() >= CAPACITY;
    }

    public void clear() {
        items.clear();
    }

    /** @return the first item with the given id, or null */
    public Item findById(String id) {
        for (Item item : items) {
            if (item.getId().equals(id)) {
                return item;
            }
        }
        return null;
    }
}
