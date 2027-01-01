package com.emon.keyboard;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Categorized emoji & kaomoji dataset with 380+ Unicode emojis, 40+ kaomojis,
 * and keyword-based search.
 */
public final class EmojiData {

    public enum Category {
        RECENT("🕒", "Recent"),
        SMILEYS("😀", "Smileys"),
        HEARTS("❤️", "Hearts"),
        HANDS("👍", "Hands"),
        ANIMALS("🐶", "Animals"),
        FOOD("🍕", "Food"),
        TRAVEL("✈️", "Travel"),
        OBJECTS("💡", "Objects"),
        SYMBOLS("✨", "Symbols"),
        KAOMOJI("(◠‿◠)", "Kaomoji");

        public final String icon;
        public final String label;

        Category(String icon, String label) {
            this.icon = icon;
            this.label = label;
        }
    }

    private EmojiData() {
    }

    public static final String[] SMILEYS = {
            "😀", "😃", "😄", "😁", "😆", "😅", "🤣", "😂",
            "🙂", "🙃", "🫠", "😉", "😊", "😇", "🥰", "😍",
            "🤩", "😘", "😗", "☺️", "😚", "😙", "🥲", "😋",
            "😛", "😜", "🤪", "😝", "🤑", "🤗", "🤭", "🫢",
            "🤫", "🤔", "🫡", "🤐", "🤨", "😐", "😑", "😶",
            "😏", "😒", "🙄", "😬", "😌", "😔", "😪", "🤤",
            "😴", "😷", "🤒", "🤕", "🤢", "🤮", "🤧", "🥵",
            "🥶", "🥴", "😵", "🤯", "🤠", "🥳", "🥸", "😎",
            "🤓", "🧐", "😕", "😟", "🙁", "😮", "😢", "😭"
    };

    public static final String[] HEARTS = {
            "❤️", "🧡", "💛", "💚", "💙", "💜", "🖤", "🤍",
            "🤎", "💔", "❣️", "💕", "💞", "💓", "💗", "💖",
            "💘", "💝", "💟", "❤️‍🔥", "❤️‍🩹", "🩷", "🩵", "🩶",
            "💌", "💋", "😍", "🥰", "😘", "🫶", "💏", "💑",
            "🌹", "🌺", "🌸", "💐", "💍", "💒", "🥹", "🤗"
    };

    public static final String[] HANDS = {
            "👍", "👎", "👌", "🤌", "🤏", "✌️", "🤞", "🫰",
            "🤟", "🤘", "🤙", "👈", "👉", "👆", "👇", "☝️",
            "✋", "🤚", "🖐️", "🖖", "👋", "🫱", "🫲", "🫳",
            "🫴", "👏", "🙌", "🫶", "👐", "🤲", "🤝", "🙏",
            "✍️", "💅", "🤳", "💪", "🦾", "✊", "👊", "🤛",
            "🤜", "🫂", "👀", "👁️", "🧠", "👂", "👃", "🦶"
    };

    public static final String[] ANIMALS = {
            "🐶", "🐱", "🐭", "🐹", "🐰", "🦊", "🐻", "🐼",
            "🐻‍❄️", "🐨", "🐯", "🦁", "🐮", "🐷", "🐸", "🐵",
            "🙈", "🙉", "🙊", "🐒", "🐔", "🐧", "🐦", "🐤",
            "🦆", "🦅", "🦉", "🦇", "🐺", "🐗", "🐴", "🦄",
            "🐝", "🐛", "🦋", "🐌", "🐞", "🐜", "🐢", "🐍",
            "🦎", "🐙", "🐟", "🐬", "🐳", "🦈", "🐘", "🦒"
    };

    public static final String[] FOOD = {
            "🍎", "🍐", "🍊", "🍋", "🍌", "🍉", "🍇", "🍓",
            "🫐", "🍈", "🍒", "🍑", "🥭", "🍍", "🥥", "🥝",
            "🍅", "🍆", "🥑", "🥦", "🥬", "🥒", "🌶️", "🌽",
            "🥕", "🧄", "🧅", "🥔", "🍞", "🥐", "🥖", "🧀",
            "🥚", "🍳", "🥞", "🥓", "🥩", "🍗", "🍖", "🌭",
            "🍔", "🍟", "🍕", "🥪", "🌮", "🌯", "🍜", "🍛",
            "🍚", "🍱", "🥟", "🍤", "🍦", "🍧", "🍨", "🍩",
            "🍪", "🎂", "🍰", "🧁", "🍫", "🍬", "☕", "🍵"
    };

