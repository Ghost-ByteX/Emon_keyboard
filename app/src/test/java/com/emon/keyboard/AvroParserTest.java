package com.emon.keyboard;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

import org.junit.Test;

public class AvroParserTest {

    @Test
    public void convertsRequestedExamplesAccurately() {
        assertEquals("আমি", AvroParser.parse("ami"));
        assertEquals("তুমি", AvroParser.parse("tumi"));
        assertEquals("বাংলা", AvroParser.parse("bangla"));
        assertEquals("কেমন", AvroParser.parse("kemon"));
        assertEquals("বন্ধু", AvroParser.parse("bondhu"));
        assertEquals("ক্ষ", AvroParser.parse("kkh"));
        assertEquals("ক্ষ", AvroParser.parse("kSh"));
        assertEquals("খ", AvroParser.parse("kh"));
        assertEquals("ঘ", AvroParser.parse("gh"));
        assertEquals("চ", AvroParser.parse("ch"));
        assertEquals("ঝ", AvroParser.parse("jh"));
        assertEquals("থ", AvroParser.parse("th"));
        assertEquals("ধ", AvroParser.parse("dh"));
        assertEquals("ফ", AvroParser.parse("ph"));
        assertEquals("ফ", AvroParser.parse("f"));
        assertEquals("ভ", AvroParser.parse("bh"));
        assertEquals("ভ", AvroParser.parse("v"));
        assertEquals("শ", AvroParser.parse("sh"));
        assertEquals("ং", AvroParser.parse("ng"));
    }

    @Test
    public void neverLeavesTrailingHasant() {
        String[] inputs = {"k", "b", "m", "t", "k ", "k.", "k?", "k`", "bon", "bang", "emon", "am", "tum"};
        for (String in : inputs) {
            String out = AvroParser.parse(in);
            assertFalse("Unexpected trailing hasant for input: " + in + " -> " + out,
                    out.endsWith("\u09CD"));
        }
    }

    @Test
    public void convertsCommonWordsAndConjuncts() {
        assertEquals("বাংলাদেশ", AvroParser.parse("bangladesh"));
        assertEquals("কথা", AvroParser.parse("kotha"));
        assertEquals("প্রথম", AvroParser.parse("prothom"));
        assertEquals("শান্ত", AvroParser.parse("shanto"));
        assertEquals("এমন", AvroParser.parse("emon"));
        assertEquals("১২৩", AvroParser.parse("123"));
        assertEquals("ক ", AvroParser.parse("k "));
        assertEquals("ক.", AvroParser.parse("k."));
    }
}
