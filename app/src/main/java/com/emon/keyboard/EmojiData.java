package com.emon.keyboard;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Fully offline categorized emoji & kaomoji dataset (1,100+ Unicode emojis,
 * 50+ kaomojis, Fitzpatrick skin-tone variants, and English/Bangla/Banglish search).
 */
public final class EmojiData {

    public enum Category {
        RECENT("🕒", "Recent"),
        SMILEYS("😊", "Smileys"),
        NATURE("🌸", "Nature"),
        FOOD("🎂", "Food"),
        ACTIVITY("🏀", "Activity"),
        TRAVEL("🚗", "Travel"),
        OBJECTS("👑", "Objects"),
        SYMBOLS("🔺", "Symbols"),
        FLAGS("🚩", "Flags"),
        KAOMOJI("(◠‿◠)", "Kaomoji");

        public final String icon;
        public final String label;

        Category(String icon, String label) {
            this.icon = icon;
            this.label = label;
        }
    }

    /** Top category bar order matching Ridmik-style icon strip (Kaomoji lives on bottom bar). */
    public static final Category[] TOP_BAR_CATEGORIES = {
            Category.RECENT,
            Category.SMILEYS,
            Category.NATURE,
            Category.FOOD,
            Category.ACTIVITY,
            Category.TRAVEL,
            Category.OBJECTS,
            Category.SYMBOLS,
            Category.FLAGS
    };

    private static final String[] SKIN_TONE_MODIFIERS = {
            "\uD83C\uDFFB", // Light
            "\uD83C\uDFFC", // Medium-Light
            "\uD83C\uDFFD", // Medium
            "\uD83C\uDFFE", // Medium-Dark
            "\uD83C\uDFFF"  // Dark
    };

    private EmojiData() {
    }

    public static final String[] SMILEYS = {
            // Classic faces & expressions
            "😀", "😃", "😄", "😁", "😆", "😅", "🤣", "😂", "🙂",
            "🙃", "🫠", "😉", "😊", "😇", "🥰", "😍", "🤩", "😘",
            "😗", "☺️", "😚", "😙", "🥲", "😋", "😛", "😜", "🤪",
            "😝", "🤑", "🤗", "🤭", "🫢", "🫣", "🤫", "🤔", "🫡",
            "🤐", "🤨", "😐", "😑", "😶", "🫥", "😶‍🌫️", "😏", "😒",
            "🙄", "😬", "😮‍💨", "🤥", "😌", "😔", "😪", "🤤", "😴",
            "😷", "🤒", "🤕", "🤢", "🤮", "🤧", "🥵", "🥶", "🥴",
            "😵", "😵‍💫", "🤯", "🤠", "🥳", "🥸", "😎", "🤓", "🧐",
            "😕", "🫤", "😟", "🙁", "☹️", "😮", "😯", "😲", "😳",
            "🥺", "🥹", "😦", "😧", "😨", "😰", "😥", "😢", "😭",
            "😱", "😖", "😣", "😞", "😓", "😩", "😫", "🥱", "😤",
            "😡", "😠", "🤬", "😈", "👿", "💀", "☠️", "💩", "🤡",
            "👹", "👺", "👻", "👽", "👾", "🤖", "😺", "😸", "😹",
            "😻", "😼", "😽", "🙀", "😿", "😾", "🙈", "🙉", "🙊",
            // Hearts & affection
            "❤️", "🧡", "💛", "💚", "💙", "💜", "🖤", "🤍", "🤎",
            "🩷", "🩵", "🩶", "💔", "❤️‍🔥", "❤️‍🩹", "❣️", "💕", "💞",
            "💓", "💗", "💖", "💘", "💝", "💟", "💌", "💋", "💯",
            "💢", "💥", "💫", "💦", "💨", "🕳️", "💬", "👁️‍🗨️", "🗨️",
            "🗯️", "💭", "💤",
            // Hands & gestures
            "👋", "🤚", "🖐️", "✋", "🖖", "🫱", "🫲", "🫳", "🫴",
            "👌", "🤌", "🤏", "✌️", "🤞", "🫰", "🤟", "🤘", "🤙",
            "👈", "👉", "👆", "🖕", "👇", "☝️", "🫵", "👍", "👎",
            "✊", "👊", "🤛", "🤜", "👏", "🙌", "🫶", "👐", "🤲",
            "🤝", "🙏", "✍️", "💅", "🤳", "💪", "🦾", "🦿", "🦵",
            "🦶", "👂", "🦻", "👃", "🧠", "🫀", "🫁", "🦷", "🦴",
            "👀", "👁️", "👅", "👄", "🫦",
            // People & roles
            "👶", "🧒", "👦", "👧", "🧑", "👱", "👨", "🧔", "👩",
            "🧓", "👴", "👵", "🙍", "🙎", "🙅", "🙆", "💁", "🙋",
            "🧏", "🙇", "🤦", "🤷", "👮", "🕵️", "💂", "🥷", "👷",
            "🫅", "🤴", "👸", "👳", "👲", "🧕", "🤵", "👰", "🤰",
            "👼", "🎅", "🤶", "🦸", "🦹", "🧙", "🧚", "🧛", "🧜",
            "🧝", "🧞", "🧟", "💆", "💇", "🚶", "🧍", "🧎", "🏃",
            "💃", "🕺", "👯", "🫂", "🗣️", "👤", "👥", "👪", "💏",
            "💑"
    };

    public static final String[] NATURE = {
            // Animals
            "🐶", "🐱", "🐭", "🐹", "🐰", "🦊", "🐻", "🐼", "🐻‍❄️",
            "🐨", "🐯", "🦁", "🐮", "🐷", "🐽", "🐸", "🐵", "🐒",
            "🦍", "🦧", "🐕", "🐩", "🐺", "🦝", "🐈", "🐈‍⬛", "🐅",
            "🐆", "🐴", "🐎", "🦄", "🦓", "🦌", "🦬", "🐂", "🐃",
            "🐄", "🐖", "🐗", "🐏", "🐑", "🐐", "🐪", "🐫", "🦙",
            "🦒", "🐘", "🦣", "🦏", "🦛", "🐁", "🐀", "🐇", "🐿️",
            "🦫", "🦔", "🦇", "🦥", "🦦", "🦨", "🦘", "🦡", "🐾",
            // Birds
            "🦃", "🐔", "🐓", "🐣", "🐤", "🐥", "🐦", "🐧", "🕊️",
            "🦅", "🦆", "🦢", "🦉", "🦤", "🪶", "🦩", "🦚", "🦜",
            "🐦‍⬛", "🪿",
            // Reptiles, amphibians & sea life
            "🐊", "🐢", "🦎", "🐍", "🐲", "🐉", "🦕", "🦖", "🐳",
            "🐋", "🐬", "🦭", "🐟", "🐠", "🐡", "🦈", "🐙", "🐚",
            "🪸", "🪼", "🐌", "🦋", "🐛", "🐜", "🐝", "🪲", "🐞",
            "🦗", "🪳", "🕷️", "🕸️", "🦂", "🦟", "🪰", "🪱", "🦠",
            // Flowers & plants
            "💐", "🌸", "💮", "🪷", "🏵️", "🌹", "🥀", "🌺", "🌻",
            "🌼", "🌷", "🪻", "🌱", "🪴", "🌲", "🌳", "🌴", "🌵",
            "🌾", "🌿", "☘️", "🍀", "🍁", "🍂", "🍃", "🪹", "🪺",
            "🍄",
            // Sky & weather
            "🌑", "🌒", "🌓", "🌔", "🌕", "🌖", "🌗", "🌘", "🌙",
            "🌚", "🌛", "🌜", "🌡️", "☀️", "🌝", "🌞", "🪐", "⭐",
            "🌟", "🌠", "🌌", "☁️", "⛅", "⛈️", "🌤️", "🌥️", "🌦️",
            "🌧️", "🌨️", "🌩️", "🌪️", "🌫️", "🌬️", "🌀", "🌈", "☂️",
            "☔", "⚡", "❄️", "☃️", "⛄", "☄️", "🔥", "💧", "🌊"
    };

