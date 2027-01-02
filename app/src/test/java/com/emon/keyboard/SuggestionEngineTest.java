package com.emon.keyboard;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.emon.keyboard.KeyboardLayouts.Mode;

import org.junit.BeforeClass;
import org.junit.Test;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class SuggestionEngineTest {

    @BeforeClass
    public static void loadBundledEnglishDictionary() throws Exception {
        File candidate1 = new File("src/main/assets/en_words.txt");
        File candidate2 = new File("app/src/main/assets/en_words.txt");
        File dictFile = candidate1.exists() ? candidate1 : candidate2;
        assertTrue("en_words.txt asset file must exist", dictFile.exists());
        try (InputStream is = new FileInputStream(dictFile)) {
            EnglishDictionary.loadFromStream(is);
        }
    }

    @Test
    public void dictionaryContainsOverTenThousandWords() {
        assertTrue("Expected >= 10,000 English words, got " + EnglishDictionary.size(),
                EnglishDictionary.size() >= 10000);
    }

    @Test
    public void englishPrefixMatchesMostCommonFirstWithTypedWordFirst() {
        String[] hel = SuggestionEngine.getSuggestions(Mode.EN, "hel", "");
        assertEquals("hel", hel[0]);
        assertEquals("hello", hel[1]);
        assertEquals("help", hel[2]);

        List<String> helTop3 = EnglishDictionary.getTopPrefixMatches("hel", 3, null);
        assertEquals(Arrays.asList("hello", "help", "held"), helTop3);

        String[] tha = SuggestionEngine.getSuggestions(Mode.EN, "tha", "");
        assertEquals("tha", tha[0]);
        assertEquals("thank", tha[1]);
        assertEquals("that", tha[2]);

        List<String> thaTop3 = EnglishDictionary.getTopPrefixMatches("tha", 3, null);
        assertEquals(Arrays.asList("thank", "that", "thanks"), thaTop3);

        String[] goo = SuggestionEngine.getSuggestions(Mode.EN, "goo", "");
        assertEquals("goo", goo[0]);
        assertEquals("good", goo[1]);
        assertEquals("google", goo[2]);

        List<String> gooTop3 = EnglishDictionary.getTopPrefixMatches("goo", 3, null);
        assertEquals(Arrays.asList("good", "google", "goodbye"), gooTop3);
    }

    @Test
    public void englishCapitalizationFollowsTyping() {
        String[] title = SuggestionEngine.getSuggestions(Mode.EN, "Hel", "");
        assertEquals("Hel", title[0]);
        assertEquals("Hello", title[1]);
        assertEquals("Help", title[2]);

        String[] caps = SuggestionEngine.getSuggestions(Mode.EN, "HEL", "");
        assertEquals("HEL", caps[0]);
        assertEquals("HELLO", caps[1]);
        assertEquals("HELP", caps[2]);
    }

    @Test
    public void englishPersonalDictionaryWordsAppearFirstAndNoMatchShowsOnlyTyped() {
        List<KeyboardPrefs.LearnedWord> learned = Collections.singletonList(
                new KeyboardPrefs.LearnedWord("hellcat", "", 5, System.currentTimeMillis())
        );
        String[] hel = SuggestionEngine.getSuggestions(Mode.EN, "hel", "", learned);
        assertEquals("hel", hel[0]);
        assertEquals("hellcat", hel[1]);
        assertEquals("hello", hel[2]);

        String[] noMatch = SuggestionEngine.getSuggestions(Mode.EN, "xyzqw", "");
        assertEquals("xyzqw", noMatch[0]);
        assertEquals("", noMatch[1]);
        assertEquals("", noMatch[2]);
    }

    @Test
    public void banglaFixedPrefixMatchesExpectedWords() {
        List<String> results = Arrays.asList(SuggestionEngine.getSuggestions(Mode.BANGLA, "আম", ""));
        assertTrue(results.contains("আমি"));
        assertTrue(results.contains("আমার"));
        assertTrue(results.contains("আমাকে"));
        assertEquals("আমি", results.get(1));
    }

    @Test
    public void avroShowsTypedEnglishThenBengaliThenEnglishDictMatch() {
        String[] amiResults = SuggestionEngine.getSuggestions(Mode.AVRO, "ami", "");
        assertEquals("ami", amiResults[0]);
        assertEquals("আমি", amiResults[1]);
        assertEquals("amino", amiResults[2]);

        String[] bangResults = SuggestionEngine.getSuggestions(Mode.AVRO, "bang", "");
        assertEquals("bang", bangResults[0]);
        assertEquals("বাংলা", bangResults[1]);
        assertEquals("bangladesh", bangResults[2]);

        String[] helResults = SuggestionEngine.getSuggestions(Mode.AVRO, "hel", "");
        assertEquals("hel", helResults[0]);
        assertEquals("হেল", helResults[1]);
        assertEquals("hello", helResults[2]);

        String[] capsResults = SuggestionEngine.getSuggestions(Mode.AVRO, "Ami", "");
        assertEquals("Ami", capsResults[0]);
        assertEquals("আমি", capsResults[1]);
        assertEquals("Amino", capsResults[2]);

        String[] noEnMatch = SuggestionEngine.getSuggestions(Mode.AVRO, "dhonnobad", "");
        assertEquals("dhonnobad", noEnMatch[0]);
        assertEquals("ধন্যবাদ", noEnMatch[1]);
        assertEquals("", noEnMatch[2]);

        assertEquals("তুমি", SuggestionEngine.getSuggestions(Mode.AVRO, "tumi", "")[1]);
        assertEquals("টুমি", SuggestionEngine.getSuggestions(Mode.AVRO, "Tumi", "")[1]);
        assertEquals("ঐ", SuggestionEngine.getSuggestions(Mode.AVRO, "OI", "")[1]);
        assertEquals("ওই", SuggestionEngine.getSuggestions(Mode.AVRO, "Oi", "")[1]);
        assertEquals("ঔ", SuggestionEngine.getSuggestions(Mode.AVRO, "OU", "")[1]);
        assertEquals("দুঃখ", SuggestionEngine.getSuggestions(Mode.AVRO, "duHHkho", "")[1]);
        assertEquals("চাঁদ", SuggestionEngine.getSuggestions(Mode.AVRO, "caqqd", "")[1]);
        assertEquals("বিজ্ঞান", SuggestionEngine.getSuggestions(Mode.AVRO, "biggan", "")[1]);
    }

    @Test
    public void nextWordPredictionAfterSpaceMatchesExpected() {
        List<String> afterThank = Arrays.asList(SuggestionEngine.getSuggestions(Mode.EN, "", "thank"));
        assertTrue(afterThank.contains("you"));

        List<String> afterGood = Arrays.asList(SuggestionEngine.getSuggestions(Mode.EN, "", "good"));
        assertTrue(afterGood.contains("morning"));
        assertTrue(afterGood.contains("night"));
        assertTrue(afterGood.contains("luck"));

        List<String> afterAmi = Arrays.asList(SuggestionEngine.getSuggestions(Mode.AVRO, "", "আমি"));
        assertTrue(afterAmi.contains("তোমাকে"));
        assertTrue(afterAmi.contains("ভালো"));
        assertTrue(afterAmi.contains("আছি"));
    }
}
