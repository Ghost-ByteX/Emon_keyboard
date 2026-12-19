package com.emon.keyboard;

import com.emon.keyboard.KeyboardLayouts.Mode;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Fast, zero-allocation-friendly word suggestion and next-word prediction engine
 * for EN, বাংলা, and Avro modes.
 * Returns up to 3 suggestions arranged with the best match at the center slot (index 1).
 */
public final class SuggestionEngine {

    private static final String[] EN_WORDS = {
            // Top high-frequency & conversational words (ordered roughly by common priority)
            "hello", "help", "held", "here", "her", "hey", "he", "have", "has", "had", "how",
            "home", "hope", "happy", "hard", "hand", "heart", "head", "hear", "high", "history",
            "the", "that", "this", "there", "their", "they", "them", "then", "than", "thank", "thanks",
            "think", "thing", "things", "time", "today", "tomorrow", "tonight", "together", "true", "try",
            "you", "your", "yours", "yes", "year", "years", "yesterday", "young", "yet",
            "and", "are", "about", "after", "again", "all", "also", "always", "am", "amazing", "an", "any",
            "for", "from", "friend", "friends", "free", "feel", "fine", "first", "find", "food", "fun",
            "with", "what", "when", "where", "who", "why", "will", "would", "want", "work", "world", "word",
            "good", "great", "going", "go", "got", "get", "give", "girl", "guy", "game", "god",
            "love", "like", "life", "live", "look", "long", "little", "learn", "letter", "light", "line",
            "my", "me", "more", "make", "made", "many", "much", "morning", "money", "music", "mobile",
            "can", "come", "could", "call", "care", "check", "change", "city", "clean", "cool", "code",
            "not", "now", "new", "nice", "need", "never", "name", "next", "night", "nothing", "number",
            "please", "people", "person", "phone", "photo", "place", "plan", "play", "point", "post",
            "sorry", "some", "something", "sometimes", "soon", "start", "stay", "still", "stop", "study",
            "bangla", "bangladesh", "best", "better", "back", "beautiful", "because", "been", "before", "believe",
            "day", "days", "dear", "do", "does", "done", "doing", "down", "dream", "drink",
            "emon", "email", "english", "enjoy", "enough", "every", "everyone", "everything", "example",
            "family", "fast", "favorite", "feeling", "follow", "forget", "future",
            "keyboard", "keep", "kind", "know", "known",
            "message", "mind", "minute", "miss", "moment", "month", "most", "mother", "move",
            "okay", "ok", "one", "only", "open", "other", "our", "out", "over",
            "really", "ready", "read", "real", "remember", "reply", "right", "room", "run",
            "see", "send", "share", "she", "should", "show", "simple", "since", "sleep", "smile",
            "talk", "tell", "text", "typing", "type", "take", "tea", "team", "today", "trust",
            "understand", "update", "use", "useful", "user",
            "very", "video", "view", "visit", "voice",
            "wait", "wake", "walk", "watch", "water", "way", "we", "weather", "week", "welcome", "well",
            "what", "where", "which", "while", "who", "wish", "without", "wonderful", "write"
    };

    private static final class BnEntry {
        final String bn;
        final String romanKey;

        BnEntry(String bn, String romanKey) {
            this.bn = bn;
            this.romanKey = romanKey;
        }
    }