    public static final String[] FOOD = {
            // Fruits
            "🍇", "🍈", "🍉", "🍊", "🍋", "🍌", "🍍", "🥭", "🍎",
            "🍏", "🍐", "🍑", "🍒", "🍓", "🫐", "🥝", "🍅", "🫒",
            "🥥",
            // Vegetables
            "🥑", "🍆", "🥔", "🥕", "🌽", "🌶️", "🫑", "🥒", "🥬",
            "🥦", "🧄", "🧅", "🥜", "🫘", "🌰", "🫚", "🫛",
            // Bread & prepared foods
            "🍞", "🥐", "🥖", "🫓", "🥨", "🥯", "🥞", "🧇", "🧀",
            "🍖", "🍗", "🥩", "🥓", "🍔", "🍟", "🍕", "🌭", "🥪",
            "🌮", "🌯", "🫔", "🥙", "🧆", "🥚", "🍳", "🥘", "🍲",
            "🫕", "🥣", "🥗", "🍿", "🧈", "🧂", "🥫",
            // Asian & noodles
            "🍱", "🍘", "🍙", "🍚", "🍛", "🍜", "🍝", "🍠", "🍢",
            "🍣", "🍤", "🍥", "MOON", "🍡", "🥟", "🥠", "🥡",
            // Sea & sweets
            "🦀", "🦞", "🦐", "🦑", "🦪", "🍦", "🍧", "🍨", "🍩",
            "🍪", "🎂", "🍰", "🧁", "🥧", "🍫", "🍬", "🍭", "🍮",
            "🍯",
            // Drinks & utensils
            "🍼", "🥛", "☕", "🫖", "🍵", "🍶", "🍾", "🍷", "🍸",
            "🍹", "🍺", "🍻", "🥂", "🥃", "🫗", "🥤", "🧋", "🧃",
            "🧉", "🧊", "🥢", "🍽️", "🍴", "🥄", "🔪", "🫙"
    };

    public static final String[] ACTIVITY = {
            // Celebration & awards
            "🎃", "🎄", "🎆", "🎇", "🧨", "✨", "🎈", "🎉", "🎊",
            "🎋", "🎍", "🎎", "🎏", "🎐", "🎑", "🧧", "🎀", "🎁",
            "🎗️", "🎟️", "🎫", "🎖️", "🏆", "🏅", "🥇", "🥈", "🥉",
            // Sports
            "⚽", "⚾", "🥎", "🏀", "🏐", "🏈", "🏉", "🎾", "🥏",
            "🎳", "🏏", "🏑", "🏒", "🥍", "🏓", "🏸", "🥊", "🥋",
            "🥅", "⛳", "⛸️", "🎣", "🤿", "🎽", "🎿", "🛷", "🥌",
            "🎯", "🪀", "🪁", "🔫", "🎱", "🔮", "🪄", "🎮", "🕹️",
            "🎰", "🎲", "🧩", "🧸", "🪅", "🪩", "🪆", "♠️", "♥️",
            "♦️", "♣️", "♟️", "🃏", "🀄", "🎴",
            // Arts, hobbies & music
            "🎭", "🖼️", "🎨", "🧵", "🪡", "🧶", "🪢", "🎼", "🎵",
            "🎶", "🎙️", "🎚️", "🎛️", "🎤", "🎧", "📻", "🎷", "🪗",
            "🎸", "🎹", "🎺", "🎻", "🪕", "🥁", "🪘", "🪇", "🪈",
            "🎬", "🏹", "🎪", "🚴", "🏊", "🏋️", "🧘", "🧗", "🏄"
    };

    public static final String[] TRAVEL = {
            // Maps & geography
            "🌍", "🌎", "🌏", "🌐", "🗺️", "🗾", "🧭", "🏔️", "⛰️",
            "🌋", "🗻", "🏕️", "🏖️", "🏜️", "🏝️", "🏞️",
            // Buildings & landmarks
            "🏟️", "🏛️", "🏗️", "🧱", "🪨", "🪵", "🛖", "🏘️", "🏚️",
            "🏠", "🏡", "🏢", "🏣", "🏤", "🏥", "🏦", "🏨", "🏩",
            "🏪", "🏫", "🏬", "🏭", "🏯", "🏰", "💒", "🗼", "🗽",
            "⛪", "🕌", "🛕", "🕍", "⛩️", "🕋", "⛲", "⛺", "🌁",
            "🌃", "🏙️", "🌄", "🌅", "🌆", "🌇", "🌉", "♨️", "🎠",
            "🛝", "🎡", "🎢", "💈",
            // Vehicles
            "🚂", "🚃", "🚄", "🚅", "🚆", "🚇", "🚈", "🚉", "🚊",
            "🚝", "🚞", "🚋", "🚌", "🚍", "🚎", "🚐", "🚑", "🚒",
            "🚓", "🚔", "🚕", "🚖", "🚗", "🚘", "🚙", "🛻", "🚚",
            "🚛", "🚜", "🏎️", "🏍️", "🛵", "🦽", "🦼", "🛺", "🚲",
            "🛴", "🛹", "🛼", "🚏", "🛣️", "🛤️", "🛢️", "⛽", "🛞",
            "🚨", "🚥", "🚦", "🛑", "🚧", "⚓", "🛟", "⛵", "🛶",
            "🚤", "🛳️", "⛴️", "🛥️", "🚢", "✈️", "🛩️", "🛫", "🛬",
            "🪂", "💺", "🚁", "🚟", "🚠", "🚡", "🛰️", "🚀", "🛸",
            // Travel items & clocks
            "🛎️", "🧳", "⌛", "⏳", "⌚", "⏰", "⏱️", "⏲️", "🕰️",
            "🕛", "🕧", "🕐", "🕑", "🕒", "🕓", "🕔", "🕕", "🕖",
            "🕗", "🕘", "🕙", "🕚"
    };

