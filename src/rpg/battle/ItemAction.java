package rpg.battle;

import rpg.model.Combatant;
import rpg.model.Item;
import rpg.model.Player;

/** Uses a consumable from the player's inventory. */
public class ItemAction implements BattleAction {

    private final Player player;
    private final Item item;

    public ItemAction(Player player, Item item) {
        this.player = player;
        this.item = item;
    }

    public Item getItem() {
        return item;
    }

    @Override
    public ActionType getType() {
        return ActionType.ITEM;
    }

    @Override
    public String getLabel() {
        return item == null ? "Item" : item.getName();
    }

    @Override
    public ActionResult execute(BattleContext context, Combatant actor) {
        ActionResult result = new ActionResult();
        if (item == null) {
            return result;
        }
        String message = player.useItem(item);
        if (message != null) {
            result.add(message);
        }
        return result;
    }
}
