package rpg.battle;

/**
 * The player-visible effects of one action: log lines plus a flag telling the
 * engine that the battle is over (a successful escape).
 */
public class ActionResult {

    private final java.util.List<String> messages = new java.util.ArrayList<>();
    private boolean battleEnding;

    public void add(String message) {
        if (message != null && !message.isEmpty()) {
            messages.add(message);
        }
    }

    public java.util.List<String> getMessages() {
        return messages;
    }

    public boolean isBattleEnding() {
        return battleEnding;
    }

    public void setBattleEnding(boolean battleEnding) {
        this.battleEnding = battleEnding;
    }
}