    public static final String[] OBJECTS = {
            // Clothing & crowns
            "👓", "🕶️", "🥽", "🥼", "🦺", "👔", "👕", "👖", "🧣",
            "🧤", "🧥", "🧦", "👗", "👘", "🥻", "🩱", "🩲", "🩳",
            "👙", "👚", "🪭", "👛", "👜", "👝", "🛍️", "🎒", "🩴",
            "👞", "👟", "🥾", "🥿", "👠", "👡", "🩰", "👢", "🪮",
            "👑", "👒", "🎩", "🎓", "🧢", "🪖", "⛑️", "📿", "💄",
            "💍", "💎",
            // Sound & tech
            "🔇", "🔈", "🔉", "🔊", "📢", "📣", "📯", "🔔", "🔕",
            "📱", "📲", "☎️", "📞", "📟", "📠", "🔋", "🪫", "🔌",
            "💻", "🖥️", "🖨️", "⌨️", "🖱️", "🖲️", "💽", "💾", "💿",
            "📀", "🧮", "🎥", "🎞️", "📽️", "📺", "📷", "📸", "📹",
            "📼", "🔍", "🔎", "🕯️", "💡", "🔦", "🏮", "🪔",
            // Books, paper & money
            "📔", "📕", "📖", "📗", "📘", "📙", "📚", "📓", "📒",
            "📃", "📜", "📄", "📰", "🗞️", "📑", "🔖", "🏷️", "💰",
            "🪙", "💴", "💵", "💶", "💷", "💸", "💳", "🧾", "💹",
            // Mail & office
            "✉️", "📧", "📨", "📩", "📤", "📥", "📦", "📫", "📪",
            "📬", "📭", "📮", "🗳️", "✏️", "✒️", "🖋️", "🖊️", "🖌️",
            "🖍️", "📝", "💼", "📁", "📂", "🗂️", "📅", "📆", "🗒️",
            "🗓️", "📇", "📈", "📉", "📊", "📋", "📌", "📍", "📎",
            "🖇️", "📏", "📐", "✂️", "🗃️", "🗄️", "🗑️",
            // Locks, tools & household
            "🔒", "🔓", "🔏", "🔐", "🔑", "🗝️", "🔨", "🪓", "⛏️",
            "⚒️", "🛠️", "🗡️", "⚔️", "💣", "🪃", "🛡️", "🪚", "🔧",
            "🪛", "🔩", "⚙️", "🗜️", "⚖️", "🦯", "🔗", "⛓️", "🪝",
            "🧰", "🧲", "🪜", "⚗️", "🧪", "🧫", "🧬", "🔬", "🔭",
            "📡", "💉", "🩸", "💊", "🩹", "🩼", "🩺", "🩻", "🚪",
            "🛗", "🪞", "🪟", "🛏️", "🛋️", "🪑", "🚽", "🪠", "🚿",
            "🛁", "🪤", "🪒", "🧴", "🧷", "🧹", "🧺", "🧻", "🪣",
            "🧼", "🫧", "🪥", "🧽", "🧯", "🛒", "🗿", "🪪"
    };

    public static final String[] SYMBOLS = {
            // Transport & warning signs
            "🏧", "🚮", "🚰", "♿", "🚹", "🚺", "🚻", "🚼", "🚾",
            "🛂", "🛃", "🛄", " baggage", "⚠️", "🚸", "⛔", "🚫", "🚳",
            "🚭", "🚯", "🚱", " pedestrians", "📵", "🔞", "☢️", "☣️",
            // Arrows
            "⬆️", "↗️", "➡️", "↘️", "⬇️", "↙️", "⬅️", "↖️", "↕️",
            "↔️", "↩️", "↪️", "⤴️", "⤵️", "🔃", "🔄", "🔙", "🔚",
            "🔛", "🔜", "🔝",
            // Religion & zodiac
            "🛐", "⚛️", "🕉️", "✡️", "☸️", "☯️", "✝️", "☦️", "☪️",
            "☮️", "🕎", "🔯", "🪯", "♈", "♉", "♊", "♋", "♌",
            "♍", "♎", "♏", "♐", "♑", "♒", "♓", "⛎",
            // Media controls
            "🔀", "🔁", "🔂", "▶️", "⏩", "⏭️", "⏯️", "◀️", "⏪",
            "⏮️", "🔼", "⏫", "🔽", "⏬", "⏸️", "⏹️", "⏺️", "⏏️",
            "🎦", "🔅", "🔆", "📶", "🛜", "📳", "📴",
            // Math & punctuation
            "♀️", "♂️", "⚧️", "✖️", "➕", "➖", "➗", "🟰", "♾️",
            "‼️", "⁉️", "❓", "❔", "❕", "❗", "〰️", "💱", "💲",
            "⚕️", "♻️", "⚜️", "🔱", "📛", "🔰", "⭕", "✅", "☑️",
            "✔️", "❌", "❎", "➰", "➿", "〽️", "✳️", "✴️", "❇️",
            "©️", "®️", "™️",
            // Numbers & keycaps
            "#️⃣", "*️⃣", "0️⃣", "1️⃣", "2️⃣", "3️⃣", "4️⃣", "5️⃣", "6️⃣",
            "7️⃣", "8️⃣", "9️⃣", "🔟",
            // Word marks
            "🔠", "🔡", "🔢", "🔣", "🔤", "🅰️", "🆎", "🅱️", "🆑",
            "🆒", "🆓", "ℹ️", "🆔", "Ⓜ️", "🆕", "NG", "🅾️", "🆗",
            "🅿️", "🆘", "🆙", "🆚",
            // Geometric shapes
            "🔴", "🟠", "🟡", "🟢", "🔵", "🟣", "🟤", "⚫", "⚪",
            "🟥", "🟧", "🟨", "🟩", "🟦", "🟪", "🟫", "⬛", "⬜",
            "◼️", "◻️", "◾", "◽", "▪️", "▫️", "🔶", "🔷", "🔸",
            "🔹", "🔺", "🔻", "💠", "🔘", "🔳", "🔲"
    };

