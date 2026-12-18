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
    public void avroPrefixMatchesExpectedBengaliWords() {
        List<String> amResults = Arrays.asList(SuggestionEngine.getSuggestions(Mode.AVRO, "am", ""));
        assertTrue(amResults.contains("আমি"));
        assertTrue(amResults.contains("আমার"));
        assertTrue(amResults.contains("আমাকে"));

        List<String> bangResults = Arrays.asList(SuggestionEngine.getSuggestions(Mode.AVRO, "bang", ""));
        assertTrue(bangResults.contains("বাংলা"));
        assertTrue(bangResults.contains("বাংলাদেশ"));
        assertTrue(bangResults.contains("বাঙালি"));
    }

    @Test
    public void nextWordPredictionAfterSpaceMatchesExpected() {
        List<String> afterAmi = Arrays.asList(SuggestionEngine.getSuggestions(Mode.AVRO, "", "আমি"));
        assertTrue(afterAmi.contains("তোমাকে"));
        assertTrue(afterAmi.contains("ভালো"));
        assertTrue(afterAmi.contains("আছি"));
    }
}
