package com.emon.keyboard;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Parses recognized speech utterances into cursor actions:
 * - Bangla & English voice commands (punctuation, new line, space, delete last word, clear all)
 * - Smart Bangla spoken digit conversion in clear number context
 * - Smart auto-spacing and English sentence auto-capitalization
 */
public final class VoiceTextProcessor {

    public enum ActionType {
        COMMIT_TEXT,
        COMMIT_PUNCTUATION,
        NEW_LINE,
        SPACE,
        DELETE_LAST_WORD,
        CLEAR_ALL
    }

    public static final class Action {
        public final ActionType type;
        public final String text;

        public Action(ActionType type, String text) {
            this.type = type;
            this.text = text;
        }
    }

    private static final Map<String, String> BN_NUMBER_WORDS = new HashMap<>();
    private static final Set<String> BN_NUMBER_CONTEXT_KEYWORDS = new HashSet<>(Arrays.asList(
            "নম্বর", "নাম্বার", "কোড", "পিন", "টাকা", "তারিখ", "বয়স", "বয়স",
            "রুম", "ফোন", "মোবাইল", "ওটিপি", "otp", "number", "code", "pin"
    ));

    static {
        BN_NUMBER_WORDS.put("শূন্য", "০");
        BN_NUMBER_WORDS.put("শূণ্য", "০");
        BN_NUMBER_WORDS.put("জিরো", "০");
        BN_NUMBER_WORDS.put("এক", "১");
        BN_NUMBER_WORDS.put("দুই", "২");
        BN_NUMBER_WORDS.put("তিন", "৩");
        BN_NUMBER_WORDS.put("চার", "৪");
        BN_NUMBER_WORDS.put("পাঁচ", "৫");
        BN_NUMBER_WORDS.put("পাচ", "৫");
        BN_NUMBER_WORDS.put("ছয়", "৬");
        BN_NUMBER_WORDS.put("ছয়", "৬");
        BN_NUMBER_WORDS.put("সাত", "৭");
        BN_NUMBER_WORDS.put("আট", "৮");
        BN_NUMBER_WORDS.put("নয়", "৯");
        BN_NUMBER_WORDS.put("নয়", "৯");
        BN_NUMBER_WORDS.put("দশ", "১০");
    }

    private VoiceTextProcessor() {
    }

    /**
     * Converts raw speech text into ordered editor actions without writing command words.
     */
    public static List<Action> processUtterance(String rawText, boolean isBangla, boolean capitalizeStart) {
        List<Action> actions = new ArrayList<>();
        if (rawText == null) {
            return actions;
        }
        String trimmed = rawText.trim();
        if (trimmed.isEmpty()) {
            return actions;
        }

        // Split on whitespace while preserving token order
        String[] tokens = trimmed.split("\\s+");
        if (isBangla) {
            tokens = convertContextualBanglaNumbers(tokens);
        }

        StringBuilder buffer = new StringBuilder();
        boolean capNext = !isBangla && capitalizeStart;

        int i = 0;
        while (i < tokens.length) {
            String t1 = normalizeToken(tokens[i]);
            String t2 = (i + 1 < tokens.length) ? normalizeToken(tokens[i + 1]) : "";
            String t3 = (i + 2 < tokens.length) ? normalizeToken(tokens[i + 2]) : "";

            // 3-word commands
            if (isThreeWordCommand(t1, t2, t3)) {
                flushBuffer(actions, buffer, isBangla, capNext);
                capNext = false;
                actions.add(new Action(ActionType.CLEAR_ALL, ""));
                i += 3;
                continue;
            }

            // 2-word commands
            Action twoWord = matchTwoWordCommand(t1, t2);
            if (twoWord != null) {
                flushBuffer(actions, buffer, isBangla, capNext);
                capNext = (!isBangla && twoWord.type == ActionType.NEW_LINE);
                actions.add(twoWord);
                i += 2;
                continue;
            }

            // 1-word commands
            Action oneWord = matchOneWordCommand(t1);
            if (oneWord != null) {
                flushBuffer(actions, buffer, isBangla, capNext);
                if (!isBangla && (oneWord.type == ActionType.NEW_LINE
                        || "?".equals(oneWord.text)
                        || "!".equals(oneWord.text)
                        || "।".equals(oneWord.text))) {
                    capNext = true;
                } else if (oneWord.type != ActionType.SPACE) {
                    capNext = false;
                }
                actions.add(oneWord);
                i += 1;
                continue;
            }

            if (buffer.length() > 0) {
                buffer.append(' ');
            }
            buffer.append(tokens[i]);
            i++;
        }

        flushBuffer(actions, buffer, isBangla, capNext);
        return actions;
    }