    public static final String[] FLAGS = {
            // Popular & South Asia / Middle East first
            "🇧🇩", "🇮🇳", "🇵🇰", "🇳🇵", "🇱🇰", "🇧🇹", "🇲🇻", "🇦🇫", "🇸🇦",
            "🇦🇪", "🇶🇦", "🇰🇼", "🇴🇲", "🇧🇭", "🇯🇴", "🇮🇶", "🇮🇷", "🇹🇷",
            "🇪🇬", "🇲🇾", "🇸🇬", "🇮🇩", "🇹🇭", "🇻🇳", "🇵🇭", "🇯🇵", "🇰🇷",
            "🇨🇳", "🇹🇼", "🇭🇰", "🇲🇲", "🇰🇭", "🇱🇦", "🇺🇸", "🇬🇧", "🇨🇦",
            "🇦🇺", "🇳🇿", "🇩🇪", "🇫🇷", "🇮🇹", "🇪🇸", "🇵🇹", "🇳🇱", "🇧🇪",
            "🇨🇭", "🇦🇹", "🇸🇪", "🇳🇴", "🇩🇰", "🇫🇮", "🇮🇪", "🇵🇱", "🇷🇺",
            "🇺🇦", "🇬🇷", "🇭🇺", "🇨🇿", "🇷🇴", "🇧🇬", "🇭🇷", "🇷🇸", "🇧🇦",
            "🇦🇱", "🇲🇰", "🇲🇪", "🇸🇮", "🇸🇰", "🇪🇪", "🇱🇻", "🇱🇹", "🇧🇾",
            "🇲🇩", "🇮🇸", "🇱🇺", "🇲🇹", "🇨🇾", "🇲🇨", "🇱🇮", "🇦🇩", "🇸🇲",
            "🇻🇦", "🇧🇷", "🇦🇷", "🇨🇱", "🇨🇴", "🇵🇪", "🇻🇪", "🇪🇨", "🇺🇾",
            "🇵🇾", "🇧🇴", "🇲🇽", "🇨🇺", "🇯🇲", "🇩🇴", "🇭🇹", "🇵🇷", "🇵🇦",
            "🇨🇷", "🇬🇹", "🇭🇳", "🇸🇻", "🇳🇮", "🇿🇦", "🇳🇬", "🇰🇪", "🇬🇭",
            "🇪🇹", "🇹🇿", "🇺🇬", "🇩🇿", "🇲🇦", "🇹🇳", "🇱🇾", "🇸🇩", "🇸🇸",
            "🇸🇳", "🇨🇲", "🇨🇮", "🇿🇼", "🇿🇲", "🇲🇿", "🇦🇴", "🇧🇼", "🇳🇦",
            "🇲🇬", "🇲🇺", "🇷🇼", "🇧🇮", "🇸🇴", "🇪🇷", "🇩🇯", "🇰🇿", "🇺🇿",
            "🇹🇯", "🇰🇬", "🇹🇲", "🇦🇿", "🇬🇪", "🇦🇲", "🇲🇳", "🇰🇵", "🇧🇳",
            "🇹🇱", "🇫🇯", "🇵🇬", "🇼🇸", "🇹🇴", "🇱🇧", "🇸🇾", "🇾🇪", "🇵🇸",
            "🏁", "🚩", "🎌", "🏴", "🏳️", "🏳️‍🌈", "🏳️‍⚧️", "🏴‍☠️"
    };

    // Sanitized copies (ensures only valid emoji glyphs appear in FOOD/SYMBOLS)
    private static final String[] CLEAN_FOOD = sanitizeFood();
    private static final String[] CLEAN_SYMBOLS = sanitizeSymbols();

    private static String[] sanitizeFood() {
        List<String> list = new ArrayList<>();
        for (String item : FOOD) {
            if ("MOON".equals(item)) {
                list.add("🥮");
            } else {
                list.add(item);
            }
        }
        return list.toArray(new String[0]);
    }

    private static String[] sanitizeSymbols() {
        List<String> list = new ArrayList<>();
        for (String item : SYMBOLS) {
            if (" baggage".equals(item)) {
                list.add("🛅");
            } else if (" pedestrians".equals(item)) {
                list.add("🚷");
            } else if ("NG".equals(item)) {
                list.add("🆖");
            } else {
                list.add(item);
            }
        }
        return list.toArray(new String[0]);
    }

    public static final class KaomojiGroup {
        public final String id;
        public final int titleResId;
        public final String[] items;

        public KaomojiGroup(String id, int titleResId, String[] items) {
            this.id = id;
            this.titleResId = titleResId;
            this.items = items;
        }
    }

    public static final String[] KAOMOJI_HAPPY = {
            "(◕‿◕)", "(＾▽＾)", "(◠‿◠)", "(•‿•)", "(^‿^)", "(o^▽^o)",
            "(｡◕‿◕｡)", "(✿◠‿◠)", "(☆▽☆)", "(^o^)/", "＼(^o^)／", "ヽ(•‿•)ノ",
            "ヾ(＠⌒ー⌒＠)ノ", "(~˘▾˘)~", "(≧▽≦)", "(^▽^)", "(￣▽￣)", "(´▽`)",
            "(•̀ᴗ•́)و", "(๑•̀ㅂ•́)و✧", "(ﾉ◕ヮ◕)ﾉ*:･ﾟ✧", "(⌒‿⌒)", "(^∇^)", "(*^‿^*)",
            "(´∀`)", "(°▽°)", "(￣ω￣)", "(*≧▽≦)", "(≧◡≦)", "(^ω^)"
    };

    public static final String[] KAOMOJI_LOVE = {
            "(♡‿♡)", "(｡♥‿♥｡)", "( ˘ ³˘)♥", "(づ￣ ³￣)づ", "(づ￣³￣)づ", "(´｡• ᵕ •｡`)",
            "(♥ω♥)", "(♥‿♥)", "(♡˙︶˙♡)", "(´,,•ω•,,)♡", "(*˘︶˘*).｡.:*♡", "(っ˘з(˘⌣˘ )",
            "(♡°▽°♡)", "( ˘ ³˘)❤", "(♥_♥)", "(ღ˘⌣˘ღ)", "(❤ω❤)", "(´♡‿♡`)",
            "(*♡∀♡)", "(๑♡⌓♡๑)", "(●♡∀♡)", "(づ｡♥‿♥｡)づ", "(/^-^(^ ^*)/", "⊂(・▽・⊂)"
    };

    public static final String[] KAOMOJI_SAD = {
            "(╥﹏╥)", "ಥ_ಥ", "(T_T)", "(｡•́︿•̀｡)", "(´･_･`)", "(╯︵╰,)",
            "(ಥ‿ಥ)", "(>_<)", "(;´༎ຶД༎ຶ`)", "(ノ_<。)", "(っ˘̩╭╮˘̩)っ", "(´;︵;`)",
            "(；＿；)", "(｡T ω T｡)", "(ಥ﹏ಥ)", "(；ω；)", "(っ- ‸ - ς)", "(っ˘̩⌒˘̩)っ",
            "(╥_╥)", "(；_；)", "(´-﹏-`；)", "(ノ_<、)", "(>﹏<)", "(´；ω；`)"
    };

    public static final String[] KAOMOJI_ANGRY = {
            "(ಠ_ಠ)", "ಠ_ಠ", "(ง'̀-'́)ง", "(¬_¬)", "(ノಠ益ಠ)ノ", "(╬ಠ益ಠ)",
            "(¬‿¬)", "(◣_◢)", "(￣ヘ￣)", "(ಠ益ಠ)", "(>__<)", "(눈_눈)",
            "(ง •̀_•́)ง", "(ノ｀Д´)ノ", "(ಠ_ಠ)凸", "(҂ `з´ )", "(｀ε´)", "(╬ Ò﹏Ó)",
            "(凸ಠ益ಠ)凸", "(¬_¬\")", "(；¬_¬)", "(๑`^´๑)"
    };

    public static final String[] KAOMOJI_SURPRISED = {
            "(⊙_⊙)", "(o_O)", "(•_•)", "(>_<)>", "(°ロ°)", "(O_O)",
            "(⊙＿⊙')", "(°o°)", "(ﾟдﾟ)", "(ﾟoﾟ)", "(⊙△⊙)", "(´⊙ω⊙`)",
            "(・o・)", "(°Д°)", "(⊙ө⊙)", "(ﾟ∀ﾟ)", "(ﾟДﾟ)", "(o_o)",
            "(°▽°;)", "(°□°;)", "(O.O)", "(⊙﹏⊙)"
    };