    public static final String[] TRAVEL = {
            "🚗", "🚕", "🚙", "🚌", "🚎", "🏎️", "🚓", "🚑",
            "🚒", "🚐", "🛻", "🚚", "🚛", "🚜", "🛵", "🏍️",
            "🚲", "🛴", "🚂", "🚆", "🚇", "🚊", "✈️", "🛫",
            "🛬", "🚀", "🛸", "🚁", "⛵", "🚤", "🚢", "⛴️",
            "🏠", "🏡", "🏢", "🏥", "🏦", "🏨", "🏫", "🕌",
            "🏛️", "🏟️", "🗼", "🗽", "🗺️", "🧭", "🏖️", "⛰️"
    };

    public static final String[] OBJECTS = {
            "⌚", "📱", "📲", "💻", "⌨️", "🖥️", "🖨️", "🖱️",
            "🎧", "🎤", "🎼", "📷", "📸", "📹", "🎥", "📺",
            "📻", "⏰", "⏱️", "🔋", "🔌", "💡", "🔦", "🕯️",
            "💸", "💵", "💳", "💰", "💎", "⚖️", "🛠️", "🔧",
            "🔨", "⚙️", "🔒", "🔓", "🔑", "🗝️", "📦", "📫",
            "✏️", "✒️", "📝", "📁", "📅", "📌", "📎", "✂️"
    };

    public static final String[] SYMBOLS = {
            "✨", "🌟", "⭐", "🔥", "💥", "💫", "⚡", "☀️",
            "🌙", "🌈", "☔", "❄️", "🎉", "🎊", "🎈", "🎁",
            "🏆", "🥇", "🥈", "🥉", "🎯", "🎮", "🎵", "🎶",
            "💯", "✅", "❌", "⭕", "❗", "❓", "‼️", "⁉️",
            "➕", "➖", "✖️", "➗", "♾️", "♻️", "⚠️", "🚫",
            "🔔", "🔕", "💬", "💭", "🇧🇩", "🇺🇸", "🇬🇧", "🇮🇳"
    };

    public static final String[] KAOMOJI = {
            "(◠‿◠)", "(づ｡◕‿‿◕｡)づ", "¯\\_(ツ)_/¯", "(╯°□°）╯︵ ┻━┻",
            "(╥﹏╥)", "(ง'̀-'́)ง", "(｡♥‿♥｡)", "(•‿•)",
            "(¬‿¬)", "(☞ﾟヮﾟ)☞", "☜(ﾟヮﾟ☜)", "(ᵔᴥᵔ)",
            "(>_<)", "(o_O)", "(^‿^)", "(ಠ_ಠ)",
            "(づ￣ ³￣)づ", "(=^･ω･^=)", "(๑•̀ㅂ•́)و✧", "ಥ_ಥ",
            "(•̀ᴗ•́)و", "ʕ•ᴥ•ʔ", "(ﾉ◕ヮ◕)ﾉ*:･ﾟ✧", "(｡•́︿•̀｡)",
            "(´･_･`)", "(T_T)", "(^o^)/", "(^_^;)",
            "(✿◠‿◠)", "(☆▽☆)", "(⊙_⊙)", "(ಥ‿ಥ)",
            "(づ◡﹏◡)づ", "(¬_¬)", "ヽ(•‿•)ノ", "( ˘ ³˘)♥",
            "(~˘▾˘)~", "ヾ(＠⌒ー⌒＠)ノ", "(╯︵╰,)", "(´｡• ᵕ •｡`)",
            "┬─┬ノ( º _ ºノ)", "(o^▽^o)"
    };

    private static final Map<String, String[]> SEARCH_KEYWORDS = new HashMap<>();