    /**
     * Converts spoken Bangla number words to Bangla digits only in clear number contexts:
     * - Entire utterance is a single number word ("তিন" -> "৩")
     * - 2+ consecutive number words ("এক দুই তিন" -> "১ ২ ৩")
     * - Adjacent to a number keyword ("নম্বর এক", "কোড চার পাঁচ") or existing digit
     * Keeps normal prose words untouched ("আমি এক দিন যাবো" -> stays "এক").
     */
    static String[] convertContextualBanglaNumbers(String[] rawTokens) {
        String[] out = Arrays.copyOf(rawTokens, rawTokens.length);
        int n = out.length;
        if (n == 0) {
            return out;
        }
        if (n == 1) {
            String mapped = BN_NUMBER_WORDS.get(normalizeToken(out[0]));
            if (mapped != null) {
                out[0] = mapped;
            }
            return out;
        }

        boolean[] isNum = new boolean[n];
        for (int i = 0; i < n; i++) {
            isNum[i] = BN_NUMBER_WORDS.containsKey(normalizeToken(out[i]));
        }

        for (int i = 0; i < n; i++) {
            if (!isNum[i]) {
                continue;
            }
            boolean prevIsNum = i > 0 && (isNum[i - 1] || containsDigit(out[i - 1]));
            boolean nextIsNum = i + 1 < n && (isNum[i + 1] || containsDigit(out[i + 1]));
            boolean prevIsKw = i > 0 && BN_NUMBER_CONTEXT_KEYWORDS.contains(normalizeToken(out[i - 1]));
            boolean nextIsKw = i + 1 < n && BN_NUMBER_CONTEXT_KEYWORDS.contains(normalizeToken(out[i + 1]));

            if (prevIsNum || nextIsNum || prevIsKw || nextIsKw) {
                out[i] = BN_NUMBER_WORDS.get(normalizeToken(out[i]));
            }
        }
        return out;
    }

    public static String applySmartCapitalization(String text, boolean shouldCapitalize) {
        if (!shouldCapitalize || text == null || text.isEmpty()) {
            return text;
        }
        char first = text.charAt(0);
        if (Character.isLetter(first) && Character.isLowerCase(first)) {
            return Character.toUpperCase(first) + text.substring(1);
        }
        return text;
    }

    public static boolean shouldCapitalizeAfter(CharSequence textBeforeCursor) {
        if (textBeforeCursor == null || textBeforeCursor.length() == 0) {
            return true;
        }
        String s = textBeforeCursor.toString();
        int i = s.length() - 1;
        while (i >= 0 && s.charAt(i) == ' ') {
            i--;
        }
        if (i < 0) {
            return true;
        }
        char last = s.charAt(i);
        return last == '\n' || last == '.' || last == '?' || last == '!' || last == '।';
    }

    public static String computeCommitPrefixSpace(CharSequence textBeforeCursor) {
        if (textBeforeCursor == null || textBeforeCursor.length() == 0) {
            return "";
        }
        char last = textBeforeCursor.charAt(textBeforeCursor.length() - 1);
        if (Character.isWhitespace(last)) {
            return "";
        }
        return " ";
    }

    private static void flushBuffer(List<Action> actions, StringBuilder buffer,
                                    boolean isBangla, boolean capitalizeFirst) {
        if (buffer.length() == 0) {
            return;
        }
        String text = buffer.toString().trim();
        buffer.setLength(0);
        if (text.isEmpty()) {
            return;
        }
        if (!isBangla && capitalizeFirst) {
            text = applySmartCapitalization(text, true);
        }
        actions.add(new Action(ActionType.COMMIT_TEXT, text));
    }

    private static boolean isThreeWordCommand(String t1, String t2, String t3) {
        return "সব".equals(t1) && "মুছে".equals(t2) && ("ফেলো".equals(t3) || "ফেল".equals(t3));
    }

    private static Action matchTwoWordCommand(String t1, String t2) {
        if ("নতুন".equals(t1) && "লাইন".equals(t2)) {
            return new Action(ActionType.NEW_LINE, "\n");
        }
        if ("new".equals(t1) && "line".equals(t2)) {
            return new Action(ActionType.NEW_LINE, "\n");
        }
        if ("মুছে".equals(t1) && ("ফেলো".equals(t2) || "ফেল".equals(t2))) {
            return new Action(ActionType.DELETE_LAST_WORD, "");
        }
        if ("সব".equals(t1) && ("মুছো".equals(t2) || "মুছ".equals(t2))) {
            return new Action(ActionType.CLEAR_ALL, "");
        }
        if ("clear".equals(t1) && "all".equals(t2)) {
            return new Action(ActionType.CLEAR_ALL, "");
        }
        if ("question".equals(t1) && "mark".equals(t2)) {
            return new Action(ActionType.COMMIT_PUNCTUATION, "?");
        }
        if ("exclamation".equals(t1) && "mark".equals(t2)) {
            return new Action(ActionType.COMMIT_PUNCTUATION, "!");
        }
        return null;
    }

    private static Action matchOneWordCommand(String t) {
        if (t.isEmpty()) {
            return null;
        }
        switch (t) {
            case "দাঁড়ি":
            case "দাড়ি":
            case "দাড়ি":
            case "দাঁড়ি":
                return new Action(ActionType.COMMIT_PUNCTUATION, "।");
            case "কমা":
            case "comma":
                return new Action(ActionType.COMMIT_PUNCTUATION, ",");
            case "প্রশ্নবোধক":
                return new Action(ActionType.COMMIT_PUNCTUATION, "?");
            case "আশ্চর্যবোধক":
                return new Action(ActionType.COMMIT_PUNCTUATION, "!");
            case "newline":
                return new Action(ActionType.NEW_LINE, "\n");
            case "স্পেস":
            case "space":
                return new Action(ActionType.SPACE, " ");
            default:
                return null;
        }
    }

    private static String normalizeToken(String token) {
        if (token == null) {
            return "";
        }
        return token.trim().toLowerCase(Locale.US);
    }

    private static boolean containsDigit(String s) {
        if (s == null) {
            return false;
        }
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if ((c >= '0' && c <= '9') || (c >= '\u09E6' && c <= '\u09EF')) {
                return true;
            }
        }
        return false;
    }
}