    public static final String[] KAOMOJI_SLEEPY = {
            "(っ˘ω˘ς )", "(￣o￣) . z Z", "(-_-)zzz", "(－_－) zzZ", "(˘ω˘)", "(ᴗ˳ᴗ)",
            "( -.-) =з", "(っ-.-)っ", "(=_=)", "(￣ρ￣)..zzZ", "(∪｡∪)｡｡｡zzZ", "(´-ω-`)",
            "(ーωー)", "(～￣▽￣)～", "(っ˘ڡ˘ς)", "(-ω-ゞ)", "(p_-)zzZ", "(ˇ▽ˇ)〜"
    };

    public static final String[] KAOMOJI_CAT = {
            "(=^･ω･^=)", "(=^･^=)", "(=^･ｪ･^=)", "(=´∇｀=)", "(=^‥^=)", "(=｀ω´=)",
            "(=①ω①=)", "(=^･ω･^)y＝", "ฅ^•ﻌ•^ฅ", "(^=◕ᴥ◕=^)", "(=^・^=)", "(=⌒‿‿⌒=)",
            "(=^-ω-^=)", "(=①ェ①=)", "(=;ェ;=)", "(^･o･^)ﾉ\"", "(=ＴェＴ=)", "(=ΦｴΦ=)",
            "(=｀ェ´=)", "(=ﾟωﾟ)ﾉ", "ฅ(•ㅅ•❀)ฅ", "(=^-^=)"
    };

    public static final String[] KAOMOJI_BEAR = {
            "ʕ•ᴥ•ʔ", "(ᵔᴥᵔ)", "ʕ •ᴥ•ʔ", "ʕっ•ᴥ•ʔっ", "ʕ´•ᴥ•`ʔ", "ʕ ꈍᴥꈍʔ",
            "ʕง•ᴥ•ʔง", "ʕノ•ᴥ•ʔノ", "ʕ º ᴥ ºʔ", "ʕ•̫͡•ʔ", "ʕ ᵔᴥᵔ ʔ", "ʕ •́؈•̀ ʔ",
            "ʕ·ᴥ·ʔ", "ʕ•̀ω•́ʔ✧", "⊂(￣(ｴ)￣)⊃", "(￣(ｴ)￣)", "(*￣(ｴ)￣*)", "ʕ•́ᴥ•̀ʔっ"
    };

    public static final String[] KAOMOJI_SHRUG = {
            "¯\\_(ツ)_/¯", "¯\\_( ͡° ͜ʖ ͡°)_/¯", "¯\\_(⊙_ʖ⊙)_/¯", "¯\\_(-_-)_/¯",
            "¯\\_(•_•)_/¯", "¯\\_(>_<)_/¯", "┐(￣∀￣)┌", "┐(‘～`;)┌",
            "┐(︶▽︶)┌", "┐(￣ヘ￣)┌", "┐(シ)┌", "ヽ(￣～￣)ノ",
            "╮(╯▽╰)╭", "╮(─▽─)╭", "╮(. ❛ ᴗ ❛.)╭", "┐(´ー｀)┌"
    };

    public static final String[] KAOMOJI_TABLE_FLIP = {
            "(╯°□°)╯︵ ┻━┻", "(╯°□°）╯︵ ┻━┻", "(ノಠ益ಠ)ノ彡┻━┻", "┬─┬ノ( º _ ºノ)",
            "(╯ರ ~ ರ)╯︵ ┻━┻", "(ノ°Д°）ノ︵ ┻━┻", "(┛◉Д◉)┛彡┻━┻", "(╯︵╰,) ┻━┻",
            "(╯°Д°)╯︵ ┻━┻", "┻━┻︵ \\(°□°)/ ︵ ┻━┻", "(╯°□°)╯︵ ʞooq", "┬─┬ ノ( ゜-゜ノ)",
            "(ノ•̀ o •́ )ノ ~ ┻━┻", "ʕノ•ᴥ•ʔノ ︵ ┻━┻", "(╯`Д´)╯︵ ┻━┻", "┳━┳ ノ(°-°ノ)"
    };

    public static final String[] KAOMOJI_HUG_CHEER = {
            "(づ｡◕‿‿◕｡)づ", "(づ◡﹏◡)づ", "(づ￣ ³￣)づ ♡", "⊂(・﹏・⊂)", "⊂(◉‿◉)つ",
            "(⊃｡•́‿•̀｡)⊃", "ヽ(´▽`)/", "\\(^o^)/", "＼(＾▽＾)／", "♪┏(・o･)┛♪",
            "♪┗(・o･)┓♪", "ヘ( ^o^)ノ＼(^_^ )", "(*^o^)人(^o^*)", "٩(◕‿◕｡)۶",
            "٩(ˊᗜˋ*)و", "ヾ(･ω･*)ﾉ", "ヾ(＾-＾)ノ", "(っ´▽`)っ", "(っˆڡˆς)",
            "ヽ(°〇°)ﾉ", "＼(￣▽￣)／", "ヽ(o^ ^o)ﾉ"
    };

    public static final String[] KAOMOJI_SHY_COOL = {
            "(☞ﾟヮﾟ)☞", "☜(ﾟヮﾟ☜)", "(☞ ͡° ͜ʖ ͡°)☞", "(｡•̀ᴗ-)✧", "(^_^;)",
            "(¬‿¬ )", "(⌐■_■)", "(•_•) ( •_•)>⌐■-■", "( ͡° ͜ʖ ͡°)", "( ͡~ ͜ʖ ͡°)",
            "(⁄ ⁄•⁄ω⁄•⁄ ⁄)", "(*/ω＼)", "(*/ω＼*)", "(//▽//)", "(´///`)",
            "(o´ω`o)", "(・_・;)", "(;^_^A", "( ˘︹˘ )", "( ˘▽˘)っ♨",
            "(－‸ლ)", "(งツ)ว"
    };

    public static final KaomojiGroup[] KAOMOJI_GROUPS = {
            new KaomojiGroup("happy", R.string.kaomoji_cat_happy, KAOMOJI_HAPPY),
            new KaomojiGroup("love", R.string.kaomoji_cat_love, KAOMOJI_LOVE),
            new KaomojiGroup("sad", R.string.kaomoji_cat_sad, KAOMOJI_SAD),
            new KaomojiGroup("angry", R.string.kaomoji_cat_angry, KAOMOJI_ANGRY),
            new KaomojiGroup("surprised", R.string.kaomoji_cat_surprised, KAOMOJI_SURPRISED),
            new KaomojiGroup("sleepy", R.string.kaomoji_cat_sleepy, KAOMOJI_SLEEPY),
            new KaomojiGroup("cat", R.string.kaomoji_cat_cat, KAOMOJI_CAT),
            new KaomojiGroup("bear", R.string.kaomoji_cat_bear, KAOMOJI_BEAR),
            new KaomojiGroup("shrug", R.string.kaomoji_cat_shrug, KAOMOJI_SHRUG),
            new KaomojiGroup("table_flip", R.string.kaomoji_cat_table_flip, KAOMOJI_TABLE_FLIP),
            new KaomojiGroup("hug_cheer", R.string.kaomoji_cat_hug_cheer, KAOMOJI_HUG_CHEER),
            new KaomojiGroup("shy_cool", R.string.kaomoji_cat_shy_cool, KAOMOJI_SHY_COOL)
    };

