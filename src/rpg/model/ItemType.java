package rpg.model;

/** Broad category of an item, used by the inventory and the battle menu. */
public enum ItemType {

    CONSUMABLE("Consumable", false),
    WEAPON("Weapon", true),
    ARMOR("Armor", true),
    ACCESSORY("Accessory", true);

    private final String displayName;
    private final boolean equipment;

    ItemType(String displayName, boolean equipment) {
        this.displayName = displayName;
        this.equipment = equipment;
    }

    public String getDisplayName() {
        return displayName;
    }

    public boolean isEquipment() {
        return equipment;
    }
}