    private static final BnEntry[] BN_ENTRIES = {
            // Core pronouns & high-frequency words
            new BnEntry("আমি", "ami"),
            new BnEntry("আমার", "amar"),
            new BnEntry("আমাকে", "amake"),
            new BnEntry("আমাদের", "amader"),
            new BnEntry("আপনি", "apni"),
            new BnEntry("আপনার", "apnar"),
            new BnEntry("আপনাকে", "apnake"),
            new BnEntry("তুমি", "tumi"),
            new BnEntry("তোমার", "tomar"),
            new BnEntry("তোমাকে", "tomake"),
            new BnEntry("তোমাদের", "tomader"),
            new BnEntry("তুই", "tui"),
            new BnEntry("সে", "se"),
            new BnEntry("তার", "tar"),
            new BnEntry("তাকে", "take"),
            new BnEntry("তারা", "tara"),
            new BnEntry("আমরা", "amra"),
            new BnEntry("এটা", "eta"),
            new BnEntry("এটি", "eti"),
            new BnEntry("এই", "ei"),
            new BnEntry("ওই", "oi"),
            new BnEntry("কি", "ki"),
            new BnEntry("কী", "kii"),
            new BnEntry("কে", "ke"),
            new BnEntry("কেন", "keno"),
            new BnEntry("কেমন", "kemon"),
            new BnEntry("কোথায়", "kothay"),
            new BnEntry("কখন", "kokhon"),
            new BnEntry("কত", "koto"),

            // Requested & popular Bengali words
            new BnEntry("বাংলা", "bangla"),
            new BnEntry("বাংলাদেশ", "bangladesh"),
            new BnEntry("বাঙালি", "bangali"),
            new BnEntry("ভালো", "bhalo"),
            new BnEntry("ভালোবাসা", "bhalobasha"),
            new BnEntry("ভালোবাসি", "bhalobashi"),
            new BnEntry("ভাল", "valo"),
            new BnEntry("আছি", "achi"),
            new BnEntry("আছো", "acho"),
            new BnEntry("আছেন", "achen"),
            new BnEntry("আছে", "ache"),
            new BnEntry("হ্যাঁ", "ha"),
            new BnEntry("না", "na"),
            new BnEntry("নয়", "noy"),
            new BnEntry("হয়", "hoy"),
            new BnEntry("হবে", "hobe"),
            new BnEntry("হয়েছে", "hoyeche"),
            new BnEntry("করছি", "korchi"),
            new BnEntry("করো", "koro"),
            new BnEntry("করুন", "korun"),
            new BnEntry("করেছি", "korechi"),
            new BnEntry("কাজ", "kaj"),
            new BnEntry("কথা", "kotha"),
            new BnEntry("খবর", "khobor"),
            new BnEntry("খাবার", "khabar"),
            new BnEntry("খুব", "khub"),
            new BnEntry("ঘর", "ghor"),
            new BnEntry("ঘুম", "ghum"),
            new BnEntry("চলো", "cholo"),
            new BnEntry("চাই", "chai"),
            new BnEntry("ছবি", "chobi"),
            new BnEntry("জানি", "jani"),
            new BnEntry("জন্য", "jonno"),
            new BnEntry("জীবন", "jibon"),
            new BnEntry("ঠিক", "thik"),
            new BnEntry("ঠান্ডা", "thanda"),
            new BnEntry("ডাক", "dak"),
            new BnEntry("ঢাকা", "dhaka"),
            new BnEntry("ধন্যবাদ", "dhonnobad"),
            new BnEntry("নাম", "nam"),
            new BnEntry("নতুন", "notun"),
            new BnEntry("নদী", "nodi"),
            new BnEntry("পানি", "pani"),
            new BnEntry("পড়া", "pora"),
            new BnEntry("প্রথম", "prothom"),
            new BnEntry("প্রিয়", "priyo"),
            new BnEntry("ফুল", "phul"),
            new BnEntry("ফোন", "phone"),
            new BnEntry("বন্ধু", "bondhu"),
            new BnEntry("বাড়ি", "bari"),
            new BnEntry("বাবা", "baba"),
            new BnEntry("মা", "ma"),
            new BnEntry("ভাই", "bhai"),
            new BnEntry("বোন", "bon"),
            new BnEntry("মন", "mon"),
            new BnEntry("মানুষ", "manush"),
            new BnEntry("মনে", "mone"),
            new BnEntry("মাস", "mash"),
            new BnEntry("যাই", "jai"),
            new BnEntry("যাচ্ছি", "jacchi"),
            new BnEntry("রাত", "rat"),
            new BnEntry("রং", "rong"),
            new BnEntry("লেখা", "lekha"),
            new BnEntry("শান্ত", "shanto"),
            new BnEntry("শহর", "shohor"),
            new BnEntry("শুভ", "shubho"),
            new BnEntry("সকাল", "sokal"),
            new BnEntry("সন্ধ্যা", "sondhya"),
            new BnEntry("সময়", "somoy"),
            new BnEntry("সব", "sob"),
            new BnEntry("সবাই", "sobai"),
            new BnEntry("সুন্দর", "sundor"),
            new BnEntry("সালাম", "salam"),
            new BnEntry("স্বাগতম", "swagotom"),
            new BnEntry("হাত", "hat"),
            new BnEntry("হাসি", "hasi"),
            new BnEntry("ইমন", "emon"),
            new BnEntry("এমন", "emon"),
            new BnEntry("একটি", "ekti"),
            new BnEntry("এখন", "ekhon"),
            new BnEntry("এবং", "ebong"),
            new BnEntry("কিন্তু", "kintu"),
            new BnEntry("কারণ", "karon"),
            new BnEntry("আজ", "aj"),
            new BnEntry("আগামী", "agami"),
            new BnEntry("আশা", "asha"),
            new BnEntry("ইনশাআল্লাহ", "inshallah"),
            new BnEntry("আলহামদুলিল্লাহ", "alhamdulillah"),
            new BnEntry("মাশাআল্লাহ", "mashallah"),
            new BnEntry("কীবোর্ড", "keyboard"),
            new BnEntry("দেশ", "desh")
    };

