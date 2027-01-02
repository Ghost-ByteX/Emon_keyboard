package com.emon.keyboard;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

import org.junit.Test;

public class AvroParserTest {

    @Test
    public void convertsAllExactVowelsAndCaseRules() {
        assertEquals("অ", AvroParser.parse("o"));
        assertEquals("আ", AvroParser.parse("a"));
        assertEquals("আ", AvroParser.parse("A"));
        assertEquals("ই", AvroParser.parse("i"));
        assertEquals("ঈ", AvroParser.parse("I"));
        assertEquals("উ", AvroParser.parse("u"));
        assertEquals("ঊ", AvroParser.parse("U"));
        assertEquals("ঋ", AvroParser.parse("rri"));
        assertEquals("ঋ", AvroParser.parse("Rri"));
        assertEquals("এ", AvroParser.parse("e"));
        assertEquals("এ", AvroParser.parse("E"));
        assertEquals("ঐ", AvroParser.parse("OI"));
        assertEquals("ওই", AvroParser.parse("Oi"));
        assertEquals("অঈ", AvroParser.parse("oI"));
        assertEquals("অই", AvroParser.parse("oi"));
        assertEquals("ও", AvroParser.parse("O"));
        assertEquals("ঔ", AvroParser.parse("OU"));

        assertEquals("ক", AvroParser.parse("ko"));
        assertEquals("কা", AvroParser.parse("ka"));
        assertEquals("কি", AvroParser.parse("ki"));
        assertEquals("কী", AvroParser.parse("kI"));
        assertEquals("কু", AvroParser.parse("ku"));
        assertEquals("কূ", AvroParser.parse("kU"));
        assertEquals("কৃ", AvroParser.parse("krri"));
        assertEquals("কে", AvroParser.parse("ke"));
        assertEquals("কৈ", AvroParser.parse("kOI"));
        assertEquals("কো", AvroParser.parse("kO"));
        assertEquals("কৌ", AvroParser.parse("kOU"));
    }

    @Test
    public void convertsAllExactConsonantsAndCaseInsensitivity() {
        assertEquals("ক", AvroParser.parse("k"));
        assertEquals("ক", AvroParser.parse("K"));
        assertEquals("খ", AvroParser.parse("kh"));
        assertEquals("খ", AvroParser.parse("Kh"));
        assertEquals("গ", AvroParser.parse("g"));
        assertEquals("ঘ", AvroParser.parse("gh"));
        assertEquals("ঙ", AvroParser.parse("Ng"));
        assertEquals("চ", AvroParser.parse("c"));
        assertEquals("ছ", AvroParser.parse("ch"));
        assertEquals("ছ", AvroParser.parse("Ch"));
        assertEquals("জ", AvroParser.parse("j"));
        assertEquals("ঝ", AvroParser.parse("jh"));
        assertEquals("ঞ", AvroParser.parse("NG"));
        assertEquals("ট", AvroParser.parse("T"));
        assertEquals("ঠ", AvroParser.parse("Th"));
        assertEquals("ড", AvroParser.parse("D"));
        assertEquals("ঢ", AvroParser.parse("Dh"));
        assertEquals("ণ", AvroParser.parse("N"));
        assertEquals("ত", AvroParser.parse("t"));
        assertEquals("থ", AvroParser.parse("th"));
        assertEquals("দ", AvroParser.parse("d"));
        assertEquals("ধ", AvroParser.parse("dh"));
        assertEquals("ন", AvroParser.parse("n"));
        assertEquals("প", AvroParser.parse("p"));
        assertEquals("ফ", AvroParser.parse("f"));
        assertEquals("ফ", AvroParser.parse("ph"));
        assertEquals("ফ", AvroParser.parse("PH"));
        assertEquals("ব", AvroParser.parse("b"));
        assertEquals("ভ", AvroParser.parse("v"));
        assertEquals("ভ", AvroParser.parse("bh"));
        assertEquals("ভ", AvroParser.parse("Bh"));
        assertEquals("ম", AvroParser.parse("m"));
        assertEquals("য", AvroParser.parse("z"));
        assertEquals("র", AvroParser.parse("r"));
        assertEquals("ল", AvroParser.parse("l"));
        assertEquals("শ", AvroParser.parse("S"));
        assertEquals("শ", AvroParser.parse("sh"));
        assertEquals("শ", AvroParser.parse("SH"));
        assertEquals("ষ", AvroParser.parse("Sh"));
        assertEquals("স", AvroParser.parse("s"));
        assertEquals("হ", AvroParser.parse("h"));
        assertEquals("\u09DC", AvroParser.parse("R")); // ড়
        assertEquals("\u09DD", AvroParser.parse("Rh")); // ঢ়
        assertEquals("\u09DF", AvroParser.parse("y")); // য়
        assertEquals("\u09DF", AvroParser.parse("Y")); // য়
        assertEquals("ৎ", AvroParser.parse("TH"));
        assertEquals("ং", AvroParser.parse("ng"));
        assertEquals("ঃ", AvroParser.parse("HH"));
        assertEquals("ঁ", AvroParser.parse("qq"));
        assertEquals("ঁ", AvroParser.parse("QQ"));
        assertEquals("ঁ", AvroParser.parse("cb"));
        assertEquals("ঁ", AvroParser.parse("CB"));
        assertEquals("্", AvroParser.parse("hs"));
        assertEquals("্", AvroParser.parse("HS"));
        assertEquals("্", AvroParser.parse(",,"));
    }

