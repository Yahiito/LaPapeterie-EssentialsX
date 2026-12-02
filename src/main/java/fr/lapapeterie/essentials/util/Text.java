package fr.lapapeterie.essentials.util;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Couleurs « & » et durées. */
public final class Text {
    private static final Pattern AMP = Pattern.compile("&([0-9a-fk-orA-FK-OR])");
    private static final Pattern SECTION = Pattern.compile("§[0-9a-fk-orA-FK-OR]");
    private static final Pattern DURATION = Pattern.compile("(\\d+)(mo|[smhdjwa])", Pattern.CASE_INSENSITIVE);

    private Text() {}

    /** &6Texte → §6Texte */
    public static String colorize(String s) {
        if (s == null) return "";
        return AMP.matcher(s).replaceAll("§$1");
    }

    /** Retire les codes couleur (& et §). */
    public static String strip(String s) {
        if (s == null) return "";
        return SECTION.matcher(AMP.matcher(s).replaceAll("")).replaceAll("");
    }

    /**
     * « 1d2h30m », « 45s », « 2w », « 1mo ». Unités : s, m, h, d/j, w, mo, a (an).
     * @return la durée en millisecondes, ou -1 si invalide.
     */
    public static long parseDuration(String s) {
        if (s == null || s.isEmpty()) return -1;
        Matcher m = DURATION.matcher(s);
        long total = 0;
        int end = 0;
        while (m.find()) {
            if (m.start() != end) return -1;
            end = m.end();
            long n = Long.parseLong(m.group(1));
            total += switch (m.group(2).toLowerCase(Locale.ROOT)) {
                case "s" -> n * 1000L;
                case "m" -> n * 60_000L;
                case "h" -> n * 3_600_000L;
                case "d", "j" -> n * 86_400_000L;
                case "w" -> n * 7 * 86_400_000L;
                case "mo" -> n * 30 * 86_400_000L;
                case "a" -> n * 365 * 86_400_000L;
                default -> 0;
            };
        }
        return end == s.length() && total > 0 ? total : -1;
    }

    /** 93784000 → « 1j 2h 3min 4s » */
    public static String formatDuration(long millis) {
        long s = Math.max(0, millis) / 1000;
        long d = s / 86400, h = (s % 86400) / 3600, m = (s % 3600) / 60, sec = s % 60;
        StringBuilder b = new StringBuilder();
        if (d > 0) b.append(d).append("j ");
        if (h > 0) b.append(h).append("h ");
        if (m > 0) b.append(m).append("min ");
        if (sec > 0 || b.length() == 0) b.append(sec).append("s");
        return b.toString().trim();
    }
}
