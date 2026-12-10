package com.example.examplemod.client.donut;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Reads rank words, star markers, and Donut-style team ranks out of tab text. */
public final class StaffMatcher {

    public static final String DEFAULT_RANKS =
        "owner, co-owner, manager, admin, administrator, developer, dev, sr-admin, sr-mod, senior-mod, "
            + "moderator, mod, trial-mod, sr-helper, senior-helper, helper, trial-helper, support, staff";

    private static final Pattern TEAM_RANK = Pattern.compile("^(\\d{2})-");
    private static final Map<String, String> LABELS = Map.ofEntries(
        Map.entry("owner", "Owner"),
        Map.entry("coowner", "Co-Owner"),
        Map.entry("manager", "Manager"),
        Map.entry("admin", "Admin"),
        Map.entry("administrator", "Admin"),
        Map.entry("sradmin", "Sr. Admin"),
        Map.entry("developer", "Dev"),
        Map.entry("dev", "Dev"),
        Map.entry("srmod", "Sr. Mod"),
        Map.entry("seniormod", "Sr. Mod"),
        Map.entry("moderator", "Mod"),
        Map.entry("mod", "Mod"),
        Map.entry("trialmod", "Trial Mod"),
        Map.entry("srhelper", "Sr. Helper"),
        Map.entry("seniorhelper", "Sr. Helper"),
        Map.entry("helper", "Helper"),
        Map.entry("trialhelper", "Trial Helper"),
        Map.entry("support", "Support"),
        Map.entry("staff", "Staff"),
        Map.entry("builder", "Builder")
    );
    private static final int[] MARKERS = {0x2605, 0x2606, 0x2726, 0x2727, 0x272A, 0x272F, 0x2730, 0x2B50};
    private static final Map<Integer, Character> SMALL_CAPS = smallCaps();

    private final Map<String, Integer> wordIndex = new HashMap<>();
    private final List<String> folded = new ArrayList<>();
    private final List<String> labels = new ArrayList<>();

    public StaffMatcher() {
        for (String raw : DEFAULT_RANKS.split(",")) {
            String typed = raw.trim();
            String key = fold(typed).replace(" ", "");
            if (!key.isEmpty() && !this.wordIndex.containsKey(key)) {
                this.wordIndex.put(key, this.folded.size());
                this.folded.add(key);
                this.labels.add(LABELS.getOrDefault(key, capitalize(typed)));
            }
        }
    }

    public Match match(String name, String... texts) {
        if (name == null || name.isEmpty()) {
            return null;
        }
        StringBuilder combined = new StringBuilder();
        for (String text : texts) {
            if (text != null && !text.isEmpty()) {
                combined.append(text).append(' ');
            }
        }
        String around = withoutName(stripCodes(combined.toString()), name);
        int rank = this.bestRank(around);
        if (rank >= 0) {
            return new Match(this.labels.get(rank), rank);
        }
        int teamRank = teamRank(around);
        if (teamRank >= 0 && teamRank <= 5) {
            return new Match(teamRank < 10 ? "0" + teamRank : Integer.toString(teamRank), this.labels.size() + teamRank);
        }
        if (hasMarker(around)) {
            return new Match("Staff", this.labels.size() + 100);
        }
        return null;
    }

    public static int teamRank(String teamName) {
        if (teamName == null || teamName.length() < 3) {
            return -1;
        }
        Matcher matcher = TEAM_RANK.matcher(teamName.trim());
        return matcher.lookingAt() ? Integer.parseInt(matcher.group(1)) : -1;
    }

    private int bestRank(String text) {
        List<String> tokens = tokens(text);
        int best = Integer.MAX_VALUE;
        for (int index = 0; index < tokens.size(); ) {
            int spanUsed = 0;
            for (int span = Math.min(3, tokens.size() - index); span >= 1; span--) {
                Integer found = this.wordIndex.get(String.join("", tokens.subList(index, index + span)));
                if (found != null) {
                    best = Math.min(best, found);
                    spanUsed = span;
                    break;
                }
            }
            index += Math.max(1, spanUsed);
        }
        return best == Integer.MAX_VALUE ? -1 : best;
    }

