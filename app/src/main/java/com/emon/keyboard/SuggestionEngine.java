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
            new BnEntry("ঠাণ্ডা", "thanda"),
            new BnEntry("ব্যস্ত", "byasto"),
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
        EN_BIGRAMS.put("you", Arrays.asList("know", "are", "can"));
        EN_BIGRAMS.put("we", Arrays.asList("can", "are", "will"));
        EN_BIGRAMS.put("they", Arrays.asList("have", "are", "will"));
        EN_BIGRAMS.put("he", Arrays.asList("was", "is", "has"));
        EN_BIGRAMS.put("she", Arrays.asList("was", "is", "has"));
        EN_BIGRAMS.put("it", Arrays.asList("was", "is", "will"));
        EN_BIGRAMS.put("this", Arrays.asList("was", "is", "morning"));
        EN_BIGRAMS.put("that", Arrays.asList("sounds", "is", "was"));
        EN_BIGRAMS.put("hello", Arrays.asList("everyone", "there", "world"));
        EN_BIGRAMS.put("hi", Arrays.asList("friends", "there", "everyone"));
        EN_BIGRAMS.put("hey", Arrays.asList("friend", "there", "how"));
        EN_BIGRAMS.put("how", Arrays.asList("is", "are", "was"));
        EN_BIGRAMS.put("are", Arrays.asList("they", "you", "we"));
        EN_BIGRAMS.put("is", Arrays.asList("good", "not", "the"));
        EN_BIGRAMS.put("was", Arrays.asList("very", "a", "great"));
        EN_BIGRAMS.put("thank", Arrays.asList("god", "you", "everyone"));
        EN_BIGRAMS.put("thanks", Arrays.asList("for", "a", "bro"));
        EN_BIGRAMS.put("good", Arrays.asList("night", "morning", "luck"));
        EN_BIGRAMS.put("happy", Arrays.asList("new", "birthday", "to"));
        EN_BIGRAMS.put("see", Arrays.asList("soon", "you", "later"));
        EN_BIGRAMS.put("love", Arrays.asList("my", "you", "this"));
        EN_BIGRAMS.put("like", Arrays.asList("this", "to", "it"));
        EN_BIGRAMS.put("want", Arrays.asList("some", "to", "you"));
        EN_BIGRAMS.put("need", Arrays.asList("your", "to", "help"));
        EN_BIGRAMS.put("what", Arrays.asList("about", "is", "are"));
        EN_BIGRAMS.put("where", Arrays.asList("is", "are", "do"));
        EN_BIGRAMS.put("when", Arrays.asList("do", "will", "are"));
        EN_BIGRAMS.put("who", Arrays.asList("are", "is", "will"));
        EN_BIGRAMS.put("why", Arrays.asList("not", "are", "is"));
        EN_BIGRAMS.put("can", Arrays.asList("we", "you", "i"));
        EN_BIGRAMS.put("could", Arrays.asList("we", "you", "i"));
        EN_BIGRAMS.put("will", Arrays.asList("be", "you", "do"));
        EN_BIGRAMS.put("would", Arrays.asList("be", "you", "like"));
        EN_BIGRAMS.put("please", Arrays.asList("send", "help", "check"));
        EN_BIGRAMS.put("sorry", Arrays.asList("about", "for", "i"));
        EN_BIGRAMS.put("have", Arrays.asList("fun", "a", "you"));
        EN_BIGRAMS.put("my", Arrays.asList("friend", "name", "phone"));
        EN_BIGRAMS.put("your", Arrays.asList("friend", "name", "day"));
        EN_BIGRAMS.put("our", Arrays.asList("home", "team", "work"));
        EN_BIGRAMS.put("very", Arrays.asList("nice", "good", "well"));
        EN_BIGRAMS.put("so", Arrays.asList("good", "much", "happy"));
        EN_BIGRAMS.put("take", Arrays.asList("it", "care", "a"));
        EN_BIGRAMS.put("let", Arrays.asList("us", "me", "it"));
        EN_BIGRAMS.put("welcome", Arrays.asList("back", "to", "home"));
        EN_BIGRAMS.put("best", Arrays.asList("of", "wishes", "friend"));
        EN_BIGRAMS.put("all", Arrays.asList("good", "the", "my"));
        EN_BIGRAMS.put("do", Arrays.asList("not", "you", "it"));
        EN_BIGRAMS.put("not", Arrays.asList("yet", "sure", "now"));
        EN_BIGRAMS.put("yes", Arrays.asList("sir", "please", "of"));
        EN_BIGRAMS.put("no", Arrays.asList("thanks", "problem", "worries"));
        EN_BIGRAMS.put("ok", Arrays.asList("thanks", "fine", "good"));
        EN_BIGRAMS.put("okay", Arrays.asList("thanks", "fine", "great"));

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
                return getEnglishSuggestions(currentWord, safeLearned);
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

    /**
     * EN mode prefix matching:
     * - Slot 0: exact typed word as-is
     * - Slots 1 & 2: personal dictionary matches first, then highest-frequency English dictionary matches
     *   following the typing capitalization style (hel -> hello, help; Hel -> Hello, Help; HEL -> HELLO, HELP).
     * - No match: show only the typed word.
     */
    private static String[] getEnglishSuggestions(String typed, List<KeyboardPrefs.LearnedWord> learnedWords) {
        String lower = typed.toLowerCase(Locale.US);
        Set<String> matches = new LinkedHashSet<>(2);

        // 1. Personal dictionary words appear BEFORE built-in dictionary words
        for (KeyboardPrefs.LearnedWord lw : learnedWords) {
            if (lw.word != null && isAsciiWord(lw.word)) {
                String lwLower = lw.word.toLowerCase(Locale.US);
                if (lwLower.startsWith(lower) && !lwLower.equals(lower)) {
                    matches.add(EnglishDictionary.applyCasePattern(lw.word, typed));
                    if (matches.size() >= 2) {
                        break;
                    }
                }
            }
        }

        // 2. Built-in 12,000+ frequency-ranked dictionary
        if (matches.size() < 2) {
            List<String> dictMatches = EnglishDictionary.getTopPrefixMatches(lower, 4, lower);
            for (String candidate : dictMatches) {
                String cased = EnglishDictionary.applyCasePattern(candidate, typed);
                if (!cased.equalsIgnoreCase(typed)) {
                    matches.add(cased);
                    if (matches.size() >= 2) {
                        break;
                    }
                }
            }
        }

        List<String> list = new ArrayList<>(matches);
        String second = list.size() > 0 ? list.get(0) : "";
        String third = list.size() > 1 ? list.get(1) : "";
        return new String[]{typed, second, third};
    }

    private static String matchSingleEnglishDictionaryWord(String typed, List<KeyboardPrefs.LearnedWord> learnedWords) {
        String lower = typed.toLowerCase(Locale.US);

        // Personal dictionary English words take priority
        for (KeyboardPrefs.LearnedWord lw : learnedWords) {
            if (lw.word != null && isAsciiWord(lw.word)) {
                String lwLower = lw.word.toLowerCase(Locale.US);
                if (lwLower.startsWith(lower) && !lwLower.equals(lower)) {
                    return EnglishDictionary.applyCasePattern(lw.word, typed);
                }
            }
        }

        // Exact-or-prefix match from the 12,000+ word dictionary (prefer completion when available)
        List<String> completions = EnglishDictionary.getTopPrefixMatches(lower, 1, lower);
        if (!completions.isEmpty()) {
            return EnglishDictionary.applyCasePattern(completions.get(0), typed);
        }
        List<String> exact = EnglishDictionary.getTopPrefixMatches(lower, 1, null);
        if (!exact.isEmpty()) {
            return EnglishDictionary.applyCasePattern(exact.get(0), typed);
        }
        return "";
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
     * - Slot 2 (right): English dictionary match (empty if no dictionary match)
     */
    private static String[] getAvroSuggestions(String input, List<KeyboardPrefs.LearnedWord> learnedWords) {
        boolean hasAsciiLetter = containsAsciiLetter(input);
        List<String> bnMatches = matchAvroBanglaCandidates(input, hasAsciiLetter ? 1 : 3, learnedWords);

        if (!hasAsciiLetter) {
            return arrangeThreeCenterBest(bnMatches);
        }

        String primaryBn = bnMatches.size() > 0 ? bnMatches.get(0) : "";
        String enDictMatch = matchSingleEnglishDictionaryWord(input, learnedWords);
        return new String[]{input, primaryBn, enDictMatch};
    }

    private static List<String> matchAvroBanglaCandidates(String latinPrefix, int limit,
                                                          List<KeyboardPrefs.LearnedWord> learnedWords) {
        String lowerLatin = latinPrefix.toLowerCase(Locale.US);
        String bnPrefix = AvroParser.parseForDisplay(latinPrefix);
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

        // 1. Exact case-sensitive Avro conversion takes priority when uppercase changes meaning
        //    (e.g., Tumi -> টুমি, Oi -> ঐ, OU -> ঔ, duHHkho -> দুঃখ), while Ami -> আমি and Bangla -> বাংলা still match.
        String bnLower = AvroParser.parseForDisplay(lowerLatin);
        boolean caseChangesMeaning = !bnPrefix.isEmpty() && !bnPrefix.equals(bnLower);
        if (caseChangesMeaning) {
            out.add(bnPrefix);
            if (out.size() >= limit) {
                return new ArrayList<>(out);
            }
        }

        // 2. Exact Roman phonetic match or exact Bengali conversion comes next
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
}
