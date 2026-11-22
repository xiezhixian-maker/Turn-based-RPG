package rpg.app;

import rpg.ui.ConsoleView;
import rpg.ui.InputHandler;

/** Entry point: wires the console view, the input handler and the game loop. */
public final class Main {

    private Main() {
    }

    public static void main(String[] args) {
        ConsoleView view = new ConsoleView();
        InputHandler input = new InputHandler(System.in);
        new Game(view, input).start();
    }
}