    public static final String[] KAOMOJI = buildAllKaomoji();
    private static final Set<String> KAOMOJI_SET = new HashSet<>(Arrays.asList(KAOMOJI));

    private static String[] buildAllKaomoji() {
        Set<String> unique = new LinkedHashSet<>();
        for (KaomojiGroup group : KAOMOJI_GROUPS) {
            for (String item : group.items) {
                if (item != null && !item.isEmpty()) {
                    unique.add(item);
                }
            }
        }
        return unique.toArray(new String[0]);
    }

    public static boolean isKaomoji(String item) {
        return item != null && KAOMOJI_SET.contains(item);
    }

    private static final Set<String> SKIN_TONE_SUPPORTED = new HashSet<>(Arrays.asList(
            "👋", "🤚", "🖐️", "✋", "🖖", "🫱", "🫲", "🫳", "🫴",
            "👌", "🤌", "🤏", "✌️", "🤞", "🫰", "🤟", "🤘", "🤙",
            "👈", "👉", "👆", "🖕", "👇", "☝️", "🫵", "👍", "👎",
            "✊", "👊", "🤛", "🤜", "👏", "🙌", "🫶", "👐", "🤲",
            "🙏", "✍️", "💅", "🤳", "💪", "🦵", "🦶", "👂", "🦻", "👃",
            "👶", "🧒", "👦", "👧", "🧑", "👱", "👨", "🧔", "👩",
            "🧓", "👴", "👵", "🙍", "🙎", "🙅", "🙆", "💁", "🙋",
            "🧏", "🙇", "🤦", "🤷", "👮", "🕵️", "💂", "🥷", "👷",
            "🫅", "🤴", "👸", "👳", "👲", "🧕", "🤵", "👰", "🤰",
            "👼", "🎅", "🤶", "🦸", "🦹", "🧙", "🧚", "🧛", "🧜",
            "🧝", "💆", "💇", "🚶", "🧍", "🧎", "🏃", "💃", "🕺",
            "🚴", "🏊", "🏋️", "🧘", "🧗", "🏄"
    ));

    private static final Map<String, String[]> SEARCH_KEYWORDS = new HashMap<>();

