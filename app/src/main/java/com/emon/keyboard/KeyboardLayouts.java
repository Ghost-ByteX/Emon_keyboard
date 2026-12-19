package com.emon.keyboard;

/**
 * Defines key rows for EN (QWERTY), বাংলা (Fixed Bengali), Avro (Phonetic),
 * Symbols, and Emoji panels.
 */
public final class KeyboardLayouts {

    public enum Mode {
        EN,
        BANGLA,
        AVRO
    }

    private KeyboardLayouts() {
    }

    public static final String[] NUMBERS_ROW = {
            "1", "2", "3", "4", "5", "6", "7", "8", "9", "0"
    };

    public static final String[] BN_DIGITS = {
            "১", "২", "৩", "৪", "৫", "৬", "৭", "৮", "৯", "০"
    };

    public static boolean usesBanglaDigits(Mode mode) {
        return mode == Mode.BANGLA || mode == Mode.AVRO;
    }

    public static String[] getDigitsRowForMode(Mode mode) {
        return usesBanglaDigits(mode) ? BN_DIGITS : NUMBERS_ROW;
    }

    public static String[] getOppositeDigitsRowForMode(Mode mode) {
        return usesBanglaDigits(mode) ? NUMBERS_ROW : BN_DIGITS;
    }

    public static String getDigitForMode(char enDigit, Mode mode) {
        if (enDigit < '0' || enDigit > '9') {
            return String.valueOf(enDigit);
        }
        if (usesBanglaDigits(mode)) {
            return String.valueOf((char) ('\u09E6' + (enDigit - '0')));
        }
        return String.valueOf(enDigit);
    }

    public static String getOppositeDigit(String digit) {
        if (digit == null || digit.length() != 1) {
            return null;
        }
        char c = digit.charAt(0);
        if (c >= '0' && c <= '9') {
            return String.valueOf((char) ('\u09E6' + (c - '0')));
        }
        if (c >= '\u09E6' && c <= '\u09EF') {
            return String.valueOf((char) ('0' + (c - '\u09E6')));
        }
        return null;
    }

    public static boolean isDigitKey(String label) {
        if (label == null || label.length() != 1) {
            return false;
        }
        char c = label.charAt(0);
        return (c >= '0' && c <= '9') || (c >= '\u09E6' && c <= '\u09EF');
    }

    public static final String[] EN_ROW_1_LOWER = {
            "q", "w", "e", "r", "t", "y", "u", "i", "o", "p"
    };
    public static final String[] EN_ROW_2_LOWER = {
            "a", "s", "d", "f", "g", "h", "j", "k", "l"
    };
    public static final String[] EN_ROW_3_LOWER = {
            "z", "x", "c", "v", "b", "n", "m"
    };

    public static final String[] EN_ROW_1_UPPER = {
            "Q", "W", "E", "R", "T", "Y", "U", "I", "O", "P"
    };
    public static final String[] EN_ROW_2_UPPER = {
            "A", "S", "D", "F", "G", "H", "J", "K", "L"
    };
    public static final String[] EN_ROW_3_UPPER = {
            "Z", "X", "C", "V", "B", "N", "M"
    };

    // বাংলা Fixed Layout - Top Kar (Vowel Sign) Row (always visible on Page 1)
    public static final String[] BN_KAR_ROW = {
            "া", "ি", "ী", "ু", "ূ", "ৃ", "ে", "ৈ", "ো", "ৌ", "্"
    };

    // বাংলা Fixed Layout - Page 1 (Primary Vowels + Consonants)
    public static final String[] BN_P1_ROW_1 = {
            "অ", "আ", "ই", "উ", "এ", "ক", "খ", "গ", "ঘ", "চ"
    };
    public static final String[] BN_P1_ROW_2 = {
            "জ", "ঝ", "ট", "ড", "ণ", "ত", "থ", "দ", "ধ", "ন"
    };
    public static final String[] BN_P1_ROW_3 = {
            "প", "ফ", "ব", "ভ", "ম", "য", "র", "ল"
    };

    // বাংলা Fixed Layout - Page 2 (Shifted: Bengali Digits + Remaining Vowels & Consonants)
    public static final String[] BN_DIGITS_ROW = {
            "১", "২", "৩", "৪", "৫", "৬", "৭", "৮", "৯", "০", "।"
    };
    public static final String[] BN_P2_ROW_1 = {
            "ঈ", "ঊ", "ঋ", "ঐ", "ও", "ঔ", "ঙ", "ছ", "ঞ", "ঠ"
    };
    public static final String[] BN_P2_ROW_2 = {
            "ঢ", "শ", "ষ", "স", "হ", "ড়", "ঢ়", "য়", "ৎ", "ং"
    };
    public static final String[] BN_P2_ROW_3 = {
            "ঃ", "ঁ", "(", ")", "-", "/", ":", ";"
    };

    // Symbols (?123) Page 1 layout
    public static final String[] SYM_ROW_0 = {
            "1", "2", "3", "4", "5", "6", "7", "8", "9", "0"
    };
    public static final String[] SYM_ROW_1 = {
            "@", "#", "৳", "%", "&", "-", "+", "(", ")", "/"
    };
    public static final String[] SYM_ROW_2 = {
            "*", "\"", "'", ":", ";", "!", "?", "_", "৷"
    };
    public static final String[] SYM_ROW_3 = {
            "ঃ", "ং", "ঁ", "ৎ", "ড়", "ঢ়", "য়"
    };

    // Symbols (=\<) Page 2 layout
    public static final String[] SYM2_ROW_0 = {
            "~", "`", "|", "•", "√", "π", "÷", "×", "¶", "Δ"
    };
    public static final String[] SYM2_ROW_1 = {
            "£", "€", "$", "¢", "^", "°", "=", "{", "}", "[", "]"
    };
    public static final String[] SYM2_ROW_2 = {
            "<", ">", "©", "®", "™", "✓", "✔", "✗", "★", "♥"
    };
    public static final String[] SYM2_ROW_3 = {
            "♠", "♣", "♦", "♪", "♫", "←", "→", "↑", "↓"
    };

    public static final String[] EMOJIS = {
            "😀", "😂", "🤣", "😊", "😍", "🥰", "😘", "😎",
            "🤔", "😭", "😢", "😡", "🙏", "👍", "👎", "👏",
            "❤️", "💔", "🔥", "✨", "🎉", "💯", "🌟", "✅",
            "🇧🇩", "🤝", "💪", "👌", "🙌", "🥳", "😴", "🤩"
    };
}
