package com.emon.keyboard;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.emon.keyboard.KeyboardLayouts.Mode;

import org.junit.Test;

import java.util.Arrays;
import java.util.List;

public class SuggestionEngineTest {

    @Test
    public void englishPrefixMatchesExpectedWords() {
        List<String> results = Arrays.asList(SuggestionEngine.getSuggestions(Mode.EN, "hel", ""));
        assertTrue(results.contains("hello"));
        assertTrue(results.contains("help"));
        assertTrue(results.contains("held"));
        assertEquals("hello", results.get(1)); // middle slot holds best match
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
    public void avroShowsExactEnglishFirstAndBengaliInMiddle() {
        String[] amiResults = SuggestionEngine.getSuggestions(Mode.AVRO, "ami", "");
        assertEquals("ami", amiResults[0]);
        assertEquals("আমি", amiResults[1]);
        assertEquals("আমার", amiResults[2]);

        String[] amResults = SuggestionEngine.getSuggestions(Mode.AVRO, "am", "");
        assertEquals("am", amResults[0]);
        assertEquals("আমি", amResults[1]);
        assertEquals("আমার", amResults[2]);

        String[] bangResults = SuggestionEngine.getSuggestions(Mode.AVRO, "bang", "");
        assertEquals("bang", bangResults[0]);
        assertEquals("বাংলা", bangResults[1]);
        assertEquals("বাংলাদেশ", bangResults[2]);

        String[] bdResults = SuggestionEngine.getSuggestions(Mode.AVRO, "bangladesh", "");
        assertEquals("bangladesh", bdResults[0]);
        assertEquals("বাংলাদেশ", bdResults[1]);

        String[] capsResults = SuggestionEngine.getSuggestions(Mode.AVRO, "Ami", "");
        assertEquals("Ami", capsResults[0]);
        assertEquals("আমি", capsResults[1]);
    }

    @Test
    public void nextWordPredictionAfterSpaceMatchesExpected() {
        List<String> afterAmi = Arrays.asList(SuggestionEngine.getSuggestions(Mode.AVRO, "", "আমি"));
        assertTrue(afterAmi.contains("তোমাকে"));
        assertTrue(afterAmi.contains("ভালো"));
        assertTrue(afterAmi.contains("আছি"));
    }
}
