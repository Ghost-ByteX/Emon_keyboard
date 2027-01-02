package com.emon.keyboard;

import java.util.Locale;

/**
 * Rule-based exact Bengali Avro phonetic parser.
 * Converts Romanized Bengali input into Unicode Bengali text in real time.
 *
 * Case-SENSITIVE tokens (capital/small changes meaning):
 *   I, U, OI, O, OU, Ng, NG, T, Th, D, Dh, N, S, Sh, R, Rh, TH, HH
 *
 * Case-INSENSITIVE tokens (capital/small produce the same output):
 *   o, a, i, u, rri, e, k, kh, g, gh, c, ch, j, jh, t, th, d, dh, n,
 *   p, f, ph, b, v, bh, m, z, r, l, sh, s, h, y, ng, qq, cb, hs, kkh, gg
 *
 * Also supports:
 * - Vowel at start or after vowel = full letter; vowel after consonant = kar sign.
 * - Longest match first (kh before k, ch before c, Th before T, sh/Sh before s,
 *   exact OI/OU before O, kkh before kk, Ng/NG before n, rri before rr before r).
 * - w = ব-ফলা after consonant, y/Z = য-ফলা after consonant, r = র-ফলা after consonant,
 *   rr before consonant = রেফ, ,, (double comma) and hs = explicit হসন্ত (্).
 * - Double/consecutive consonants join with ্ automatically (kk=ক্ক, tt=ত্ত).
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

        boolean pendingConsonant = false;
        boolean pendingHasant = false;
        boolean lastHasantExplicit = false;

        while (i < len) {
            char c = input.charAt(i);

            // 1. Explicit hasant: "hs" (case-insensitive) or ",," -> ্ (U+09CD)
            if (i + 1 < len) {
                String diRaw = input.substring(i, i + 2);
                String diLow = diRaw.toLowerCase(Locale.US);
                if (diLow.equals("hs") || diRaw.equals(",,")) {
                    if (!pendingHasant) {
                        out.append(HASANT);
                    }
                    pendingConsonant = false;
                    pendingHasant = true;
                    lastHasantExplicit = true;
                    i += 2;
                    continue;
                }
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

            // 4. Case-sensitive Visarga "HH" -> ঃ (U+0983) and Khanda Ta "TH" -> ৎ (U+09CE)
            if (i + 1 < len) {
                String diRaw = input.substring(i, i + 2);
                if (diRaw.equals("HH")) {
                    if (!lastHasantExplicit) {
                        stripTrailingHasants(out);
                    }
                    out.append('\u0983'); // ঃ
                    pendingConsonant = false;
                    pendingHasant = false;
                    lastHasantExplicit = false;
                    i += 2;
                    continue;
                }
                if (diRaw.equals("TH")) {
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
            }

            // 5. Fallback Khanda Ta t`` / t` and Chandrabindu qq/cb (case-insensitive) / ^ and :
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
            if (i + 1 < len && c == 't' && input.charAt(i + 1) == '`') {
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
            if (i + 1 < len) {
                String diLow = input.substring(i, i + 2).toLowerCase(Locale.US);
                if (diLow.equals("qq") || diLow.equals("cb")) {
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

            // 6. Explicit syllable breaker backtick clears pending consonant (no ্ emitted)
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

            // 7. Vowels (rri before rr, exact OI/OU before O/o)
            VowelMatch vowel = matchVowel(input, i, len);
            if (vowel != null) {
                if (!lastHasantExplicit) {
                    stripTrailingHasants(out);
                }
                if (vowel.isInherentO) {
                    if (!pendingConsonant) {
                        out.append(vowel.independent);
                    }
                } else {
                    out.append(pendingConsonant ? vowel.kar : vowel.independent);
                }
                pendingConsonant = false;
                pendingHasant = false;
                lastHasantExplicit = false;
                i += vowel.consumed;
                continue;
            }

            // 8. Special "rr" (case-insensitive) before consonant -> রেফ (র্)
            if (i + 1 < len && input.substring(i, i + 2).toLowerCase(Locale.US).equals("rr")) {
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

            // 9. Multi-character conjuncts (longest match first, case-sensitive before case-insensitive)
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

            // 10. Case-sensitive Ng (ঙ) and NG (ঞ) BEFORE case-insensitive ng (ং)
            if (i + 1 < len) {
                String diRaw = input.substring(i, i + 2);
                if (diRaw.equals("Ng") || diRaw.equals("NG")) {
                    String bn = diRaw.equals("Ng") ? "\u0999" : "\u099E";
                    if (pendingHasant) {
                        out.append(bn);
                    } else if (pendingConsonant && endsWithBaseConsonant(out)) {
                        out.append(HASANT).append(bn);
                    } else {
                        if (!lastHasantExplicit) {
                            stripTrailingHasants(out);
                        }
                        out.append(bn);
                    }
                    pendingConsonant = true;
                    pendingHasant = false;
                    lastHasantExplicit = false;
                    i += 2;
                    continue;
                }
            }

            // 11. Context-sensitive semi-vowels: w/W (ব-ফলা), y/Y (য-ফলা / য়), Z (য-ফলা / য)
            char low = Character.toLowerCase(c);
            if (low == 'w') {
                if (pendingHasant) {
                    out.append('\u09AC'); // ব
                    pendingConsonant = true;
                } else if (pendingConsonant && endsWithBaseConsonant(out)) {
                    out.append(HASANT).append('\u09AC'); // ্ব
                    pendingConsonant = true;
                } else {
                    if (!lastHasantExplicit) {
                        stripTrailingHasants(out);
                    }
                    out.append('\u0993'); // Standalone w = ও
                    pendingConsonant = false;
                }
                pendingHasant = false;
                lastHasantExplicit = false;
                i++;
                continue;
            }
            if (low == 'y') {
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

            // 12. Case-sensitive consonant digraphs (Th, Dh, Sh, Rh) MUST beat case-insensitive digraphs
            ConsonantMatch csDi = matchCaseSensitiveDigraph(input, i, len);
            if (csDi != null) {
                appendConsonant(out, csDi.bengali, pendingConsonant, pendingHasant, lastHasantExplicit);
                pendingConsonant = csDi.canFormConjunct;
                pendingHasant = false;
                lastHasantExplicit = false;
                i += csDi.consumed;
                continue;
            }

            // 13. Anusvara: "ng" (case-insensitive) -> ং (U+0982)
            // (Case-sensitive "Ng"=ঙ and "NG"=ঞ were already matched in step 10.)
            if (i + 1 < len && input.substring(i, i + 2).toLowerCase(Locale.US).equals("ng")) {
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

            // 14. Standard consonants (case-insensitive digraphs kh/gh/ch/jh/th/dh/ph/bh/sh,
            //     then case-sensitive singles T/D/N/S/R, then case-insensitive singles)
            ConsonantMatch consonant = matchConsonant(input, i, len);
            if (consonant != null) {
                appendConsonant(out, consonant.bengali, pendingConsonant, pendingHasant, lastHasantExplicit);
                pendingConsonant = consonant.canFormConjunct;
                pendingHasant = false;
                lastHasantExplicit = false;
                i += consonant.consumed;
                continue;
            }

            // 15. Fallback: pass through unmapped characters cleanly
            if (!lastHasantExplicit) {
                stripTrailingHasants(out);
            }
            out.append(c);
            pendingConsonant = false;
            pendingHasant = false;
            lastHasantExplicit = false;
            i++;
        }

        // Only strip accidental implicit trailing hasant (e.g., trailing "rr");
        // preserve explicit hasant when user typed "hs" or ",,".
        if (!lastHasantExplicit) {
            stripTrailingHasants(out);
        }
        return out.toString();
    }

    private static void appendConsonant(StringBuilder out, String bn,
                                        boolean pendingConsonant, boolean pendingHasant,
                                        boolean lastHasantExplicit) {
        if (pendingHasant) {
            out.append(bn);
        } else if (pendingConsonant && endsWithBaseConsonant(out)) {
            out.append(HASANT).append(bn);
        } else {
            if (!lastHasantExplicit) {
                stripTrailingHasants(out);
            }
            out.append(bn);
        }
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
        return rawInput.toLowerCase(Locale.US).endsWith("hs") || rawInput.endsWith(",,");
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

    private static boolean startsWithConsonant(String s, int i, int len) {
        if (i >= len) {
            return false;
        }
        char c = Character.toLowerCase(s.charAt(i));
        if (c == 'w' || c == 'y' || c == 'z') {
            return true;
        }
        if (i + 1 < len) {
            String diRaw = s.substring(i, i + 2);
            if (diRaw.equals("Ng") || diRaw.equals("NG")) {
                return true;
            }
            if (matchCaseSensitiveDigraph(s, i, len) != null) {
                return true;
            }
        }
        return matchConjunct(s, i, len) != null || matchConsonant(s, i, len) != null;
    }

    private static VowelMatch matchVowel(String s, int i, int len) {
        // Case-insensitive "rri" -> ঋ / ৃ
        if (i + 2 < len && s.substring(i, i + 3).toLowerCase(Locale.US).equals("rri")) {
            return new VowelMatch("\u098B", "\u09C3", 3, false);
        }

        // Longest vowel digraphs before single O/o (strictly uppercase OI and OU only)
        if (i + 1 < len) {
            String diRaw = s.substring(i, i + 2);
            if (diRaw.equals("OI")) {
                return new VowelMatch("\u0990", "\u09C8", 2, false); // ঐ / ৈ
            }
            if (diRaw.equals("OU")) {
                return new VowelMatch("\u0994", "\u09CC", 2, false); // ঔ / ৌ
            }
        }

        // Case-sensitive singles first (I, U, O)
        char c = s.charAt(i);
        switch (c) {
            case 'I':
                return new VowelMatch("\u0988", "\u09C0", 1, false); // ঈ / ী
            case 'U':
                return new VowelMatch("\u098A", "\u09C2", 1, false); // ঊ / ূ
            case 'O':
                return new VowelMatch("\u0993", "\u09CB", 1, false); // ও / ো
        }

        // Case-insensitive singles (o, a, i, u, e)
        switch (Character.toLowerCase(c)) {
            case 'o':
                return new VowelMatch("\u0985", "", 1, true); // অ / inherent
            case 'a':
                return new VowelMatch("\u0986", "\u09BE", 1, false); // আ / া
            case 'i':
                return new VowelMatch("\u0987", "\u09BF", 1, false); // ই / ি
            case 'u':
                return new VowelMatch("\u0989", "\u09C1", 1, false); // উ / ু
            case 'e':
                return new VowelMatch("\u098F", "\u09C7", 1, false); // এ / ে
            default:
                return null;
        }
    }

    private static ConjunctMatch matchConjunct(String s, int i, int len) {
        // Length 4 first (case-sensitive NG prefix, case-insensitive ch/jh)
        if (i + 3 < len) {
            String quad = s.substring(i, i + 4);
            if (quad.startsWith("NG")) {
                String tailLow = quad.substring(2).toLowerCase(Locale.US);
                if (tailLow.equals("ch")) {
                    return new ConjunctMatch("\u099E\u09CD\u099B", 4, true); // ঞ্ছ
                }
                if (tailLow.equals("jh")) {
                    return new ConjunctMatch("\u099E\u09CD\u099D", 4, true); // ঞ্ঝ
                }
            }
        }

        // Length 3
        if (i + 2 < len) {
            String triRaw = s.substring(i, i + 3);
            String triLow = triRaw.toLowerCase(Locale.US);

            // Case-sensitive length-3 conjuncts
            switch (triRaw) {
                case "NGj":
                case "NGJ":
                    return new ConjunctMatch("\u099E\u09CD\u099C", 3, true); // ঞ্জ
                case "NGc":
                case "NGC":
                    return new ConjunctMatch("\u099E\u09CD\u099A", 3, true); // ঞ্চ
                case "SHN":
                case "ShN":
                    return new ConjunctMatch("\u09B7\u09CD\u09A3", 3, true); // ষ্ণ
                case "kSh":
                    return new ConjunctMatch("\u0995\u09CD\u09B7", 3, true); // ক্ষ
                case "jNG":
                case "JNG":
                    return new ConjunctMatch("\u099C\u09CD\u099E", 3, true); // জ্ঞ
            }

            // Case-insensitive length-3 conjuncts
            switch (triLow) {
                case "kkh":
                    return new ConjunctMatch("\u0995\u09CD\u09B7", 3, true); // ক্ষ
                case "nch":
                    return new ConjunctMatch("\u099E\u09CD\u099B", 3, true); // ঞ্ছ
                case "njh":
                    return new ConjunctMatch("\u099E\u09CD\u099D", 3, true); // ঞ্ঝ
            }
        }

        // Length 2
        if (i + 1 < len) {
            String diRaw = s.substring(i, i + 2);
            String diLow = diRaw.toLowerCase(Locale.US);

            // Case-sensitive ND = ণ্ড
            if (diRaw.equals("ND")) {
                return new ConjunctMatch("\u09A3\u09CD\u09A1", 2, true); // ণ্ড
            }

            // Case-insensitive length-2 conjuncts (guard against case-sensitive Ng/NG/Th/Dh/Sh/Rh/ND)
            if (diRaw.equals("Ng") || diRaw.equals("NG")) {
                return null;
            }
            switch (diLow) {
                case "gg":
                    return new ConjunctMatch("\u099C\u09CD\u099E", 2, true); // জ্ঞ
                case "hm":
                    return new ConjunctMatch("\u09B9\u09CD\u09AE", 2, true); // হ্ম
                case "nj":
                    return new ConjunctMatch("\u099E\u09CD\u099C", 2, true); // ঞ্জ
                case "nk":
                    return new ConjunctMatch("\u0999\u09CD\u0995", 2, true); // ঙ্ক
                case "nc":
                    return new ConjunctMatch("\u099E\u09CD\u099A", 2, true); // ঞ্চ
            }
        }
        return null;
    }

    private static ConsonantMatch matchCaseSensitiveDigraph(String s, int i, int len) {
        if (i + 1 < len) {
            String diRaw = s.substring(i, i + 2);
            switch (diRaw) {
                case "Th":
                    return new ConsonantMatch("\u09A0", 2, true); // ঠ
                case "Dh":
                    return new ConsonantMatch("\u09A2", 2, true); // ঢ
                case "Sh":
                    return new ConsonantMatch("\u09B7", 2, true); // ষ
                case "Rh":
                    return new ConsonantMatch("\u09DD", 2, true); // ঢ়
            }
        }
        return null;
    }

    private static ConsonantMatch matchConsonant(String s, int i, int len) {
        // Case-insensitive consonant digraphs (after case-sensitive Th/Dh/Sh/Rh/TH/HH/Ng/NG)
        if (i + 1 < len) {
            String diLow = s.substring(i, i + 2).toLowerCase(Locale.US);
            switch (diLow) {
                case "kh":
                    return new ConsonantMatch("\u0996", 2, true); // খ
                case "gh":
                    return new ConsonantMatch("\u0998", 2, true); // ঘ
                case "ch":
                    return new ConsonantMatch("\u099B", 2, true); // ছ
                case "jh":
                    return new ConsonantMatch("\u099D", 2, true); // ঝ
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
            }
        }

        // Case-sensitive single consonants first (T, D, N, S, R)
        char c = s.charAt(i);
        switch (c) {
            case 'T':
                return new ConsonantMatch("\u099F", 1, true); // ট
            case 'D':
                return new ConsonantMatch("\u09A1", 1, true); // ড
            case 'N':
                return new ConsonantMatch("\u09A3", 1, true); // ণ
            case 'S':
                return new ConsonantMatch("\u09B6", 1, true); // শ
            case 'R':
                return new ConsonantMatch("\u09DC", 1, true); // ড়
        }

        // Case-insensitive single consonants
        switch (Character.toLowerCase(c)) {
            case 'k':
            case 'q':
                return new ConsonantMatch("\u0995", 1, true); // ক
            case 'g':
                return new ConsonantMatch("\u0997", 1, true); // গ
            case 'c':
                return new ConsonantMatch("\u099A", 1, true); // চ
            case 'j':
                return new ConsonantMatch("\u099C", 1, true); // জ
            case 't':
                return new ConsonantMatch("\u09A4", 1, true); // ত
            case 'd':
                return new ConsonantMatch("\u09A6", 1, true); // দ
            case 'n':
                return new ConsonantMatch("\u09A8", 1, true); // ন
            case 'p':
                return new ConsonantMatch("\u09AA", 1, true); // প
            case 'f':
                return new ConsonantMatch("\u09AB", 1, true); // ফ
            case 'b':
                return new ConsonantMatch("\u09AC", 1, true); // ব
            case 'v':
                return new ConsonantMatch("\u09AD", 1, true); // ভ
            case 'm':
                return new ConsonantMatch("\u09AE", 1, true); // ম
            case 'z':
                return new ConsonantMatch("\u09AF", 1, true); // য
            case 'r':
                return new ConsonantMatch("\u09B0", 1, true); // র
            case 'l':
                return new ConsonantMatch("\u09B2", 1, true); // ল
            case 's':
                return new ConsonantMatch("\u09B8", 1, true); // স
            case 'h':
                return new ConsonantMatch("\u09B9", 1, true); // হ
            case 'x':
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