    @Test
    public void convertsAllExactConjunctsAndSpecials() {
        assertEquals("ক্ষ", AvroParser.parse("kkh"));
        assertEquals("ক্ষ", AvroParser.parse("KKH"));
        assertEquals("জ্ঞ", AvroParser.parse("gg"));
        assertEquals("জ্ঞ", AvroParser.parse("GG"));
        assertEquals("হ্ম", AvroParser.parse("hm"));
        assertEquals("ঞ্জ", AvroParser.parse("NGj"));
        assertEquals("ঞ্জ", AvroParser.parse("nj"));
        assertEquals("ঞ্ছ", AvroParser.parse("NGch"));
        assertEquals("ঞ্ছ", AvroParser.parse("nch"));
        assertEquals("ঞ্ঝ", AvroParser.parse("NGjh"));
        assertEquals("ঞ্ঝ", AvroParser.parse("njh"));
        assertEquals("ঙ্ক", AvroParser.parse("nk"));
        assertEquals("ঙ্গ", AvroParser.parse("Ngg"));
        assertEquals("ণ্ড", AvroParser.parse("ND"));
        assertEquals("ষ্ণ", AvroParser.parse("SHN"));
        assertEquals("ঞ্চ", AvroParser.parse("NGc"));
        assertEquals("ঞ্চ", AvroParser.parse("nc"));

        // Double consonant & phola/reph/explicit hasant
        assertEquals("ক্ক", AvroParser.parse("kk"));
        assertEquals("ত্ত", AvroParser.parse("tt"));
        assertEquals("প্র", AvroParser.parse("pro"));
        assertEquals("কর্ম", AvroParser.parse("kormo"));
        assertEquals("কর্ম", AvroParser.parse("korrmo"));
        assertEquals("\u09AC\u09CD\u09AF\u09DF", AvroParser.parse("byoy")); // ব্যয়
        assertEquals("ব্যস্ত", AvroParser.parse("byosto"));
        assertEquals("ম্", AvroParser.parse("mhs"));
        assertEquals("ক্", AvroParser.parse("k,,"));
        assertEquals("\u09A6\u09BE\u09DF\u09BF\u09A4\u09CD\u09AC", AvroParser.parse("dayitw")); // দায়িত্ব
    }

    @Test
    public void convertsRequestedTestWordsAccurately() {
        assertEquals("আমি", AvroParser.parse("ami"));
        assertEquals("আমি", AvroParser.parse("Ami"));
        assertEquals("বাংলা", AvroParser.parse("bangla"));
        assertEquals("বাংলা", AvroParser.parse("Bangla"));
        assertEquals("তুমি", AvroParser.parse("tumi"));
        assertEquals("টুমি", AvroParser.parse("Tumi"));
        assertEquals("কেমন", AvroParser.parse("kemon"));
        assertEquals("কেমন আছো", AvroParser.parse("kemon achO"));
        assertEquals("ঐ", AvroParser.parse("OI"));
        assertEquals("ওই", AvroParser.parse("Oi"));
        assertEquals("ঔ", AvroParser.parse("OU"));
        assertEquals("দুঃখ", AvroParser.parse("duHHkho"));
        assertEquals("চাঁদ", AvroParser.parse("caqqd"));
        assertEquals("চাঁদ", AvroParser.parse("cacbd"));
        assertEquals("বিজ্ঞান", AvroParser.parse("biggan"));
        assertEquals("ঠাণ্ডা", AvroParser.parse("ThaNDa"));
        assertEquals("ধন্যবাদ", AvroParser.parse("dhonyobad"));
        assertEquals("বন্ধু", AvroParser.parse("bondhu"));
        assertEquals("বাংলাদেশ", AvroParser.parse("bangladesh"));
        assertEquals("প্রথম", AvroParser.parse("prothom"));
        assertEquals("শান্ত", AvroParser.parse("shanto"));
        assertEquals("এমন", AvroParser.parse("emon"));
        assertEquals("১২৩", AvroParser.parse("123"));
        assertEquals("ক ", AvroParser.parse("k "));
        assertEquals("ক.", AvroParser.parse("k."));

        // Case sensitivity pairs
        assertFalse(AvroParser.parse("T").equals(AvroParser.parse("t")));
        assertFalse(AvroParser.parse("D").equals(AvroParser.parse("d")));
        assertFalse(AvroParser.parse("N").equals(AvroParser.parse("n")));
        assertFalse(AvroParser.parse("S").equals(AvroParser.parse("s")));
        assertFalse(AvroParser.parse("R").equals(AvroParser.parse("r")));
        assertFalse(AvroParser.parse("O").equals(AvroParser.parse("o")));
        assertFalse(AvroParser.parse("I").equals(AvroParser.parse("i")));
        assertFalse(AvroParser.parse("U").equals(AvroParser.parse("u")));
        assertFalse(AvroParser.parse("Ng").equals(AvroParser.parse("NG")));
        assertFalse(AvroParser.parse("Sh").equals(AvroParser.parse("sh")));
    }