    static {
        SEARCH_KEYWORDS.put("smile", new String[]{"😀", "😃", "😄", "😁", "🙂", "😊", "😇", "☺", "(◠‿◠)", "(•‿•)", "(^‿^)"});
        SEARCH_KEYWORDS.put("happy", new String[]{"😀", "😄", "😁", "😊", "🥳", "🥰", "😍", "🤩", "(^o^)/", "(☆▽☆)"});
        SEARCH_KEYWORDS.put("laugh", new String[]{"😂", "🤣", "😆", "😅"});
        SEARCH_KEYWORDS.put("love", new String[]{"❤️", "😍", "🥰", "😘", "💕", "💖", "💗", "💓", "🫶", "💌", "(｡♥‿♥｡)", "( ˘ ³˘)♥"});
        SEARCH_KEYWORDS.put("heart", new String[]{"❤️", "🧡", "💛", "💚", "💙", "💜", "🖤", "🤍", "💔", "💕", "💖", "❤️‍🔥"});
        SEARCH_KEYWORDS.put("sad", new String[]{"😢", "😭", "😔", "🙁", "😟", "(╥﹏╥)", "ಥ_ಥ", "(T_T)", "(╯︵╰,)"});
        SEARCH_KEYWORDS.put("cry", new String[]{"😭", "😢", "🥹", "ಥ_ಥ", "(╥﹏╥)", "(T_T)"});
        SEARCH_KEYWORDS.put("angry", new String[]{"😡", "(ಠ_ಠ)", "(╯°□°）╯︵ ┻━┻", "(ง'̀-'́)ง"});
        SEARCH_KEYWORDS.put("cool", new String[]{"😎", "🥸", "🤩", "(•̀ᴗ•́)و", "¯\\_(ツ)_/¯"});
        SEARCH_KEYWORDS.put("shrug", new String[]{"¯\\_(ツ)_/¯"});
        SEARCH_KEYWORDS.put("kiss", new String[]{"😘", "😗", "😚", "😙", "💋", "( ˘ ³˘)♥"});
        SEARCH_KEYWORDS.put("hug", new String[]{"🤗", "🫂", "(づ｡◕‿‿◕｡)づ", "(づ￣ ³￣)づ"});
        SEARCH_KEYWORDS.put("fire", new String[]{"🔥", "💥", "❤️‍🔥", "✨", "⚡"});
        SEARCH_KEYWORDS.put("star", new String[]{"⭐", "🌟", "✨", "💫", "🤩", "(☆▽☆)"});
        SEARCH_KEYWORDS.put("ok", new String[]{"👌", "👍", "✅", "💯", "(๑•̀ㅂ•́)و✧"});
        SEARCH_KEYWORDS.put("yes", new String[]{"👍", "✅", "💯", "👌", "🙌"});
        SEARCH_KEYWORDS.put("no", new String[]{"👎", "❌", "🚫", "🙅"});
        SEARCH_KEYWORDS.put("clap", new String[]{"👏", "🙌", "🎉", "🎊"});
        SEARCH_KEYWORDS.put("pray", new String[]{"🙏", "🤲", "🫶"});
        SEARCH_KEYWORDS.put("hand", new String[]{"👋", "✋", "👍", "👎", "👌", "✌️", "🤞", "🤝", "🙏", "💪"});
        SEARCH_KEYWORDS.put("bangla", new String[]{"🇧🇩", "৳", "🕌", "❤️"});
        SEARCH_KEYWORDS.put("bd", new String[]{"🇧🇩", "🕌", "❤️"});
        SEARCH_KEYWORDS.put("food", new String[]{"🍕", "🍔", "🍟", "🍜", "🍛", "🍚", "🎂", "🍰", "☕", "🍵"});
        SEARCH_KEYWORDS.put("tea", new String[]{"☕", "🍵"});
        SEARCH_KEYWORDS.put("coffee", new String[]{"☕"});
        SEARCH_KEYWORDS.put("cake", new String[]{"🎂", "🍰", "🧁", "🎉"});
        SEARCH_KEYWORDS.put("party", new String[]{"🥳", "🎉", "🎊", "🎈", "🎁", "✨"});
        SEARCH_KEYWORDS.put("cat", new String[]{"🐱", "(=^･ω･^=)"});
        SEARCH_KEYWORDS.put("dog", new String[]{"🐶", "ʕ•ᴥ•ʔ"});
        SEARCH_KEYWORDS.put("flower", new String[]{"🌹", "🌺", "🌸", "💐", "(✿◠‿◠)"});
        SEARCH_KEYWORDS.put("car", new String[]{"🚗", "🚕", "🚙", "🚌", "🏎️", "🚀"});
        SEARCH_KEYWORDS.put("plane", new String[]{"✈️", "🛫", "🛬", "🚀"});
        SEARCH_KEYWORDS.put("phone", new String[]{"📱", "📲", "☎️", "💻", "⌨️"});
        SEARCH_KEYWORDS.put("music", new String[]{"🎵", "🎶", "🎧", "🎤", "🎼"});
        SEARCH_KEYWORDS.put("moon", new String[]{"🌙", "⭐", "✨", "😴"});
        SEARCH_KEYWORDS.put("sun", new String[]{"☀️", "🌈", "🔥"});
        SEARCH_KEYWORDS.put("rain", new String[]{"☔", "🌈", "❄️"});
        SEARCH_KEYWORDS.put("money", new String[]{"💸", "💵", "💳", "💰", "💎"});
        SEARCH_KEYWORDS.put("sleep", new String[]{"😴", "😪", "🌙"});
        SEARCH_KEYWORDS.put("think", new String[]{"🤔", "🧐", "🤨"});
        SEARCH_KEYWORDS.put("wow", new String[]{"😮", "🤯", "🤩", "✨", "(⊙_⊙)"});
        SEARCH_KEYWORDS.put("check", new String[]{"✅", "💯", "👍"});
        SEARCH_KEYWORDS.put("win", new String[]{"🏆", "🥇", "🥈", "🥉", "🎯", "🔥"});
        SEARCH_KEYWORDS.put("flip", new String[]{"(╯°□°）╯︵ ┻━┻", "┬─┬ノ( º _ ºノ)"});
        SEARCH_KEYWORDS.put("kaomoji", KAOMOJI);
    }

