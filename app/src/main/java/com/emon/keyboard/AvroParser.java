package com.emon.keyboard;

/**
 * Rule-based exact Bengali Avro phonetic parser.
 * Converts Romanized Bengali input into Unicode Bengali text in real time.
 *
 * Strictly enforces:
 * - Longest match first (e.g., kSh/kkh before kh before k, ch before c, NGch/nch before NGc/nc,
 *   rri before rr before r, OU/oi before O/o, sh/Sh before s).
 * - Case sensitivity (T=ট t=ত, D=ড d=দ, N=ণ n=ন, S=শ s=স, Sh=ষ, R=ড় r=র, Ng=ঙ NG=ঞ,
 *   O=ও o=অ, I=ঈ i=ই, U=ঊ u=উ, Z=্য/য z=য, Y=য় y=্য/য়).
 * - Vowel at start or after vowel = full letter; vowel after consonant = kar sign.
 * - Special modifiers: w (ব-ফলা), y/Z (য-ফলা after consonant), r (র-ফলা after consonant),
 *   rr (রেফ before consonant), hs or ,, (explicit হসন্ত ্), TH or t`` (ৎ), ng (ং or ঙ্গ before vowel),
 *   : (ঃ), qq or ^ (ঁ).
 * - Automatic conjunct (যুক্তবর্ণ) joining for consecutive/doubled consonants (kk=ক্ক, tt=ত্ত).
 * - Never leaves an accidental implicit trailing hasant.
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

        // pendingConsonant = true when the previous token was a consonant (so another consonant
        // joins with ্, or a vowel attaches as a kar sign).
        // pendingHasant = true when an explicit hasant (hs / ,,) or রেফ (র্) was just emitted,
        // so the next consonant attaches directly without emitting a duplicate ্.
        boolean pendingConsonant = false;
        boolean pendingHasant = false;
        boolean lastHasantExplicit = false;

        while (i < len) {
            char c = input.charAt(i);

            // 1. Explicit hasant: "hs" or ",," -> ্ (U+09CD)
            if (i + 1 < len && ((c == 'h' && input.charAt(i + 1) == 's')
                    || (c == ',' && input.charAt(i + 1) == ','))) {
                if (!pendingHasant) {
                    out.append(HASANT);
                }
                pendingConsonant = false;
                pendingHasant = true;
                lastHasantExplicit = true;
                i += 2;
                continue;
            }

            // 2. Whitespace or punctuation clears pending state (never leaves implicit trailing ্)
            if (Character.isWhitespace(c) || isPunctuation(c)) {
                if (!lastHasantExplicit) {
                    stripTrailingHasants(out);
                }
                out.append(c);
                pendingConsonant = false;
                pendingHasant = false;
                lastHasantExplicit = false;
                i++;
                continue;
            }

            // 3. Digits -> Bengali numerals
            if (c >= '0' && c <= '9') {
                if (!lastHasantExplicit) {
                    stripTrailingHasants(out);
                }
                out.append((char) ('\u09E6' + (c - '0')));
                pendingConsonant = false;
                pendingHasant = false;
                lastHasantExplicit = false;
                i++;
                continue;
            }

            // 4. Khanda Ta: t``` (3 backticks/2 backticks) or TH -> ৎ (U+09CE)
            if (i + 2 < len && c == 't' && input.charAt(i + 1) == '`' && input.charAt(i + 2) == '`') {
                if (!lastHasantExplicit) {
                    stripTrailingHasants(out);
                }
                out.append('\u09CE'); // ৎ
                pendingConsonant = false;
                pendingHasant = false;
                lastHasantExplicit = false;
                i += 3;
                continue;
            }
            if (i + 1 < len && ((c == 'T' && input.charAt(i + 1) == 'H')
                    || (c == 't' && input.charAt(i + 1) == '`'))) {
                if (!lastHasantExplicit) {
                    stripTrailingHasants(out);
                }
                out.append('\u09CE'); // ৎ
                pendingConsonant = false;
                pendingHasant = false;
                lastHasantExplicit = false;
                i += 2;
                continue;
            }

            // 5. Explicit syllable breaker backtick clears pending consonant (no ্ emitted)
            if (c == '`') {
                if (!lastHasantExplicit) {
                    stripTrailingHasants(out);
                }
                pendingConsonant = false;
                pendingHasant = false;
                lastHasantExplicit = false;
                i++;
                continue;
            }

            // 6. Chandrabindu (qq or ^ -> ঁ) and Bisarga (: -> ঃ)
            if (i + 1 < len && c == 'q' && input.charAt(i + 1) == 'q') {
                if (!lastHasantExplicit) {
                    stripTrailingHasants(out);
                }
                out.append('\u0981'); // ঁ
                pendingConsonant = false;
                pendingHasant = false;
                lastHasantExplicit = false;
                i += 2;
                continue;
            }
            if (c == '^') {
                if (!lastHasantExplicit) {
                    stripTrailingHasants(out);
                }
                out.append('\u0981'); // ঁ
                pendingConsonant = false;
                pendingHasant = false;
                lastHasantExplicit = false;
                i++;
                continue;
            }
            if (c == ':') {
                if (!lastHasantExplicit) {
                    stripTrailingHasants(out);
                }
                out.append('\u0983'); // ঃ
                pendingConsonant = false;
                pendingHasant = false;
                lastHasantExplicit = false;
                i++;
                continue;
            }

            // 7. Vowels (rri before rr, OU/oi before O/o)
            VowelMatch vowel = matchVowel(input, i, len);
            if (vowel != null) {
                if (!lastHasantExplicit) {
                    stripTrailingHasants(out);
                }
                if (vowel.isInherentO) {
                    if (pendingConsonant) {
                        // Inherent 'o' after consonant -> no kar, no hasant
                    } else if (pendingHasant) {
                        // Explicit hasant followed by 'o' -> leave as independent অ
                        out.append(vowel.independent);
                    } else {
                        out.append(vowel.independent);
                    }
                } else {
                    if (pendingConsonant) {
                        out.append(vowel.kar);
                    } else {
                        out.append(vowel.independent);
                    }
                }
                pendingConsonant = false;
                pendingHasant = false;
                lastHasantExplicit = false;
                i += vowel.consumed;
                continue;
            }

            // 8. Special "rr" before consonant -> রেফ (র্)
            if (i + 1 < len && c == 'r' && input.charAt(i + 1) == 'r') {
                if (i + 2 < len && startsWithConsonant(input, i + 2, len)) {
                    if (!lastHasantExplicit) {
                        stripTrailingHasants(out);
                    }
                    out.append('\u09B0').append(HASANT); // র্
                    pendingConsonant = false;
                    pendingHasant = true;
                    lastHasantExplicit = false;
                    i += 2;
                    continue;
                }
            }

            // 9. Multi-character conjuncts (longest match first)
            ConjunctMatch conjunct = matchConjunct(input, i, len);
            if (conjunct != null) {
                if (pendingHasant) {
                    out.append(conjunct.bengali);
                } else if (pendingConsonant && endsWithBaseConsonant(out)) {
                    out.append(HASANT).append(conjunct.bengali);
                } else {
                    if (!lastHasantExplicit) {
                        stripTrailingHasants(out);
                    }
                    out.append(conjunct.bengali);
                }
                pendingConsonant = conjunct.canFormConjunct;
                pendingHasant = false;
                lastHasantExplicit = false;
                i += conjunct.consumed;
                continue;
            }

            // 10. Context-sensitive semi-vowels: w (ব-ফলা), y (য-ফলা / য়), Z (য-ফলা / য)
            if (c == 'w') {
                if (pendingHasant) {
                    out.append('\u09AC'); // ব
                } else if (pendingConsonant && endsWithBaseConsonant(out)) {
                    out.append(HASANT).append('\u09AC'); // ্ব
                } else {
                    if (!lastHasantExplicit) {
                        stripTrailingHasants(out);
                    }
                    out.append("\u0993\u09DF"); // ওয়
                }
                pendingConsonant = true;
                pendingHasant = false;
                lastHasantExplicit = false;
                i++;
                continue;
            }
            if (c == 'y') {
                if (pendingHasant) {
                    out.append('\u09AF'); // য
                } else if (pendingConsonant && endsWithBaseConsonant(out)) {
                    out.append(HASANT).append('\u09AF'); // ্য (য-ফলা)
                } else {
                    if (!lastHasantExplicit) {
                        stripTrailingHasants(out);
                    }
                    out.append('\u09DF'); // য়
                }
                pendingConsonant = true;
                pendingHasant = false;
                lastHasantExplicit = false;
                i++;
                continue;
            }
            if (c == 'Z') {
                if (pendingHasant) {
                    out.append('\u09AF'); // য
                } else if (pendingConsonant && endsWithBaseConsonant(out)) {
                    out.append(HASANT).append('\u09AF'); // ্য (য-ফলা)
                } else {
                    if (!lastHasantExplicit) {
                        stripTrailingHasants(out);
                    }
                    out.append('\u09AF'); // য
                }
                pendingConsonant = true;
                pendingHasant = false;
                lastHasantExplicit = false;
                i++;
                continue;
            }

            // 11. Anusvara: "ng" when NOT followed by a vowel -> ং (U+0982)
            // (When followed by a vowel, matchConjunct above already matched "ng" -> ঙ্গ!)
            if (i + 1 < len && c == 'n' && input.charAt(i + 1) == 'g') {
                if (!lastHasantExplicit) {
                    stripTrailingHasants(out);
                }
                out.append('\u0982'); // ং
                pendingConsonant = false;
                pendingHasant = false;
                lastHasantExplicit = false;
                i += 2;
                continue;
            }

            // 12. Standard consonants (longest match first, case sensitive;
            //     double/consecutive consonants join with ্ automatically, and r after consonant = র-ফলা)
            ConsonantMatch consonant = matchConsonant(input, i, len);
            if (consonant != null) {
                if (pendingHasant) {
                    out.append(consonant.bengali);
                } else if (pendingConsonant && endsWithBaseConsonant(out)) {
                    out.append(HASANT).append(consonant.bengali);
                } else {
                    if (!lastHasantExplicit) {
                        stripTrailingHasants(out);
                    }
                    out.append(consonant.bengali);
                }
                pendingConsonant = consonant.canFormConjunct;
                pendingHasant = false;
                lastHasantExplicit = false;
                i += consonant.consumed;
                continue;
            }

            // 13. Fallback: pass through unmapped characters cleanly
            if (!lastHasantExplicit) {
                stripTrailingHasants(out);
            }
            out.append(c);
            pendingConsonant = false;
            pendingHasant = false;
            lastHasantExplicit = false;
            i++;
        }

        // Only strip an accidental implicit trailing hasant (e.g., trailing "rr");
        // preserve explicit hasant when user typed "hs" or ",,".
        if (!lastHasantExplicit) {
            stripTrailingHasants(out);
        }
        return out.toString();
    }

    /**
     * Parses input and guarantees no trailing hasant unless the raw input explicitly ends with "hs" or ",,".
     */
    public static String parseForDisplay(String rawInput) {
        if (rawInput == null || rawInput.isEmpty()) {
            return "";
        }
        String parsed = parse(rawInput);
        if (endsWithExplicitHasant(rawInput)) {
            return parsed;
        }
        return stripTrailingHasant(parsed);
    }

    public static boolean endsWithExplicitHasant(String rawInput) {
        if (rawInput == null || rawInput.length() < 2) {
            return false;
        }
        return rawInput.endsWith("hs") || rawInput.endsWith(",,");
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
        return (last >= '\u0995' && last <= '\u09B9')
                || (last >= '\u09DC' && last <= '\u09DF');
    }

    private static boolean isPunctuation(char c) {
        return c == '.' || c == ',' || c == '?' || c == '!' || c == '।'
                || c == ';' || c == '"' || c == '\'' || c == '(' || c == ')'
                || c == '-' || c == '/' || c == '\\';
    }

    private static boolean isVowelAt(String s, int i, int len) {
        return i < len && matchVowel(s, i, len) != null;
    }

    private static boolean startsWithConsonant(String s, int i, int len) {
        if (i >= len) {
            return false;
        }
        char c = s.charAt(i);
        if (c == 'w' || c == 'y' || c == 'Z') {
            return true;
        }
        return matchConjunct(s, i, len) != null || matchConsonant(s, i, len) != null;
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
                case "OU":
                case "ou":
                    return new VowelMatch("\u0994", "\u09CC", 2, false); // ঔ / ৌ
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

    private static ConjunctMatch matchConjunct(String s, int i, int len) {
        // Length 4 first
        if (i + 3 < len) {
            String quad = s.substring(i, i + 4);
            switch (quad) {
                case "NGch":
                    return new ConjunctMatch("\u099E\u09CD\u099B", 4, true); // ঞ্ছ
                case "NGjh":
                    return new ConjunctMatch("\u099E\u09CD\u099D", 4, true); // ঞ্ঝ
            }
        }

        // Length 3
        if (i + 2 < len) {
            String tri = s.substring(i, i + 3);
            switch (tri) {
                case "kSh":
                case "kkh":
                    return new ConjunctMatch("\u0995\u09CD\u09B7", 3, true); // ক্ষ
                case "nch":
                    return new ConjunctMatch("\u099E\u09CD\u099B", 3, true); // ঞ্ছ
                case "njh":
                    return new ConjunctMatch("\u099E\u09CD\u099D", 3, true); // ঞ্ঝ
                case "NGj":
                    return new ConjunctMatch("\u099E\u09CD\u099C", 3, true); // ঞ্জ
                case "NGc":
                    return new ConjunctMatch("\u099E\u09CD\u099A", 3, true); // ঞ্চ
                case "Ngg":
                    return new ConjunctMatch("\u0999\u09CD\u0997", 3, true); // ঙ্গ
                case "SHN":
                case "ShN":
                    return new ConjunctMatch("\u09B7\u09CD\u09A3", 3, true); // ষ্ণ
                case "jNG":
                    return new ConjunctMatch("\u099C\u09CD\u099E", 3, true); // জ্ঞ
            }
        }

        // Length 2
        if (i + 1 < len) {
            String di = s.substring(i, i + 2);
            switch (di) {
                case "hm":
                    return new ConjunctMatch("\u09B9\u09CD\u09AE", 2, true); // হ্ম
                case "nj":
                    return new ConjunctMatch("\u099E\u09CD\u099C", 2, true); // ঞ্জ
                case "nk":
                    return new ConjunctMatch("\u0999\u09CD\u0995", 2, true); // ঙ্ক
                case "ng":
                    // "ng" followed by a vowel produces ঙ্গ; otherwise falls through to ং
                    if (isVowelAt(s, i + 2, len)) {
                        return new ConjunctMatch("\u0999\u09CD\u0997", 2, true); // ঙ্গ
                    }
                    return null;
                case "ND":
                    return new ConjunctMatch("\u09A3\u09CD\u09A1", 2, true); // ণ্ড
                case "nc":
                    return new ConjunctMatch("\u099E\u09CD\u099A", 2, true); // ঞ্চ
                case "gg":
                    return new ConjunctMatch("\u099C\u09CD\u099E", 2, true); // জ্ঞ
            }
        }
        return null;
    }

    private static ConsonantMatch matchConsonant(String s, int i, int len) {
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
                    return new ConsonantMatch("\u099B", 2, true); // ছ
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

    private static final class ConjunctMatch {
        final String bengali;
        final int consumed;
        final boolean canFormConjunct;

        ConjunctMatch(String bengali, int consumed, boolean canFormConjunct) {
            this.bengali = bengali;
            this.consumed = consumed;
            this.canFormConjunct = canFormConjunct;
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
