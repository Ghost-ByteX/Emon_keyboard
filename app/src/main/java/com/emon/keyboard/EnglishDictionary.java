package com.emon.keyboard;

import android.content.Context;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Local, offline 12,000+ common English word dictionary with frequency scores.
 * Loaded from assets/en_words.txt and indexed alphabetically for instant O(log N) prefix search.
 */
public final class EnglishDictionary {

    public static final String ASSET_FILE_NAME = "en_words.txt";

    private static final class Entry {
        final String word;
        final int freq;

        Entry(String word, int freq) {
            this.word = word;
            this.freq = freq;
        }
    }

    private static final class Snapshot {
        final String[] sortedWords;
        final int[] sortedFreqs;

        Snapshot(String[] sortedWords, int[] sortedFreqs) {
            this.sortedWords = sortedWords;
            this.sortedFreqs = sortedFreqs;
        }
    }

    private static final String[] FALLBACK_WORDS = {
            "android", "are", "awesome", "bangla", "bangladesh", "best", "call", "can", "come",
            "day", "emon", "english", "family", "for", "friend", "friends", "from", "good",
            "goodbye", "google", "great", "happy", "have", "held", "hello", "help", "here", "home",
            "how", "keyboard", "kind", "know", "like", "love", "luck", "make", "morning", "name",
            "nice", "night", "not", "ok", "okay", "people", "phone", "please", "really", "right",
            "see", "send", "sorry", "thank", "thanks", "that", "the", "this", "time", "today",
            "tomorrow", "tonight", "welcome", "what", "when", "where", "with", "work", "world",
            "yes", "yesterday", "you", "your"
    };

    private static volatile Snapshot snapshot;
    private static volatile boolean assetLoadAttempted = false;

    private EnglishDictionary() {
    }

    /**
     * Loads assets/en_words.txt once in a thread-safe manner (call from background or onCreate).
     */
    public static void init(Context context) {
        if (context == null || (snapshot != null && snapshot.sortedWords.length >= 1000)) {
            return;
        }
        synchronized (EnglishDictionary.class) {
            if (snapshot != null && snapshot.sortedWords.length >= 1000) {
                return;
            }
            if (assetLoadAttempted) {
                return;
            }
            assetLoadAttempted = true;
            try (InputStream is = context.getAssets().open(ASSET_FILE_NAME)) {
                Snapshot loaded = parseStream(is);
                if (loaded.sortedWords.length > 0) {
                    snapshot = loaded;
                }
            } catch (IOException ignored) {
                if (snapshot == null) {
                    snapshot = buildFallbackSnapshot();
                }
            }
        }
    }

    /**
     * Directly loads a dictionary stream (used by unit tests or custom loaders).
     */
    public static void loadFromStream(InputStream is) throws IOException {
        if (is == null) {
            return;
        }
        Snapshot loaded = parseStream(is);
        if (loaded.sortedWords.length > 0) {
            synchronized (EnglishDictionary.class) {
                snapshot = loaded;
                assetLoadAttempted = true;
            }
        }
    }

    public static int size() {
        Snapshot s = getSnapshot();
        return s.sortedWords.length;
    }