    @Test
    public void convertsStandaloneWAndOLockingRulesAccurately() {
        // Standalone w = ও, w after consonant = ব-ফলা
        assertEquals("ও", AvroParser.parse("w"));
        assertEquals("ও", AvroParser.parse("W"));
        assertEquals("ওআ", AvroParser.parse("wa"));
        assertEquals("বিশ্ব", AvroParser.parse("biSwo"));
        assertEquals("স্বাগতম", AvroParser.parse("swagotom"));

        // o after consonant = inherent অ, locks syllable so next vowel is full letter
        assertEquals("ক", AvroParser.parse("ko"));
        assertEquals("কা", AvroParser.parse("ka"));
        assertEquals("কআ", AvroParser.parse("koa"));
        assertEquals("কই", AvroParser.parse("koi"));
        assertEquals("কএ", AvroParser.parse("koe"));
        assertEquals("কও", AvroParser.parse("kow"));
        assertEquals("কও", AvroParser.parse("koO"));
        assertEquals("কঈ", AvroParser.parse("koI"));
        assertEquals("কউ", AvroParser.parse("kou"));
        assertEquals("কঊ", AvroParser.parse("koU"));
        assertEquals("কঐ", AvroParser.parse("koOI"));
        assertEquals("কঔ", AvroParser.parse("koOU"));
        assertEquals("কঋ", AvroParser.parse("korri"));
        assertEquals("ভাল", AvroParser.parse("bhalo"));
        assertEquals("ভালো", AvroParser.parse("bhalO"));

        // Exact user check words
        assertEquals("আমি", AvroParser.parse("ami"));
        assertEquals("বাংলা", AvroParser.parse("bangla"));
        assertEquals("ঠাণ্ডা", AvroParser.parse("ThaNDa"));
        assertEquals("কর্ম", AvroParser.parse("kormo"));
        assertEquals("ব্যস্ত", AvroParser.parse("byosto"));
    }

    @Test
    public void neverLeavesImplicitTrailingHasant() {
        String[] inputs = {"k", "b", "m", "t", "k ", "k.", "k?", "k`", "bon", "bang", "emon", "am", "tum", "rr"};
        for (String in : inputs) {
            String out = AvroParser.parse(in);
            assertFalse("Unexpected trailing hasant for input: " + in + " -> " + out,
                    out.endsWith("\u09CD"));
        }
    }

    @Test
    public void convertsStrictOiAndOuCaseRulesWithLiveComposingAndBackspace() {
        // Capital OI only = ঐ/ৈ
        assertEquals("ঐ", AvroParser.parse("OI"));
        assertEquals("কৈ", AvroParser.parse("kOI"));
        assertEquals("বৈ", AvroParser.parse("bOI"));
        assertEquals("\u09A4\u09C8\u09DF\u09BE\u09B0\u09BF", AvroParser.parse("tOIyari")); // তৈরি/তৈয়ারি

        // Small oi NEVER forms ৈ-কার; o locks syllable, i = full ই
        assertEquals("কই", AvroParser.parse("koi"));
        assertEquals("বই", AvroParser.parse("boi"));
        assertEquals("হই", AvroParser.parse("hoi"));
        assertEquals("অই", AvroParser.parse("oi"));

        // Mixed Oi / oI convert letter by letter
        assertEquals("ওই", AvroParser.parse("Oi"));
        assertEquals("অঈ", AvroParser.parse("oI"));
        assertEquals("কোই", AvroParser.parse("kOi"));
        assertEquals("কঈ", AvroParser.parse("koI"));

        // Capital OU only = ঔ/ৌ; small/mixed convert letter by letter
        assertEquals("ঔ", AvroParser.parse("OU"));
        assertEquals("কৌ", AvroParser.parse("kOU"));
        assertEquals("কউ", AvroParser.parse("kou"));
        assertEquals("অউ", AvroParser.parse("ou"));
        assertEquals("ওউ", AvroParser.parse("Ou"));
        assertEquals("অঊ", AvroParser.parse("oU"));
        assertEquals("কোউ", AvroParser.parse("kOu"));
        assertEquals("কঊ", AvroParser.parse("koU"));

        // Live composing step-by-step: k, ko, koi -> ক, ক, কই (never কৈ flash)
        assertEquals("ক", AvroParser.parseForDisplay("k"));
        assertEquals("ক", AvroParser.parseForDisplay("ko"));
        assertEquals("কই", AvroParser.parseForDisplay("koi"));

        // Backspace reconversion
        assertEquals("কৈ", AvroParser.parseForDisplay("kOI"));
        assertEquals("কো", AvroParser.parseForDisplay("kO"));
        assertEquals("ক", AvroParser.parseForDisplay("k"));
        assertEquals("কই", AvroParser.parseForDisplay("koi"));
        assertEquals("ক", AvroParser.parseForDisplay("ko"));
    }
}