    private static final Map<String, List<String>> EN_BIGRAMS = new HashMap<>();
    private static final Map<String, List<String>> BN_BIGRAMS = new HashMap<>();

    static {
        // English next-word predictions (middle element is best match when rendered)
        EN_BIGRAMS.put("i", Arrays.asList("love", "am", "have"));
        EN_BIGRAMS.put("hello", Arrays.asList("everyone", "there", "world"));
        EN_BIGRAMS.put("hi", Arrays.asList("friends", "there", "everyone"));
        EN_BIGRAMS.put("how", Arrays.asList("is", "are", "was"));
        EN_BIGRAMS.put("are", Arrays.asList("they", "you", "we"));
        EN_BIGRAMS.put("thank", Arrays.asList("god", "you", "everyone"));
        EN_BIGRAMS.put("good", Arrays.asList("night", "morning", "luck"));
        EN_BIGRAMS.put("see", Arrays.asList("soon", "you", "later"));
        EN_BIGRAMS.put("love", Arrays.asList("my", "you", "this"));
        EN_BIGRAMS.put("what", Arrays.asList("about", "is", "are"));
        EN_BIGRAMS.put("where", Arrays.asList("is", "are", "do"));
        EN_BIGRAMS.put("please", Arrays.asList("send", "help", "check"));
        EN_BIGRAMS.put("have", Arrays.asList("fun", "a", "you"));
        EN_BIGRAMS.put("my", Arrays.asList("friend", "name", "phone"));

        // Bengali next-word predictions (exact requested example: after "আমি " -> তোমাকে, ভালো, আছি)
        BN_BIGRAMS.put("আমি", Arrays.asList("তোমাকে", "ভালো", "আছি"));
        BN_BIGRAMS.put("তুমি", Arrays.asList("কোথায়", "কেমন", "কি"));
        BN_BIGRAMS.put("আপনি", Arrays.asList("কোথায়", "কেমন", "কি"));
        BN_BIGRAMS.put("আমার", Arrays.asList("দেশ", "নাম", "মন"));
        BN_BIGRAMS.put("তোমার", Arrays.asList("খবর", "নাম", "বাড়ি"));
        BN_BIGRAMS.put("বাংলাদেশ", Arrays.asList("সুন্দর", "আমার", "একটি"));
        BN_BIGRAMS.put("শুভ", Arrays.asList("রাত্রি", "সকাল", "সন্ধ্যা"));
        BN_BIGRAMS.put("কেমন", Arrays.asList("আছেন", "আছো", "লাগছে"));
        BN_BIGRAMS.put("ভালো", Arrays.asList("লাগছে", "আছি", "থাকো"));
        BN_BIGRAMS.put("অনেক", Arrays.asList("ভালো", "ধন্যবাদ", "সুন্দর"));
        BN_BIGRAMS.put("এখন", Arrays.asList("কোথায়", "কি", "বাড়ি"));
        BN_BIGRAMS.put("সবাই", Arrays.asList("ভালো", "কেমন", "আছে"));
    }

    private SuggestionEngine() {
    }

    /**
     * Returns exactly 3 suggestion strings (some may be empty if fewer than 3 matches exist),
     * ordered so that index 1 (center) is the primary/best suggestion.
     */
    public static String[] getSuggestions(Mode mode, String currentWord, String previousWordAfterSpace) {
        return getSuggestions(mode, currentWord, previousWordAfterSpace, Collections.emptyList());
    }