    public static String[] getEmojisForCategory(Category category) {
        switch (category) {
            case SMILEYS:
                return SMILEYS;
            case HEARTS:
                return HEARTS;
            case HANDS:
                return HANDS;
            case ANIMALS:
                return ANIMALS;
            case FOOD:
                return FOOD;
            case TRAVEL:
                return TRAVEL;
            case OBJECTS:
                return OBJECTS;
            case SYMBOLS:
                return SYMBOLS;
            case KAOMOJI:
                return KAOMOJI;
            case RECENT:
            default:
                return new String[0];
        }
    }

    public static List<String> search(String rawQuery) {
        List<String> results = new ArrayList<>();
        if (rawQuery == null || rawQuery.trim().isEmpty()) {
            return results;
        }
        String q = rawQuery.trim().toLowerCase(Locale.US);
        for (Map.Entry<String, String[]> entry : SEARCH_KEYWORDS.entrySet()) {
            if (entry.getKey().contains(q) || q.contains(entry.getKey())) {
                for (String item : entry.getValue()) {
                    if (!results.contains(item)) {
                        results.add(item);
                    }
                }
            }
        }
        // Also match literal emoji or kaomoji substrings
        for (Category cat : Category.values()) {
            if (cat == Category.RECENT) {
                continue;
            }
            if (cat.label.toLowerCase(Locale.US).contains(q)) {
                for (String item : getEmojisForCategory(cat)) {
                    if (!results.contains(item)) {
                        results.add(item);
                    }
                }
            } else {
                for (String item : getEmojisForCategory(cat)) {
                    if (item.toLowerCase(Locale.US).contains(q) && !results.contains(item)) {
                        results.add(item);
                    }
                }
            }
        }
        return results;
    }

    public static int getTotalEmojiCount() {
        return SMILEYS.length + HEARTS.length + HANDS.length + ANIMALS.length
                + FOOD.length + TRAVEL.length + OBJECTS.length + SYMBOLS.length;
    }
}
