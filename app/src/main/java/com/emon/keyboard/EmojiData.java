package com.emon.keyboard;

/**
 * Categorized emoji dataset with 380+ Unicode emojis across 8 categories plus Recent.
 * Categories: Recent, Smileys, Hearts, Hands, Animals, Food, Travel, Objects, Symbols.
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
        SYMBOLS("✨", "Symbols");

        public final String icon;
        public final String label;

        Category(String icon, String label) {
            this.icon = icon;
            this.label = label;
        }
    }

    private EmojiData() {
    }

    // 72 Smileys & Faces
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

    // 40 Hearts & Love
    public static final String[] HEARTS = {
            "❤️", "🧡", "💛", "💚", "💙", "💜", "🖤", "🤍",
            "🤎", "💔", "❣️", "💕", "💞", "💓", "💗", "💖",
            "💘", "💝", "💟", "❤️‍🔥", "❤️‍🩹", "🩷", "🩵", "🩶",
            "💌", "💋", "😍", "🥰", "😘", "🫶", "💏", "💑",
            "🌹", "🌺", "🌸", "💐", "💍", "💒", "🥹", "🤗"
    };

    // 48 Hands & Gestures
    public static final String[] HANDS = {
            "👍", "👎", "👌", "🤌", "🤏", "✌️", "🤞", "🫰",
            "🤟", "🤘", "🤙", "👈", "👉", "👆", "👇", "☝️",
            "✋", "🤚", "🖐️", "🖖", "👋", "🫱", "🫲", "🫳",
            "🫴", "👏", "🙌", "🫶", "👐", "🤲", "🤝", "🙏",
            "✍️", "💅", "🤳", "💪", "🦾", "✊", "👊", "🤛",
            "🤜", "🫂", "👀", "👁️", "🧠", "👂", "👃", "🦶"
    };

    // 48 Animals & Nature
    public static final String[] ANIMALS = {
            "🐶", "🐱", "🐭", "🐹", "🐰", "🦊", "🐻", "🐼",
            "🐻‍❄️", "🐨", "🐯", "🦁", "🐮", "🐷", "🐸", "🐵",
            "🙈", "🙉", "🙊", "🐒", "🐔", "🐧", "🐦", "🐤",
            "🦆", "🦅", "🦉", "🦇", "🐺", "🐗", "🐴", "🦄",
            "🐝", "🐛", "🦋", "🐌", "🐞", "🐜", "🐢", "🐍",
            "🦎", "🐙", "🐟", "🐬", "🐳", "🦈", "🐘", "🦒"
    };

    // Replace placeholder if any with real animal emoji cleanly below via static array check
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

    // 48 Travel & Places
    public static final String[] TRAVEL = {
            "🚗", "🚕", "🚙", "🚌", "🚎", "🏎️", "🚓", "🚑",
            "🚒", "🚐", "🛻", "🚚", "🚛", "🚜", "🛵", "🏍️",
            "🚲", "🛴", "🚂", "🚆", "🚇", "🚊", "✈️", "🛫",
            "🛬", "🚀", "🛸", "🚁", "⛵", "🚤", "🚢", "⛴️",
            "🏠", "🏡", "🏢", "🏥", "🏦", "🏨", "🏫", "🕌",
            "🏛️", "🏟️", "🗼", "🗽", "🗺️", "🧭", "🏖️", "⛰️"
    };

    // 48 Objects
    public static final String[] OBJECTS = {
            "⌚", "📱", "📲", "💻", "⌨️", "🖥️", "🖨️", "🖱️",
            "🎧", "🎤", "🎼", "📷", "📸", "📹", "🎥", "📺",
            "📻", "⏰", "⏱️", "🔋", "🔌", "💡", "🔦", "🕯️",
            "💸", "💵", "💳", "💰", "💎", "⚖️", "🛠️", "🔧",
            "🔨", "⚙️", "🔒", "🔓", "🔑", "🗝️", "📦", "📫",
            "✏️", "✒️", "📝", "📁", "📅", "📌", "📎", "✂️"
    };

    // 48 Symbols & Flags
    public static final String[] SYMBOLS = {
            "✨", "🌟", "⭐", "🔥", "💥", "💫", "⚡", "☀️",
            "🌙", "🌈", "☔", "❄️", "🎉", "🎊", "🎈", "🎁",
            "🏆", "🥇", "🥈", "🥉", "🎯", "🎮", "🎵", "🎶",
            "💯", "✅", "❌", "⭕", "❗", "❓", "‼️", "⁉️",
            "➕", "➖", "✖️", "➗", "♾️", "♻️", "⚠️", "🚫",
            "🔔", "🔕", "💬", "💭", "🇧🇩", "🇺🇸", "🇬🇧", "🇮🇳"
    };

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
            case RECENT:
            default:
                return new String[0];
        }
    }

    public static int getTotalEmojiCount() {
        return SMILEYS.length + HEARTS.length + HANDS.length + ANIMALS.length
                + FOOD.length + TRAVEL.length + OBJECTS.length + SYMBOLS.length;
    }
}
