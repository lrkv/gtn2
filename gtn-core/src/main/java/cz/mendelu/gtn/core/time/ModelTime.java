package cz.mendelu.gtn.core.time;

public final class ModelTime {

    public static final int DAY = 24 * 3600;

    private ModelTime() {
    }
    public static int parse(String text) {
        String[] parts = text.trim().split(":");
        if (parts.length < 2 || parts.length > 3) {
            throw new IllegalArgumentException("Invalid time: " + text);
        }
        int h = Integer.parseInt(parts[0]);
        int m = Integer.parseInt(parts[1]);
        int s = parts.length == 3 ? Integer.parseInt(parts[2]) : 0;
        if (h < 0 || m < 0 || m > 59 || s < 0 || s > 59) {
            throw new IllegalArgumentException("Invalid time: " + text);
        }
        return h * 3600 + m * 60 + s;
    }

    public static String format(int seconds) {
        int t = Math.floorMod(seconds, DAY);
        return String.format("%d:%02d:%02d", t / 3600, (t / 60) % 60, t % 60);
    }
}
