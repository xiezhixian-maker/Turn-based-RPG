package rpg.model;

/**
 * The battle row a monster stands in.
 *
 * <p>Rows only matter for target selection: while any living monster is in the
 * front row, monsters in the back row cannot be chosen by single-target actions.
 * Area skills still hit every row. Turn order is decided by SPD, not by row.</p>
 */
public enum MonsterRow {

    FRONT("front row"),
    BACK("back row");

    private final String label;

    MonsterRow(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
