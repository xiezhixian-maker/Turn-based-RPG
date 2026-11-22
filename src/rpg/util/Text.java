package rpg.util;

/**
 * ASCII-only text helpers. The game deliberately avoids ANSI escape codes and
 * non-ASCII characters so it renders the same in every terminal.
 */
public final class Text {

    private Text() {
    }

    /** Repeats a character {@code count} times. */
    public static String repeat(char c, int count) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < count; i++) {
            sb.append(c);
        }
        return sb.toString();
    }

    /** Pads the text on the right with spaces until it is {@code width} wide. */
    public static String padRight(String text, int width) {
        StringBuilder sb = new StringBuilder(text == null ? "" : text);
        while (sb.length() < width) {
            sb.append(' ');
        }
        return sb.toString();
    }

    /** Left-aligns {@code left} and right-aligns {@code right} on one line of {@code width}. */
    public static String twoColumn(String left, String right, int width) {
        String l = left == null ? "" : left;
        String r = right == null ? "" : right;
        int gap = width - l.length() - r.length();
        if (gap < 1) {
            gap = 1;
        }
        return l + repeat(' ', gap) + r;
    }

    /** Renders a health / mana bar, e.g. {@code [#####-----]}. */
    public static String bar(int current, int max, int width) {
        int filled = 0;
        if (max > 0) {
            filled = (int) Math.round((double) current / max * width);
        }
        filled = Math.max(0, Math.min(width, filled));
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < width; i++) {
            sb.append(i < filled ? '#' : '-');
        }
        return sb.append(']').toString();
    }

    /** A section header such as {@code ==== TITLE ====}, at most {@code width} wide. */
    public static String heading(String title) {
        return heading(title, 64);
    }

    /** A section header padded to exactly {@code width} characters when it fits. */
    public static String heading(String title, int width) {
        String inner = " " + title + " ";
        if (inner.length() > width - 6) {
            inner = " " + title.substring(0, Math.max(1, width - 8)) + " ";
        }
        int fill = Math.max(2, width - 4 - inner.length());
        return repeat('=', 4) + inner + repeat('=', fill);
    }

    /** A thin separator line. */
    public static String separator(int width) {
        return repeat('-', width);
    }
}