    /**
     * Returns up to {@code limit} lowercase dictionary words starting with {@code prefix},
     * ordered by descending frequency (ties broken alphabetically).
     * Never allocates large collections; runs in O(log N + bucket).
     */
    public static List<String> getTopPrefixMatches(String prefix, int limit, String excludeLower) {
        if (prefix == null || prefix.isEmpty() || limit <= 0) {
            return new ArrayList<>(0);
        }
        String lower = prefix.toLowerCase(Locale.US);
        Snapshot s = getSnapshot();
        String[] words = s.sortedWords;
        int[] freqs = s.sortedFreqs;

        int start = lowerBound(words, lower);
        if (start >= words.length) {
            return new ArrayList<>(0);
        }

        // Track top `limit` entries without sorting the entire bucket
        String[] bestWords = new String[limit];
        int[] bestFreqs = new int[limit];
        int count = 0;

        for (int i = start; i < words.length; i++) {
            String w = words[i];
            if (!w.startsWith(lower)) {
                break;
            }
            if (excludeLower != null && w.equals(excludeLower)) {
                continue;
            }
            int f = freqs[i];

            if (count < limit) {
                int pos = count;
                while (pos > 0 && isHigherPriority(w, f, bestWords[pos - 1], bestFreqs[pos - 1])) {
                    bestWords[pos] = bestWords[pos - 1];
                    bestFreqs[pos] = bestFreqs[pos - 1];
                    pos--;
                }
                bestWords[pos] = w;
                bestFreqs[pos] = f;
                count++;
            } else if (isHigherPriority(w, f, bestWords[limit - 1], bestFreqs[limit - 1])) {
                int pos = limit - 1;
                while (pos > 0 && isHigherPriority(w, f, bestWords[pos - 1], bestFreqs[pos - 1])) {
                    bestWords[pos] = bestWords[pos - 1];
                    bestFreqs[pos] = bestFreqs[pos - 1];
                    pos--;
                }
                bestWords[pos] = w;
                bestFreqs[pos] = f;
            }
        }

        List<String> result = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            result.add(bestWords[i]);
        }
        return result;
    }

    /**
     * Applies typing capitalization style from {@code typed} onto {@code candidate}:
     * - "HEL" -> "HELLO"
     * - "Hel" -> "Hello"
     * - "hel" -> "hello"
     */
    public static String applyCasePattern(String candidate, String typed) {
        if (candidate == null || candidate.isEmpty() || typed == null || typed.isEmpty()) {
            return candidate != null ? candidate : "";
        }
        int letterCount = 0;
        int upperCount = 0;
        for (int i = 0; i < typed.length(); i++) {
            char c = typed.charAt(i);
            if (Character.isLetter(c)) {
                letterCount++;
                if (Character.isUpperCase(c)) {
                    upperCount++;
                }
            }
        }
        if (letterCount >= 2 && upperCount == letterCount) {
            return candidate.toUpperCase(Locale.US);
        }
        if (Character.isUpperCase(typed.charAt(0))) {
            return Character.toUpperCase(candidate.charAt(0)) + candidate.substring(1);
        }
        return candidate;
    }

    private static boolean isHigherPriority(String w1, int f1, String w2, int f2) {
        if (f1 != f2) {
            return f1 > f2;
        }
        return w1.compareTo(w2) < 0;
    }

    private static int lowerBound(String[] words, String target) {
        int lo = 0;
        int hi = words.length;
        while (lo < hi) {
            int mid = (lo + hi) >>> 1;
            if (words[mid].compareTo(target) < 0) {
                lo = mid + 1;
            } else {
                hi = mid;
            }
        }
        return lo;
    }

    private static Snapshot getSnapshot() {
        Snapshot s = snapshot;
        if (s != null) {
            return s;
        }
        synchronized (EnglishDictionary.class) {
            if (snapshot == null) {
                snapshot = buildFallbackSnapshot();
            }
            return snapshot;
        }
    }

    private static Snapshot parseStream(InputStream is) throws IOException {
        List<Entry> entries = new ArrayList<>(12500);
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty()) {
                    continue;
                }
                int tab = line.indexOf('\t');
                String word;
                int freq;
                if (tab > 0) {
                    word = line.substring(0, tab).trim().toLowerCase(Locale.US);
                    try {
                        freq = Integer.parseInt(line.substring(tab + 1).trim());
                    } catch (NumberFormatException ignored) {
                        freq = 100;
                    }
                } else {
                    word = line.toLowerCase(Locale.US);
                    freq = Math.max(100, 100000 - entries.size());
                }
                if (!word.isEmpty()) {
                    entries.add(new Entry(word, freq));
                }
            }
        }

        // Sort alphabetically for O(log N) prefix binary search
        entries.sort(Comparator.comparing(e -> e.word));

        // Deduplicate, keeping the highest frequency per word
        List<Entry> unique = new ArrayList<>(entries.size());
        for (Entry e : entries) {
            if (!unique.isEmpty() && unique.get(unique.size() - 1).word.equals(e.word)) {
                Entry prev = unique.get(unique.size() - 1);
                if (e.freq > prev.freq) {
                    unique.set(unique.size() - 1, e);
                }
            } else {
                unique.add(e);
            }
        }

        String[] words = new String[unique.size()];
        int[] freqs = new int[unique.size()];
        for (int i = 0; i < unique.size(); i++) {
            words[i] = unique.get(i).word;
            freqs[i] = unique.get(i).freq;
        }
        return new Snapshot(words, freqs);
    }

    private static Snapshot buildFallbackSnapshot() {
        String[] sorted = Arrays.copyOf(FALLBACK_WORDS, FALLBACK_WORDS.length);
        Arrays.sort(sorted);
        int[] freqs = new int[sorted.length];
        for (int i = 0; i < sorted.length; i++) {
            String w = sorted[i];
            if (w.equals("good")) freqs[i] = 210000;
            else if (w.equals("thank")) freqs[i] = 195000;
            else if (w.equals("that")) freqs[i] = 190000;
            else if (w.equals("hello")) freqs[i] = 180000;
            else if (w.equals("thanks")) freqs[i] = 175000;
            else if (w.equals("google")) freqs[i] = 165000;
            else if (w.equals("help")) freqs[i] = 160000;
            else if (w.equals("goodbye")) freqs[i] = 140000;
            else if (w.equals("held")) freqs[i] = 135000;
            else freqs[i] = 50000;
        }
        return new Snapshot(sorted, freqs);
    }
}