    static {
        SEARCH_KEYWORDS.put("smile", new String[]{"😀", "😃", "😄", "😁", "🙂", "😊", "😇", "☺️", "(◠‿◠)", "(•‿•)", "(^‿^)"});
        SEARCH_KEYWORDS.put("হাসি", new String[]{"😀", "😃", "😄", "😁", "😂", "🤣", "🙂", "😊", "(◠‿◠)", "(•‿•)"});
        SEARCH_KEYWORDS.put("happy", new String[]{"😀", "😄", "😁", "😊", "🥳", "🥰", "😍", "🤩", "(^o^)/", "(☆▽☆)"});
        SEARCH_KEYWORDS.put("খুশি", new String[]{"😀", "😄", "😁", "😊", "🥳", "🥰", "🤩", "(^o^)/"});
        SEARCH_KEYWORDS.put("laugh", new String[]{"😂", "🤣", "😆", "😅"});
        SEARCH_KEYWORDS.put("হাহা", new String[]{"😂", "🤣", "😆", "😅"});
        SEARCH_KEYWORDS.put("love", new String[]{"❤️", "😍", "🥰", "😘", "💕", "💖", "💗", "💓", "🫶", "💌", "(｡♥‿♥｡)", "( ˘ ³˘)♥"});
        SEARCH_KEYWORDS.put("ভালোবাসা", new String[]{"❤️", "😍", "🥰", "😘", "💕", "💖", "💗", "💓", "🫶", "💌", "(｡♥‿♥｡)"});
        SEARCH_KEYWORDS.put("ভালবাসা", new String[]{"❤️", "😍", "🥰", "😘", "💕", "💖", "💗", "💓", "🫶", "💌"});
        SEARCH_KEYWORDS.put("heart", new String[]{"❤️", "🧡", "💛", "💚", "💙", "💜", "🖤", "🤍", "💔", "💕", "💖", "❤️‍🔥"});
        SEARCH_KEYWORDS.put("মন", new String[]{"❤️", "💕", "💖", "💗", "💓", "💔", "🫶"});
        SEARCH_KEYWORDS.put("হৃদয়", new String[]{"❤️", "💕", "💖", "💗", "💓", "❤️‍🔥"});
        SEARCH_KEYWORDS.put("sad", new String[]{"😢", "😭", "😔", "🙁", "😟", "(╥﹏╥)", "ಥ_ಥ", "(T_T)", "(╯︵╰,)"});
        SEARCH_KEYWORDS.put("দুঃখ", new String[]{"😢", "😭", "😔", "🙁", "😟", "(╥﹏╥)", "(T_T)"});
        SEARCH_KEYWORDS.put("cry", new String[]{"😭", "😢", "🥹", "ಥ_ಥ", "(╥﹏╥)", "(T_T)"});
        SEARCH_KEYWORDS.put("কান্না", new String[]{"😭", "😢", "🥹", "ಥ_ಥ", "(╥﹏╥)"});
        SEARCH_KEYWORDS.put("angry", new String[]{"😡", "😠", "🤬", "(ಠ_ಠ)", "(╯°□°）╯︵ ┻━┻", "(ง'̀-'́)ง"});
        SEARCH_KEYWORDS.put("রাগ", new String[]{"😡", "😠", "🤬", "(ಠ_ಠ)", "(╯°□°）╯︵ ┻━┻"});
        SEARCH_KEYWORDS.put("cool", new String[]{"😎", "🥸", "🤩", "(•̀ᴗ•́)و", "¯\\_(ツ)_/¯"});
        SEARCH_KEYWORDS.put("কুল", new String[]{"😎", "🤩", "🔥"});
        SEARCH_KEYWORDS.put("shrug", new String[]{"¯\\_(ツ)_/¯"});
        SEARCH_KEYWORDS.put("kiss", new String[]{"😘", "😗", "😚", "😙", "💋", "( ˘ ³˘)♥"});
        SEARCH_KEYWORDS.put("চুমু", new String[]{"😘", "😗", "😚", "💋", "( ˘ ³˘)♥"});
        SEARCH_KEYWORDS.put("hug", new String[]{"🤗", "🫂", "(づ｡◕‿‿◕｡)づ", "(づ￣ ³￣)づ"});
        SEARCH_KEYWORDS.put("আলিঙ্গন", new String[]{"🤗", "🫂", "(づ｡◕‿‿◕｡)づ"});
        SEARCH_KEYWORDS.put("fire", new String[]{"🔥", "💥", "❤️‍🔥", "✨", "⚡"});
        SEARCH_KEYWORDS.put("আগুন", new String[]{"🔥", "💥", "❤️‍🔥", "⚡"});
        SEARCH_KEYWORDS.put("star", new String[]{"⭐", "🌟", "✨", "💫", "🤩", "(☆▽☆)"});
        SEARCH_KEYWORDS.put("তারা", new String[]{"⭐", "🌟", "✨", "💫"});
        SEARCH_KEYWORDS.put("ok", new String[]{"👌", "👍", "✅", "💯", "(๑•̀ㅂ•́)و✧"});
        SEARCH_KEYWORDS.put("ঠিক", new String[]{"👌", "👍", "✅", "💯"});
        SEARCH_KEYWORDS.put("yes", new String[]{"👍", "✅", "💯", "👌", "🙌"});
        SEARCH_KEYWORDS.put("no", new String[]{"👎", "❌", "🚫"});
        SEARCH_KEYWORDS.put("clap", new String[]{"👏", "🙌", "🎉", "🎊"});
        SEARCH_KEYWORDS.put("তালি", new String[]{"👏", "🙌", "🎉"});
        SEARCH_KEYWORDS.put("pray", new String[]{"🙏", "🤲", "🫶"});
        SEARCH_KEYWORDS.put("দোয়া", new String[]{"🙏", "🤲", "🕌"});
        SEARCH_KEYWORDS.put("নমস্কার", new String[]{"🙏", "🌸"});
        SEARCH_KEYWORDS.put("hand", new String[]{"👋", "✋", "👍", "👎", "👌", "✌️", "🤞", "🤝", "🙏", "💪"});
        SEARCH_KEYWORDS.put("হাত", new String[]{"👋", "✋", "👍", "👏", "🙏", "🤝", "💪"});
        SEARCH_KEYWORDS.put("bangla", new String[]{"🇧🇩", "🕌", "❤️", "✨"});
        SEARCH_KEYWORDS.put("বাংলা", new String[]{"🇧🇩", "🕌", "❤️", "✨"});
        SEARCH_KEYWORDS.put("bd", new String[]{"🇧🇩", "🕌", "❤️"});
        SEARCH_KEYWORDS.put("flag", FLAGS);
        SEARCH_KEYWORDS.put("পতাকা", new String[]{"🇧🇩", "🇮🇳", "🇵🇰", "🇺🇸", "🇬🇧", "🚩", "🏳️"});
        SEARCH_KEYWORDS.put("food", new String[]{"🍕", "🍔", "🍟", "🍜", "🍛", "🍚", "🎂", "🍰", "☕", "🍵"});
        SEARCH_KEYWORDS.put("খাবার", new String[]{"🍕", "🍔", "🍟", "🍜", "🍛", "🍚", "🎂", "🍰"});
        SEARCH_KEYWORDS.put("tea", new String[]{"☕", "🍵"});
        SEARCH_KEYWORDS.put("চা", new String[]{"☕", "🍵"});
        SEARCH_KEYWORDS.put("coffee", new String[]{"☕"});
        SEARCH_KEYWORDS.put("কফি", new String[]{"☕"});
        SEARCH_KEYWORDS.put("cake", new String[]{"🎂", "🍰", "🧁", "🎉"});
        SEARCH_KEYWORDS.put("কেক", new String[]{"🎂", "🍰", "🧁", "🎉"});
        SEARCH_KEYWORDS.put("birthday", new String[]{"🎂", "🎉", "🎊", "🎈", "🎁", "🥳"});
        SEARCH_KEYWORDS.put("জন্মদিন", new String[]{"🎂", "🎉", "🎊", "🎈", "🎁", "🥳"});
        SEARCH_KEYWORDS.put("party", new String[]{"🥳", "🎉", "🎊", "🎈", "🎁", "✨"});
        SEARCH_KEYWORDS.put("পার্টি", new String[]{"🥳", "🎉", "🎊", "🎈", "🎁"});
        SEARCH_KEYWORDS.put("cat", new String[]{"🐱", "😺", "😸", "😻", "(=^･ω･^=)"});
        SEARCH_KEYWORDS.put("বিড়াল", new String[]{"🐱", "😺", "😻", "(=^･ω･^=)"});
        SEARCH_KEYWORDS.put("dog", new String[]{"🐶", "🐕", "ʕ•ᴥ•ʔ"});
        SEARCH_KEYWORDS.put("কুকুর", new String[]{"🐶", "🐕", "ʕ•ᴥ•ʔ"});
        SEARCH_KEYWORDS.put("flower", new String[]{"🌹", "🌺", "🌸", "💐", "🌻", "🌷", "🪷", "(✿◠‿◠)"});
        SEARCH_KEYWORDS.put("ফুল", new String[]{"🌹", "🌺", "🌸", "💐", "🌻", "🌷", "🪷"});
        SEARCH_KEYWORDS.put("nature", new String[]{"🌸", "🌿", "🌳", "🌴", "🌻", "🌊", "⛰️", "🌈"});
        SEARCH_KEYWORDS.put("প্রকৃতি", new String[]{"🌸", "🌿", "🌳", "🌻", "🌊", "⛰️", "🌈"});
        SEARCH_KEYWORDS.put("sport", new String[]{"⚽", "🏏", "🏀", "🏐", "🎾", "🏆", "🥇"});
        SEARCH_KEYWORDS.put("খেলা", new String[]{"⚽", "🏏", "🏀", "🎮", "🏆", "🥇"});
        SEARCH_KEYWORDS.put("cricket", new String[]{"🏏", "🏆", "🇧🇩", "🔥"});
        SEARCH_KEYWORDS.put("ক্রিকেট", new String[]{"🏏", "🏆", "🇧🇩", "🔥"});
        SEARCH_KEYWORDS.put("football", new String[]{"⚽", "🏆", "🥅"});
        SEARCH_KEYWORDS.put("ফুটবল", new String[]{"⚽", "🏆", "🥅"});
        SEARCH_KEYWORDS.put("car", new String[]{"🚗", "🚕", "🚙", "🚌", "🏎️", "🚀"});
        SEARCH_KEYWORDS.put("গাড়ি", new String[]{"🚗", "🚕", "🚙", "🚌"});
        SEARCH_KEYWORDS.put("plane", new String[]{"✈️", "🛫", "🛬", "🚀"});
        SEARCH_KEYWORDS.put("phone", new String[]{"📱", "📲", "💻", "⌨️"});
        SEARCH_KEYWORDS.put("ফোন", new String[]{"📱", "📲"});
        SEARCH_KEYWORDS.put("crown", new String[]{"👑", "💎", "🏆", "⭐"});
        SEARCH_KEYWORDS.put("মুকুট", new String[]{"👑", "💎", "🏆"});
        SEARCH_KEYWORDS.put("music", new String[]{"🎵", "🎶", "🎧", "🎤", "🎼", "🎸"});
        SEARCH_KEYWORDS.put("গান", new String[]{"🎵", "🎶", "🎧", "🎤", "🎸"});
        SEARCH_KEYWORDS.put("moon", new String[]{"🌙", "🌕", "⭐", "✨", "😴"});
        SEARCH_KEYWORDS.put("চাঁদ", new String[]{"🌙", "🌕", "⭐", "✨"});
        SEARCH_KEYWORDS.put("sun", new String[]{"☀️", "🌞", "🌈", "🔥"});
        SEARCH_KEYWORDS.put("সূর্য", new String[]{"☀️", "🌞", "🌈"});
        SEARCH_KEYWORDS.put("rain", new String[]{"☔", "🌧️", "🌈", "❄️"});
        SEARCH_KEYWORDS.put("বৃষ্টি", new String[]{"☔", "🌧️", "🌈"});
        SEARCH_KEYWORDS.put("money", new String[]{"💸", "💵", "💳", "💰", "💎", "🪙"});
        SEARCH_KEYWORDS.put("টাকা", new String[]{"💸", "💵", "💰", "🪙"});
        SEARCH_KEYWORDS.put("sleep", new String[]{"😴", "😪", "🥱", "🌙", "💤"});
        SEARCH_KEYWORDS.put("ঘুম", new String[]{"😴", "😪", "🥱", "🌙", "💤"});
        SEARCH_KEYWORDS.put("think", new String[]{"🤔", "🧐", "🤨"});
        SEARCH_KEYWORDS.put("চিন্তা", new String[]{"🤔", "🧐", "🤨"});
        SEARCH_KEYWORDS.put("wow", new String[]{"😮", "🤯", "🤩", "✨", "(⊙_⊙)"});
        SEARCH_KEYWORDS.put("check", new String[]{"✅", "✔️", "💯", "👍"});
        SEARCH_KEYWORDS.put("win", new String[]{"🏆", "🥇", "🥈", "🥉", "🎯", "🔥"});
        SEARCH_KEYWORDS.put("জয়", new String[]{"🏆", "🥇", "🎉", "🔥"});
        SEARCH_KEYWORDS.put("game", new String[]{"🎮", "🕹️", "🎲", "♟️", "🎯"});
        SEARCH_KEYWORDS.put("flip", new String[]{"(╯°□°）╯︵ ┻━┻", "┬─┬ノ( º _ ºノ)"});
        SEARCH_KEYWORDS.put("has", new String[]{"😀", "😂", "🤣", "😊", "😄"});
        SEARCH_KEYWORDS.put("bhalo", new String[]{"👍", "👌", "❤️", "😊", "😍"});
        SEARCH_KEYWORDS.put("valo", new String[]{"👍", "👌", "❤️", "😊", "😍"});
        SEARCH_KEYWORDS.put("kanna", new String[]{"😭", "😢", "🥹", "(╥﹏╥)"});
        SEARCH_KEYWORDS.put("agun", new String[]{"🔥", "💥"});
        SEARCH_KEYWORDS.put("ful", new String[]{"🌹", "🌺", "🌸", "💐"});
        SEARCH_KEYWORDS.put("kaomoji", KAOMOJI);
        SEARCH_KEYWORDS.put("sticker", KAOMOJI);
        SEARCH_KEYWORDS.put("bear", KAOMOJI_BEAR);
        SEARCH_KEYWORDS.put("ভালুক", KAOMOJI_BEAR);
        SEARCH_KEYWORDS.put("sleepy", KAOMOJI_SLEEPY);
        SEARCH_KEYWORDS.put("surprised", KAOMOJI_SURPRISED);
        SEARCH_KEYWORDS.put("table", KAOMOJI_TABLE_FLIP);
        SEARCH_KEYWORDS.put("shrug", KAOMOJI_SHRUG);
        SEARCH_KEYWORDS.put("flip", KAOMOJI_TABLE_FLIP);
        SEARCH_KEYWORDS.put("cheer", KAOMOJI_HUG_CHEER);
        SEARCH_KEYWORDS.put("shy", KAOMOJI_SHY_COOL);
    }

