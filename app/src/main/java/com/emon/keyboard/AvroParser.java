package com.emon.keyboard;

/**
 * Rule-based Bengali Avro phonetic parser.
 * Converts Romanized Bengali input into Unicode Bengali text in real time.
 *
 * Hasant (্, U+09CD) safety guarantees:
 * - Never emits ্ immediately after a consonant.
 * - Only emits ্ between two consonants forming a conjunct (e.g., bondhu = বন্ধু, kkh = ক্ষ).
 * - Never leaves a trailing ্, duplicate ্্, or ্ before whitespace/vowels/punctuation.
 */
public final class AvroParser {

    public static final char HASANT = '\u09CD';

    private AvroParser() {
    }

    public static String parse(String input) {
        if (input == null || input.isEmpty()) {
            return "";
        }

        StringBuilder out = new StringBuilder(input.length() * 2);
        int len = input.length();
        int i = 0;

        // Pending consonant flag: only becomes true when a consonant is emitted;
        // ্ is ONLY inserted when the NEXT token is also a consonant forming a conjunct.
        boolean pendingConsonant = false;

        while (i < len) {
            char c = input.charAt(i);

            // 1. Whitespace or punctuation clears pending consonant & never gets a preceding ্
            if (Character.isWhitespace(c) || isPunctuation(c)) {
                stripTrailingHasants(out);
                out.append(c);
                pendingConsonant = false;
                i++;
                continue;
            }

            // 2. Digits -> Bengali numerals
            if (c >= '0' && c <= '9') {
                stripTrailingHasants(out);
                out.append((char) ('\u09E6' + (c - '0')));
                pendingConsonant = false;
                i++;
                continue;
            }

            // 3. Multi-character and single-character vowel patterns
            VowelMatch vowel = matchVowel(input, i, len);
            if (vowel != null) {
                stripTrailingHasants(out);
                if (vowel.isInherentO) {
                    if (pendingConsonant) {
                        // 'o' after a consonant represents the inherent vowel (no kar, no hasant)
                        pendingConsonant = false;
                    } else {
                        out.append(vowel.independent);
                        pendingConsonant = false;
                    }
                } else {
                    if (pendingConsonant) {
                        out.append(vowel.kar);
                    } else {
                        out.append(vowel.independent);
                    }
                    pendingConsonant = false;
                }
                i += vowel.consumed;
                continue;
            }

            // 4. Special Bengali modifier signs (anusvara, bisarga, chandrabindu, khanda ta)
            if (i + 1 < len && (c == 'n' || c == 'N') && input.charAt(i + 1) == 'g') {
                stripTrailingHasants(out);
                out.append('\u0982'); // ং
                pendingConsonant = false;
                i += 2;
                continue;
            }
            if (c == '^') {
                stripTrailingHasants(out);
                out.append('\u0981'); // ঁ
                pendingConsonant = false;
                i++;
                continue;
            }
            if (c == ':') {
                stripTrailingHasants(out);
                out.append('\u0983'); // ঃ
                pendingConsonant = false;
                i++;
                continue;
            }
            if (i + 1 < len && c == 't' && input.charAt(i + 1) == '`') {
                stripTrailingHasants(out);
                out.append('\u09CE'); // ৎ
                pendingConsonant = false;
                i += 2;
                continue;
            }

            // 5. Explicit syllable breaker backtick clears pending consonant (no ্ emitted)
            if (c == '`') {
                stripTrailingHasants(out);
                pendingConsonant = false;
                i++;
                continue;
            }

            // 6. Context-sensitive semi-vowels: 'y' (jophola after consonant) & 'w' (bophola)
            if (c == 'y') {
                if (pendingConsonant && endsWithBaseConsonant(out)) {
                    out.append(HASANT).append('\u09AF'); // ্য
                } else {
                    stripTrailingHasants(out);
                    out.append('\u09DF'); // য়
                }
                pendingConsonant = true;
                i++;
                continue;
            }
            if (c == 'w') {
                if (pendingConsonant && endsWithBaseConsonant(out)) {
                    out.append(HASANT).append('\u09AC'); // ্ব
                } else {
                    stripTrailingHasants(out);
                    out.append("\u0993\u09DF"); // ওয়
                }
                pendingConsonant = true;
                i++;
                continue;
            }

            // 7. Consonants (longest match first; includes kkh = ক্ষ and kSh = ক্ষ)
            ConsonantMatch consonant = matchConsonant(input, i, len);
            if (consonant != null) {
                if (pendingConsonant && endsWithBaseConsonant(out)) {
                    out.append(HASANT);
                } else {
                    stripTrailingHasants(out);
                }
                out.append(consonant.bengali);
                pendingConsonant = consonant.canFormConjunct;
                i += consonant.consumed;
                continue;
            }

            // 8. Fallback: pass through unmapped characters without pending ্
            stripTrailingHasants(out);
            out.append(c);
            pendingConsonant = false;
            i++;
        }

        // Strict final safety invariant: NEVER return a trailing hasant
        stripTrailingHasants(out);
        return out.toString();
    }