    public static String[] getSuggestions(Mode mode, String currentWord, String previousWordAfterSpace,
                                          List<KeyboardPrefs.LearnedWord> learnedWords) {
        List<KeyboardPrefs.LearnedWord> safeLearned =
                learnedWords != null ? learnedWords : Collections.emptyList();

        if (currentWord != null && !currentWord.isEmpty()) {
            if (mode == Mode.EN) {
                return arrangeThreeCenterBest(matchEnglish(currentWord, safeLearned));
            } else if (mode == Mode.BANGLA) {
                return arrangeThreeCenterBest(matchBanglaFixed(currentWord, safeLearned));
            } else {
                return getAvroSuggestions(currentWord, safeLearned);
            }
        }

        // No active word -> show next-word prediction if after a space (or default starters)
        if (previousWordAfterSpace != null && !previousWordAfterSpace.isEmpty()) {
            if (mode == Mode.EN) {
                List<String> next = EN_BIGRAMS.get(previousWordAfterSpace.toLowerCase(Locale.US));
                if (next != null) {
                    return toThreeArray(next);
                }
                return new String[]{"yes", "the", "and"};
            } else {
                List<String> next = BN_BIGRAMS.get(previousWordAfterSpace);
                if (next != null) {
                    return toThreeArray(next);
                }
                return new String[]{"তুমি", "আমি", "ভালো"};
            }
        }

        // Empty field starters
        if (mode == Mode.EN) {
            return new String[]{"Hello", "I", "Thanks"};
        } else {
            return new String[]{"তুমি", "আমি", "কেমন"};
        }
    }

    private static List<String> matchEnglish(String prefix, List<KeyboardPrefs.LearnedWord> learnedWords) {
        String lower = prefix.toLowerCase(Locale.US);
        boolean capitalize = Character.isUpperCase(prefix.charAt(0));
        Set<String> out = new LinkedHashSet<>(3);

        // Learned personal dictionary words always come first
        for (KeyboardPrefs.LearnedWord lw : learnedWords) {
            if (lw.word != null && isAsciiWord(lw.word) && lw.word.toLowerCase(Locale.US).startsWith(lower)) {
                out.add(capitalize ? capitalizeFirst(lw.word) : lw.word);
                if (out.size() >= 3) {
                    return new ArrayList<>(out);
                }
            }
        }

        for (String word : EN_WORDS) {
            if (word.startsWith(lower)) {
                out.add(capitalize ? capitalizeFirst(word) : word);
                if (out.size() >= 3) {
                    break;
                }
            }
        }
        return new ArrayList<>(out);
    }

    private static List<String> matchBanglaFixed(String prefix, List<KeyboardPrefs.LearnedWord> learnedWords) {
        Set<String> out = new LinkedHashSet<>(3);

        // Learned Bengali words always come first
        for (KeyboardPrefs.LearnedWord lw : learnedWords) {
            if (lw.word != null && lw.word.startsWith(prefix)) {
                out.add(lw.word);
                if (out.size() >= 3) {
                    return new ArrayList<>(out);
                }
            }
        }

        for (BnEntry entry : BN_ENTRIES) {
            if (entry.bn.startsWith(prefix)) {
                out.add(entry.bn);
                if (out.size() >= 3) {
                    break;
                }
            }
        }
        return new ArrayList<>(out);
    }

    /**
     * In Avro mode when typing Latin letters:
     * - Slot 0 (left): exact English text typed (never converted)
     * - Slot 1 (middle, bold, default): best Bengali conversion (learned words first)
     * - Slot 2 (right): secondary suggestion
     */
    private static String[] getAvroSuggestions(String input, List<KeyboardPrefs.LearnedWord> learnedWords) {
        boolean hasAsciiLetter = containsAsciiLetter(input);
        List<String> bnMatches = matchAvroBanglaCandidates(input, hasAsciiLetter ? 2 : 3, learnedWords);

        if (!hasAsciiLetter) {
            return arrangeThreeCenterBest(bnMatches);
        }

        String primaryBn = bnMatches.size() > 0 ? bnMatches.get(0) : "";
        String secondaryBn = bnMatches.size() > 1 ? bnMatches.get(1) : "";
        return new String[]{input, primaryBn, secondaryBn};
    }