    private static List<String> tokens(String text) {
        String foldedText = fold(text);
        List<String> out = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        for (int index = 0; index < foldedText.length(); index++) {
            char character = foldedText.charAt(index);
            if (character >= 'a' && character <= 'z') {
                current.append(character);
            } else if (!current.isEmpty()) {
                out.add(current.toString());
                current.setLength(0);
            }
        }
        if (!current.isEmpty()) {
            out.add(current.toString());
        }
        return out;
    }

    static String stripCodes(String text) {
        if (text.indexOf('§') < 0) {
            return text;
        }
        StringBuilder out = new StringBuilder(text.length());
        for (int index = 0; index < text.length(); index++) {
            char character = text.charAt(index);
            if (character == '§') {
                index++;
            } else {
                out.append(character);
            }
        }
        return out.toString();
    }

    static String fold(String text) {
        String decomposed = Normalizer.normalize(text.replace('ǫ', 'q'), Normalizer.Form.NFKD);
        StringBuilder out = new StringBuilder(decomposed.length());
        for (int index = 0; index < decomposed.length(); ) {
            int codePoint = decomposed.codePointAt(index);
            index += Character.charCount(codePoint);
            if (Character.getType(codePoint) == Character.NON_SPACING_MARK) {
                continue;
            }
            Character small = SMALL_CAPS.get(codePoint);
            if (small != null) {
                out.append(small);
                continue;
            }
            int lower = Character.toLowerCase(codePoint);
            out.append(lower >= 'a' && lower <= 'z' ? (char) lower : ' ');
        }
        return out.toString();
    }

    private static boolean hasMarker(String text) {
        for (int index = 0; index < text.length(); ) {
            int codePoint = text.codePointAt(index);
            index += Character.charCount(codePoint);
            for (int marker : MARKERS) {
                if (codePoint == marker) {
                    return true;
                }
            }
            if ((codePoint >= 0xE000 && codePoint <= 0xF8FF)
                || (codePoint >= 0xF0000 && codePoint <= 0xFFFFD)
                || (codePoint >= 0x100000 && codePoint <= 0x10FFFD)) {
                return true;
            }
        }
        return false;
    }

    private static String withoutName(String text, String name) {
        String lowerText = text.toLowerCase(Locale.ROOT);
        String lowerName = name.toLowerCase(Locale.ROOT);
        int at = lowerText.indexOf(lowerName);
        if (at < 0) {
            return text;
        }
        StringBuilder out = new StringBuilder(text.length());
        int from = 0;
        while (at >= 0) {
            out.append(text, from, at).append(' ');
            from = at + lowerName.length();
            at = lowerText.indexOf(lowerName, from);
        }
        return out.append(text, from, text.length()).toString();
    }

    private static String capitalize(String word) {
        String trimmed = word.trim();
        if (trimmed.isEmpty()) {
            return "Staff";
        }
        return Character.toUpperCase(trimmed.charAt(0)) + trimmed.substring(1);
    }

    private static Map<Integer, Character> smallCaps() {
        int[] codePoints = {
            7424, 665, 7428, 7429, 7431, 42800, 610, 668, 618, 7434, 7435, 671, 7437, 628, 7439, 7448,
            42927, 640, 42801, 7451, 7452, 7456, 7457, 655, 7458
        };
        String letters = "abcdefghijklmnopqrstuvwyz";
        Map<Integer, Character> map = new HashMap<>();
        for (int index = 0; index < codePoints.length && index < letters.length(); index++) {
            map.put(codePoints[index], letters.charAt(index));
        }
        return Map.copyOf(map);
    }

    public record Match(String rank, int seniority) {
    }
}