    /**
     * Strips any trailing hasant (্) from a string.
     */
    public static String stripTrailingHasant(String text) {
        if (text == null || text.isEmpty()) {
            return "";
        }
        int end = text.length();
        while (end > 0 && text.charAt(end - 1) == HASANT) {
            end--;
        }
        return end == text.length() ? text : text.substring(0, end);
    }

    private static void stripTrailingHasants(StringBuilder sb) {
        while (sb.length() > 0 && sb.charAt(sb.length() - 1) == HASANT) {
            sb.deleteCharAt(sb.length() - 1);
        }
    }

    private static boolean endsWithBaseConsonant(StringBuilder sb) {
        if (sb.length() == 0) {
            return false;
        }
        char last = sb.charAt(sb.length() - 1);
        if (last == HASANT) {
            return false;
        }
        // Bengali consonant range U+0995..U+09B9 and nukta-formed U+09DC..U+09DF
        return (last >= '\u0995' && last <= '\u09B9')
                || (last >= '\u09DC' && last <= '\u09DF');
    }

    private static boolean isPunctuation(char c) {
        return c == '.' || c == ',' || c == '?' || c == '!' || c == '।'
                || c == ';' || c == '"' || c == '\'' || c == '(' || c == ')'
                || c == '-' || c == '/' || c == '\\';
    }

    private static VowelMatch matchVowel(String s, int i, int len) {
        if (i + 2 < len) {
            String tri = s.substring(i, i + 3);
            if (tri.equals("rri")) {
                return new VowelMatch("\u098B", "\u09C3", 3, false); // ঋ / ৃ
            }
        }
        if (i + 1 < len) {
            String di = s.substring(i, i + 2);
            switch (di) {
                case "oi":
                case "OI":
                    return new VowelMatch("\u0990", "\u09C8", 2, false); // ঐ / ৈ
                case "ou":
                case "OU":
                    return new VowelMatch("\u0994", "\u09CC", 2, false); // ঔ / ৌ
                case "ee":
                    return new VowelMatch("\u0988", "\u09C0", 2, false); // ঈ / ী
                case "oo":
                    return new VowelMatch("\u098A", "\u09C2", 2, false); // ঊ / ূ
            }
        }

        char c = s.charAt(i);
        switch (c) {
            case 'o':
                return new VowelMatch("\u0985", "", 1, true); // অ / inherent
            case 'O':
                return new VowelMatch("\u0993", "\u09CB", 1, false); // ও / ো
            case 'a':
            case 'A':
                return new VowelMatch("\u0986", "\u09BE", 1, false); // আ / া
            case 'i':
                return new VowelMatch("\u0987", "\u09BF", 1, false); // ই / ি
            case 'I':
                return new VowelMatch("\u0988", "\u09C0", 1, false); // ঈ / ী
            case 'u':
                return new VowelMatch("\u0989", "\u09C1", 1, false); // উ / ু
            case 'U':
                return new VowelMatch("\u098A", "\u09C2", 1, false); // ঊ / ূ
            case 'e':
            case 'E':
                return new VowelMatch("\u098F", "\u09C7", 1, false); // এ / ে
            default:
                return null;
        }
    }