    public static String[] getEmojisForCategory(Category category) {
        switch (category) {
            case SMILEYS:
                return SMILEYS;
            case NATURE:
                return NATURE;
            case FOOD:
                return CLEAN_FOOD;
            case ACTIVITY:
                return ACTIVITY;
            case TRAVEL:
                return TRAVEL;
            case OBJECTS:
                return OBJECTS;
            case SYMBOLS:
                return CLEAN_SYMBOLS;
            case FLAGS:
                return FLAGS;
            case KAOMOJI:
                return KAOMOJI;
            case RECENT:
            default:
                return new String[0];
        }
    }

    /**
     * Returns the base emoji plus 5 Fitzpatrick skin-tone variants when supported,
     * or an empty array when the emoji does not have skin-tone modifiers.
     */
    public static String[] getSkinToneVariants(String emoji) {
        if (emoji == null || emoji.isEmpty()) {
            return new String[0];
        }
        String base = stripSkinTone(emoji);
        if (!SKIN_TONE_SUPPORTED.contains(base)) {
            // Also try stripping trailing variation selector VS16 (\uFE0F)
            String strippedVs = base.replace("\uFE0F", "");
            if (!SKIN_TONE_SUPPORTED.contains(strippedVs)) {
                return new String[0];
            }
            base = strippedVs;
        }
        String cleanBase = base.replace("\uFE0F", "");
        String[] variants = new String[SKIN_TONE_MODIFIERS.length + 1];
        variants[0] = base;
        for (int i = 0; i < SKIN_TONE_MODIFIERS.length; i++) {
            variants[i + 1] = cleanBase + SKIN_TONE_MODIFIERS[i];
        }
        return variants;
    }

    public static String stripSkinTone(String emoji) {
        if (emoji == null) {
            return "";
        }
        String result = emoji;
        for (String mod : SKIN_TONE_MODIFIERS) {
            result = result.replace(mod, "");
        }
        return result;
    }

    public static List<String> search(String rawQuery) {
        List<String> results = new ArrayList<>();
        if (rawQuery == null || rawQuery.trim().isEmpty()) {
            return results;
        }
        String q = rawQuery.trim().toLowerCase(Locale.US);
        Set<String> seen = new LinkedHashSet<>();

        for (Map.Entry<String, String[]> entry : SEARCH_KEYWORDS.entrySet()) {
            if (entry.getKey().contains(q) || q.contains(entry.getKey())) {
                for (String item : entry.getValue()) {
                    seen.add(item);
                }
            }
        }
        for (Category cat : Category.values()) {
            if (cat == Category.RECENT) {
                continue;
            }
            if (cat.label.toLowerCase(Locale.US).contains(q)) {
                seen.addAll(Arrays.asList(getEmojisForCategory(cat)));
            } else {
                for (String item : getEmojisForCategory(cat)) {
                    if (item.toLowerCase(Locale.US).contains(q)) {
                        seen.add(item);
                    }
                }
            }
        }
        results.addAll(seen);
        return results;
    }

    public static int getTotalEmojiCount() {
        return SMILEYS.length + NATURE.length + CLEAN_FOOD.length + ACTIVITY.length
                + TRAVEL.length + OBJECTS.length + CLEAN_SYMBOLS.length + FLAGS.length;
    }
}
