package com.emon.keyboard;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class AvroParserTest {

    @Test
    public void convertsRequestedExamplesAccurately() {
        assertEquals("আমি", AvroParser.parse("ami"));
        assertEquals("তুমি", AvroParser.parse("tumi"));
        assertEquals("বাংলা", AvroParser.parse("bangla"));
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
    public void convertsCommonWordsAndConjuncts() {
        assertEquals("বাংলাদেশ", AvroParser.parse("bangladesh"));
        assertEquals("কথা", AvroParser.parse("kotha"));
        assertEquals("প্রথম", AvroParser.parse("prothom"));
        assertEquals("বন্ধু", AvroParser.parse("bondhu"));
        assertEquals("শান্ত", AvroParser.parse("shanto"));
        assertEquals("এমন", AvroParser.parse("emon"));
        assertEquals("১২৩", AvroParser.parse("123"));
    }
}