    private static List<String> matchAvroBanglaCandidates(String latinPrefix, int limit,
                                                          List<KeyboardPrefs.LearnedWord> learnedWords) {
        String lowerLatin = latinPrefix.toLowerCase(Locale.US);
        String bnPrefix = AvroParser.stripTrailingHasant(AvroParser.parse(latinPrefix));
        Set<String> out = new LinkedHashSet<>(limit);

        // 0. Learned personal dictionary words matching Roman key, Bengali prefix, or English text come FIRST
        for (KeyboardPrefs.LearnedWord lw : learnedWords) {
            if (lw.word == null || lw.word.isEmpty()) {
                continue;
            }
            boolean romanMatch = !lw.romanKey.isEmpty() && lw.romanKey.startsWith(lowerLatin);
            boolean bnMatch = !bnPrefix.isEmpty() && lw.word.startsWith(bnPrefix);
            boolean directMatch = lw.word.toLowerCase(Locale.US).startsWith(lowerLatin);
            if (romanMatch || bnMatch || directMatch) {
                out.add(lw.word);
                if (out.size() >= limit) {
                    return new ArrayList<>(out);
                }
            }
        }

        // 1. Exact Roman phonetic match or exact Bengali conversion comes next
        for (BnEntry entry : BN_ENTRIES) {
            if (entry.romanKey.equals(lowerLatin) || (!bnPrefix.isEmpty() && entry.bn.equals(bnPrefix))) {
                out.add(entry.bn);
                if (out.size() >= limit) {
                    return new ArrayList<>(out);
                }
            }
        }

        // 2. Direct Bengali prefix match or Roman phonetic prefix match
        for (BnEntry entry : BN_ENTRIES) {
            if ((!bnPrefix.isEmpty() && entry.bn.startsWith(bnPrefix))
                    || entry.romanKey.startsWith(lowerLatin)
                    || matchesNormalizedRoman(entry.romanKey, lowerLatin)) {
                out.add(entry.bn);
                if (out.size() >= limit) {
                    return new ArrayList<>(out);
                }
            }
        }

        // 3. Always ensure the live phonetic conversion itself is available
        if (!bnPrefix.isEmpty() && !out.contains(bnPrefix) && out.size() < limit) {
            out.add(bnPrefix);
            if (out.size() >= limit) {
                return new ArrayList<>(out);
            }
        }

        // 4. Fill secondary slot with close sibling word (e.g., "ami" -> ["ami", "আমি", "আমার"])
        if (lowerLatin.length() >= 2 && out.size() < limit) {
            String shorter = lowerLatin.substring(0, lowerLatin.length() - 1);
            for (BnEntry entry : BN_ENTRIES) {
                if (entry.romanKey.startsWith(shorter) || matchesNormalizedRoman(entry.romanKey, shorter)) {
                    out.add(entry.bn);
                    if (out.size() >= limit) {
                        break;
                    }
                }
            }
        }

        return new ArrayList<>(out);
    }

    private static boolean containsAsciiLetter(String text) {
        if (text == null) {
            return false;
        }
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if ((c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z')) {
                return true;
            }
        }
        return false;
    }

    private static boolean isAsciiWord(String text) {
        if (text == null || text.isEmpty()) {
            return false;
        }
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c >= '\u0980' && c <= '\u09FF') {
                return false;
            }
        }
        return containsAsciiLetter(text);
    }

    private static boolean matchesNormalizedRoman(String romanKey, String input) {
        // Handle common phonetic spelling variations (v/bh, f/ph, o/u, w/o)
        String normKey = romanKey.replace("bh", "v").replace("ph", "f");
        String normInput = input.replace("bh", "v").replace("ph", "f");
        return normKey.startsWith(normInput);
    }

    /**
     * Arranges ranked matches [best, second, third] into [second, best, third]
     * so the best match sits prominently in the bolded middle slot.
     */
    private static String[] arrangeThreeCenterBest(List<String> ranked) {
        if (ranked == null || ranked.isEmpty()) {
            return new String[]{"", "", ""};
        }
        if (ranked.size() == 1) {
            return new String[]{"", ranked.get(0), ""};
        }
        if (ranked.size() == 2) {
            return new String[]{ranked.get(1), ranked.get(0), ""};
        }
        return new String[]{ranked.get(1), ranked.get(0), ranked.get(2)};
    }

    private static String[] toThreeArray(List<String> list) {
        return new String[]{
                list.size() > 0 ? list.get(0) : "",
                list.size() > 1 ? list.get(1) : "",
                list.size() > 2 ? list.get(2) : ""
        };
    }

    private static String capitalizeFirst(String word) {
        if (word.isEmpty()) {
            return word;
        }
        return Character.toUpperCase(word.charAt(0)) + word.substring(1);
    }
}
