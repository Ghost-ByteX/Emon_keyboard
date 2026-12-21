package com.emon.keyboard;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

import org.junit.Test;

public class AvroParserTest {

    @Test
    public void convertsAllExactConsonants() {
        assertEquals("ক", AvroParser.parse("k"));
        assertEquals("খ", AvroParser.parse("kh"));
        assertEquals("গ", AvroParser.parse("g"));
        assertEquals("ঘ", AvroParser.parse("gh"));
        assertEquals("ঙ", AvroParser.parse("Ng"));
        assertEquals("চ", AvroParser.parse("c"));
        assertEquals("ছ", AvroParser.parse("ch"));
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
        assertEquals("ব", AvroParser.parse("b"));
        assertEquals("ভ", AvroParser.parse("v"));
        assertEquals("ভ", AvroParser.parse("bh"));
        assertEquals("ম", AvroParser.parse("m"));
        assertEquals("য", AvroParser.parse("z"));
        assertEquals("র", AvroParser.parse("r"));
        assertEquals("ল", AvroParser.parse("l"));
        assertEquals("শ", AvroParser.parse("sh"));
        assertEquals("শ", AvroParser.parse("S"));
        assertEquals("ষ", AvroParser.parse("Sh"));
        assertEquals("স", AvroParser.parse("s"));
        assertEquals("হ", AvroParser.parse("h"));
        assertEquals("\u09DC", AvroParser.parse("R")); // ড়
        assertEquals("\u09DD", AvroParser.parse("Rh")); // ঢ়
        assertEquals("\u09DF", AvroParser.parse("y")); // য়
        assertEquals("\u09DF", AvroParser.parse("Y")); // য়
        assertEquals("ৎ", AvroParser.parse("TH"));
        assertEquals("ৎ", AvroParser.parse("t``"));
        assertEquals("ং", AvroParser.parse("ng"));
        assertEquals("ঃ", AvroParser.parse(":"));
        assertEquals("ঁ", AvroParser.parse("qq"));
        assertEquals("ঁ", AvroParser.parse("^"));
    }

    @Test
    public void convertsVowelsStandaloneAndKar() {
        assertEquals("অ", AvroParser.parse("o"));
        assertEquals("আ", AvroParser.parse("a"));
        assertEquals("ই", AvroParser.parse("i"));
        assertEquals("ঈ", AvroParser.parse("I"));
        assertEquals("উ", AvroParser.parse("u"));
        assertEquals("ঊ", AvroParser.parse("U"));
        assertEquals("ঋ", AvroParser.parse("rri"));
        assertEquals("এ", AvroParser.parse("e"));
        assertEquals("ঐ", AvroParser.parse("oi"));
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
        assertEquals("কৈ", AvroParser.parse("koi"));
        assertEquals("কো", AvroParser.parse("kO"));
        assertEquals("কৌ", AvroParser.parse("kOU"));
    }

    @Test
    public void convertsSpecialsAndConjunctsAccurately() {
        assertEquals("ক্ষ", AvroParser.parse("kSh"));
        assertEquals("ক্ষ", AvroParser.parse("kkh"));
        assertEquals("হ্ম", AvroParser.parse("hm"));
        assertEquals("ঞ্জ", AvroParser.parse("NGj"));
        assertEquals("ঞ্জ", AvroParser.parse("nj"));
        assertEquals("ঞ্ছ", AvroParser.parse("NGch"));
        assertEquals("ঞ্ছ", AvroParser.parse("nch"));
        assertEquals("ঞ্ঝ", AvroParser.parse("NGjh"));
        assertEquals("ঞ্ঝ", AvroParser.parse("njh"));
        assertEquals("ঙ্ক", AvroParser.parse("nk"));
        assertEquals("ঙ্গ", AvroParser.parse("ngo"));
        assertEquals("ঙ্গ", AvroParser.parse("Ngg"));
        assertEquals("বাংলা", AvroParser.parse("bangla"));
        assertEquals("ণ্ড", AvroParser.parse("ND"));
        assertEquals("ষ্ণ", AvroParser.parse("SHN"));
        assertEquals("ঞ্চ", AvroParser.parse("NGc"));
        assertEquals("ঞ্চ", AvroParser.parse("nc"));
        assertEquals("জ্ঞ", AvroParser.parse("jNG"));
        assertEquals("জ্ঞ", AvroParser.parse("gg"));

        // Double consonant & phola/reph/explicit hasant
        assertEquals("ক্ক", AvroParser.parse("kk"));
        assertEquals("ত্ত", AvroParser.parse("tt"));
        assertEquals("প্র", AvroParser.parse("pro"));
        assertEquals("কর্ম", AvroParser.parse("kormo"));
        assertEquals("কর্মকার", AvroParser.parse("kormokar"));
        assertEquals("কর্মকার", AvroParser.parse("korrmokar"));
        assertEquals("\u09AC\u09CD\u09AF\u09DF", AvroParser.parse("byoy")); // ব্যয়
        assertEquals("ব্যস্ত", AvroParser.parse("byosto"));
        assertEquals("খ্স", AvroParser.parse("khs"));
        assertEquals("ম্", AvroParser.parse("mhs"));
        assertEquals("ক্", AvroParser.parse("k,,"));
        assertEquals("\u09A6\u09BE\u09DF\u09BF\u09A4\u09CD\u09AC", AvroParser.parse("dayitw")); // দায়িত্ব
    }

    @Test
    public void convertsWordsAndRespectsCaseSensitivity() {
        assertEquals("আমি", AvroParser.parse("ami"));
        assertEquals("তুমি", AvroParser.parse("tumi"));
        assertEquals("বাংলা", AvroParser.parse("bangla"));
        assertEquals("কেমন", AvroParser.parse("kemon"));
        assertEquals("কেমন আছো", AvroParser.parse("kemon achO"));
        assertEquals("ধন্যবাদ", AvroParser.parse("dhonyobad"));
        assertEquals("ঠাণ্ডা", AvroParser.parse("ThaNDa"));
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
}
