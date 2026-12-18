package com.emon.keyboard;

/**
 * Rule-based Bengali Avro phonetic parser.
 * Converts Romanized Bengali input (e.g., "ami", "tumi", "bangla") into Unicode Bengali text
 * in real time.
 */
public final class AvroParser {

    private AvroParser() {
    }

    public static String parse(String input) {
        if (input == null || input.isEmpty()) {
            return "";
        }

        StringBuilder out = new StringBuilder(input.length() * 2);
        int len = input.length();
        int i = 0;

        // Tracks whether the previous emitted character is a consonant that can form a conjunct.
        boolean prevWasConsonant = false;
        // Tracks whether the previous token acted as an inherent vowel ('o') after a consonant.
        boolean prevWasInherentO = false;

        while (i < len) {
            char c = input.charAt(i);

            // 1. Digits -> Bengali numerals
            if (c >= '0' && c <= '9') {
                out.append((char) ('\u09E6' + (c - '0')));
                prevWasConsonant = false;
                prevWasInherentO = false;
                i++;
                continue;
            }

            // 2. Check multi-character and single-character vowel patterns first
            VowelMatch vowel = matchVowel(input, i, len);
            if (vowel != null) {
                if (vowel.isInherentO) {
                    if (prevWasConsonant) {
                        // 'o' after a consonant suppresses hasant and represents the inherent vowel.
                        prevWasConsonant = false;
                        prevWasInherentO = true;
                    } else {
                        out.append(vowel.independent);
                        prevWasConsonant = false;
                        prevWasInherentO = false;
                    }
                } else {
                    if (prevWasConsonant) {
                        out.append(vowel.kar);
                    } else {
                        out.append(vowel.independent);
                    }
                    prevWasConsonant = false;
                    prevWasInherentO = false;
                }
                i += vowel.consumed;
                continue;
            }

            // 3. Special Bengali modifier signs (anusvara, bisarga, chandrabindu)
            if (i + 1 < len && input.charAt(i) == 'n' && input.charAt(i + 1) == 'g') {
                out.append('\u0982'); // ং
                prevWasConsonant = false;
                prevWasInherentO = false;
                i += 2;
                continue;
            }
            if (c == '^') {
                out.append('\u0981'); // ঁ
                prevWasConsonant = false;
                prevWasInherentO = false;
                i++;
                continue;
            }
            if (c == ':') {
                out.append('\u0983'); // ঃ
                prevWasConsonant = false;
                prevWasInherentO = false;
                i++;
                continue;
            }
            if (i + 1 < len && input.charAt(i) == 't' && input.charAt(i + 1) == '`') {
                out.append('\u09CE'); // ৎ
                prevWasConsonant = false;
                prevWasInherentO = false;
                i += 2;
                continue;
            }

            // 4. Context-sensitive semi-vowels: 'y' (jophola after consonant) & 'w' (bophola)
            if (c == 'y') {
                if (prevWasConsonant) {
                    out.append('\u09CD').append('\u09AF'); // ্য
                    prevWasConsonant = true;
                } else {
                    out.append('\u09DF'); // য়
                    prevWasConsonant = true;
                }
                prevWasInherentO = false;
                i++;
                continue;
            }
            if (c == 'w') {
                if (prevWasConsonant) {
                    out.append('\u09CD').append('\u09AC'); // ্ব
                    prevWasConsonant = true;
                } else {
                    out.append("\u0993\u09DF"); // ওয়
                    prevWasConsonant = true;
                }
                prevWasInherentO = false;
                i++;
                continue;
            }

            // 5. Consonants (longest match first)
            ConsonantMatch consonant = matchConsonant(input, i, len);
            if (consonant != null) {
                if (prevWasConsonant) {
                    out.append('\u09CD'); // ্ hasant for conjuncts
                }
                out.append(consonant.bengali);
                prevWasConsonant = consonant.canFormConjunct;
                prevWasInherentO = false;
                i += consonant.consumed;
                continue;
            }

            // 6. Fallback: pass through unmapped characters (spaces, punctuation, etc.)
            if (c == '`') {
                // Explicit hasant/syllable breaker in Avro; don't emit literal backtick
                prevWasConsonant = false;
                prevWasInherentO = false;
                i++;
                continue;
            }
            out.append(c);
            prevWasConsonant = false;
            prevWasInherentO = false;
            i++;
        }

        return out.toString();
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