    private static ConsonantMatch matchConsonant(String s, int i, int len) {
        if (i + 2 < len) {
            String tri = s.substring(i, i + 3);
            switch (tri) {
                case "chh":
                    return new ConsonantMatch("\u099B", 3, true); // ছ
                case "kkh":
                case "kSh":
                    return new ConsonantMatch("\u0995\u09CD\u09B7", 3, true); // ক্ষ
            }
        }
        if (i + 1 < len) {
            String di = s.substring(i, i + 2);
            switch (di) {
                case "kh":
                    return new ConsonantMatch("\u0996", 2, true); // খ
                case "gh":
                    return new ConsonantMatch("\u0998", 2, true); // ঘ
                case "Ng":
                    return new ConsonantMatch("\u0999", 2, true); // ঙ
                case "ch":
                    return new ConsonantMatch("\u099A", 2, true); // চ
                case "jh":
                    return new ConsonantMatch("\u099D", 2, true); // ঝ
                case "NG":
                    return new ConsonantMatch("\u099E", 2, true); // ঞ
                case "Th":
                    return new ConsonantMatch("\u09A0", 2, true); // ঠ
                case "Dh":
                    return new ConsonantMatch("\u09A2", 2, true); // ঢ
                case "th":
                    return new ConsonantMatch("\u09A5", 2, true); // থ
                case "dh":
                    return new ConsonantMatch("\u09A7", 2, true); // ধ
                case "ph":
                    return new ConsonantMatch("\u09AB", 2, true); // ফ
                case "bh":
                    return new ConsonantMatch("\u09AD", 2, true); // ভ
                case "sh":
                    return new ConsonantMatch("\u09B6", 2, true); // শ
                case "Sh":
                    return new ConsonantMatch("\u09B7", 2, true); // ষ
                case "Rh":
                    return new ConsonantMatch("\u09DD", 2, true); // ঢ়
            }
        }

        char c = s.charAt(i);
        switch (c) {
            case 'k':
            case 'K':
            case 'q':
            case 'Q':
                return new ConsonantMatch("\u0995", 1, true); // ক
            case 'g':
            case 'G':
                return new ConsonantMatch("\u0997", 1, true); // গ
            case 'c':
            case 'C':
                return new ConsonantMatch("\u099A", 1, true); // চ
            case 'j':
            case 'J':
                return new ConsonantMatch("\u099C", 1, true); // জ
            case 'T':
                return new ConsonantMatch("\u099F", 1, true); // ট
            case 'D':
                return new ConsonantMatch("\u09A1", 1, true); // ড
            case 'N':
                return new ConsonantMatch("\u09A3", 1, true); // ণ
            case 't':
                return new ConsonantMatch("\u09A4", 1, true); // ত
            case 'd':
                return new ConsonantMatch("\u09A6", 1, true); // দ
            case 'n':
                return new ConsonantMatch("\u09A8", 1, true); // ন
            case 'p':
            case 'P':
                return new ConsonantMatch("\u09AA", 1, true); // প
            case 'f':
            case 'F':
                return new ConsonantMatch("\u09AB", 1, true); // ফ
            case 'b':
            case 'B':
                return new ConsonantMatch("\u09AC", 1, true); // ব
            case 'v':
            case 'V':
                return new ConsonantMatch("\u09AD", 1, true); // ভ
            case 'm':
            case 'M':
                return new ConsonantMatch("\u09AE", 1, true); // ম
            case 'z':
            case 'Z':
                return new ConsonantMatch("\u09AF", 1, true); // য
            case 'Y':
                return new ConsonantMatch("\u09DF", 1, true); // য়
            case 'r':
                return new ConsonantMatch("\u09B0", 1, true); // র
            case 'l':
            case 'L':
                return new ConsonantMatch("\u09B2", 1, true); // ল
            case 's':
                return new ConsonantMatch("\u09B8", 1, true); // স
            case 'S':
                return new ConsonantMatch("\u09B6", 1, true); // শ
            case 'h':
            case 'H':
                return new ConsonantMatch("\u09B9", 1, true); // হ
            case 'R':
                return new ConsonantMatch("\u09DC", 1, true); // ড়
            case 'x':
            case 'X':
                return new ConsonantMatch("\u0995\u09CD\u09B8", 1, true); // ক্স
            default:
                return null;
        }
    }

    private static final class VowelMatch {
        final String independent;
        final String kar;
        final int consumed;
        final boolean isInherentO;

        VowelMatch(String independent, String kar, int consumed, boolean isInherentO) {
            this.independent = independent;
            this.kar = kar;
            this.consumed = consumed;
            this.isInherentO = isInherentO;
        }
    }

    private static final class ConsonantMatch {
        final String bengali;
        final int consumed;
        final boolean canFormConjunct;

        ConsonantMatch(String bengali, int consumed, boolean canFormConjunct) {
            this.bengali = bengali;
            this.consumed = consumed;
            this.canFormConjunct = canFormConjunct;
        }
    }
}
