package com.example.in_keyboardtranslation.ime

data class EmojiEntry(
    val char: String,
    val keywords: String
)

data class EmojiCategory(
    val id: String,
    val icon: String,
    val label: String,
    val emojis: List<EmojiEntry>
)

object EmojiCatalog {
    val defaultRecents = listOf(
        "😂", "❤️", "👍", "🙏", "😭", "🔥", "✨", "😊",
        "🥰", "😍", "🤣", "👌", "🎉", "💯", "😅", "🤔"
    )

    private fun e(char: String, keywords: String = "") = EmojiEntry(char, keywords)

    val categories: List<EmojiCategory> = listOf(
        EmojiCategory(
            id = "smileys",
            icon = "😀",
            label = "Smileys & People",
            emojis = listOf(
                e("😀", "grin happy smile"), e("😃", "happy smile"), e("😄", "laugh happy"),
                e("😁", "grin"), e("😆", "laugh haha"), e("😅", "sweat laugh"),
                e("🤣", "rofl laugh"), e("😂", "joy cry laugh"), e("🙂", "smile"),
                e("🙃", "upside down"), e("😉", "wink"), e("😊", "blush smile"),
                e("😇", "angel"), e("🥰", "love hearts"), e("😍", "heart eyes love"),
                e("🤩", "star struck"), e("😘", "kiss love"), e("😗", "kiss"),
                e("😚", "kiss"), e("😙", "kiss"), e("😋", "yum food"),
                e("😛", "tongue"), e("😜", "wink tongue"), e("🤪", "crazy"),
                e("😝", "tongue"), e("🤑", "money rich"), e("🤗", "hug"),
                e("🤭", "oops"), e("🤫", "shh quiet"), e("🤔", "think hmm"),
                e("🤐", "zip quiet"), e("🤨", "skeptical"), e("😐", "neutral"),
                e("😑", "expressionless"), e("😶", "silent"), e("😏", "smirk"),
                e("😒", "unamused"), e("🙄", "eye roll"), e("😬", "grimace"),
                e("😌", "relieved"), e("😔", "sad"), e("😪", "sleepy"),
                e("🤤", "drool"), e("😴", "sleep"), e("😷", "mask sick"),
                e("🤒", "fever sick"), e("🤕", "hurt"), e("🤢", "sick"),
                e("🤮", "vomit"), e("🤧", "sneeze"), e("🥵", "hot"),
                e("🥶", "cold freeze"), e("🥴", "woozy"), e("😵", "dizzy"),
                e("🤯", "mind blown"), e("🤠", "cowboy"), e("🥳", "party celebrate"),
                e("😎", "cool sunglasses"), e("🤓", "nerd"), e("🧐", "monocle"),
                e("😕", "confused"), e("😟", "worried"), e("🙁", "sad"),
                e("😮", "wow"), e("😯", "surprised"), e("😲", "shocked"),
                e("😳", "blush embarrassed"), e("🥺", "plead cute"), e("😢", "cry sad"),
                e("😭", "sob cry sad"), e("😱", "scream scared"), e("😤", "mad huff"),
                e("😡", "angry mad"), e("😠", "angry"), e("🤬", "swear angry"),
                e("👍", "thumbs up yes good"), e("👎", "thumbs down no bad"), e("👏", "clap bravo"),
                e("🙌", "celebrate hands"), e("🤝", "handshake deal"), e("🙏", "please pray thanks"),
                e("✌️", "peace victory"), e("🤞", "luck"), e("👌", "ok good"),
                e("🤌", "pinch"), e("👋", "wave hello bye"), e("💪", "strong muscle"),
                e("🫶", "heart hands love"), e("❤️", "red heart love"), e("💔", "broken heart"),
                e("💕", "hearts love"), e("💖", "sparkle heart"), e("🔥", "fire hot lit"),
                e("✨", "sparkles"), e("💯", "100 percent"), e("💀", "skull dead")
            )
        ),
        EmojiCategory(
            id = "animals",
            icon = "🐻",
            label = "Animals & Nature",
            emojis = listOf(
                e("🐶", "dog puppy"), e("🐱", "cat kitty"), e("🐭", "mouse"),
                e("🐹", "hamster"), e("🐰", "rabbit bunny"), e("🦊", "fox"),
                e("🐻", "bear"), e("🐼", "panda"), e("🐨", "koala"),
                e("🐯", "tiger"), e("🦁", "lion"), e("🐮", "cow"),
                e("🐷", "pig"), e("🐸", "frog"), e("🐵", "monkey"),
                e("🙈", "monkey see"), e("🙉", "monkey hear"), e("🙊", "monkey speak"),
                e("🐔", "chicken"), e("🐧", "penguin"), e("🐦", "bird"),
                e("🐤", "chick"), e("🦆", "duck"), e("🦅", "eagle"),
                e("🦉", "owl"), e("🦋", "butterfly"), e("🐝", "bee"),
                e("🐢", "turtle"), e("🐍", "snake"), e("🐙", "octopus"),
                e("🐬", "dolphin"), e("🐳", "whale"), e("🦈", "shark"),
                e("🌸", "cherry blossom flower"), e("🌹", "rose flower"), e("🌻", "sunflower"),
                e("🌲", "tree"), e("🌴", "palm tree"), e("🍀", "clover luck"),
                e("☀️", "sun sunny"), e("🌙", "moon night"), e("⭐", "star"),
                e("🌈", "rainbow"), e("☔", "rain umbrella"), e("❄️", "snow cold")
            )
        ),
        EmojiCategory(
            id = "food",
            icon = "🍔",
            label = "Food & Drink",
            emojis = listOf(
                e("🍜", "noodles ramen"), e("🍲", "hotpot soup"), e("🍛", "curry rice"),
                e("🍣", "sushi"), e("🍱", "bento"), e("🥟", "dumpling"),
                e("🍤", "shrimp"), e("🍙", "rice ball"), e("🍚", "rice"),
                e("🥡", "takeout"), e("🥢", "chopsticks"), e("🍔", "burger"),
                e("🍟", "fries"), e("🍕", "pizza"), e("🌭", "hotdog"),
                e("🥪", "sandwich"), e("🌮", "taco"), e("🌯", "burrito"),
                e("🥚", "egg"), e("🍳", "cooking egg"), e("🥘", "pan food"),
                e("🥗", "salad"), e("🍿", "popcorn"), e("🍝", "pasta"),
                e("🍞", "bread"), e("🥐", "croissant"), e("🥞", "pancakes"),
                e("🍖", "meat"), e("🍗", "chicken"), e("🥩", "steak"),
                e("🍎", "apple"), e("🍊", "orange"), e("🍋", "lemon"),
                e("🍌", "banana"), e("🍉", "watermelon"), e("🍇", "grapes"),
                e("🍓", "strawberry"), e("🍒", "cherry"), e("🥭", "mango"),
                e("🍍", "pineapple"), e("🥑", "avocado"), e("☕", "coffee"),
                e("🍵", "tea"), e("🧋", "boba bubble tea"), e("🥤", "drink soda"),
                e("🍺", "beer"), e("🍻", "cheers beer"), e("🍷", "wine"),
                e("🍰", "cake"), e("🎂", "birthday cake"), e("🍫", "chocolate"),
                e("🍦", "ice cream"), e("🍩", "donut"), e("🍪", "cookie")
            )
        ),
        EmojiCategory(
            id = "activities",
            icon = "⚽",
            label = "Activities",
            emojis = listOf(
                e("⚽", "soccer football"), e("🏀", "basketball"), e("🏈", "football"),
                e("⚾", "baseball"), e("🎾", "tennis"), e("🏐", "volleyball"),
                e("🏓", "ping pong"), e("🏸", "badminton"), e("🥊", "boxing"),
                e("🎮", "game controller"), e("🕹️", "joystick"), e("🎲", "dice"),
                e("🎯", "target bullseye"), e("🎳", "bowling"), e("🎵", "music note"),
                e("🎶", "music"), e("🎤", "mic sing"), e("🎧", "headphones"),
                e("🎸", "guitar"), e("🎹", "piano"), e("🎬", "movie"),
                e("🎨", "art paint"), e("🏆", "trophy win"), e("🥇", "gold medal"),
                e("🎉", "party"), e("🎊", "confetti"), e("🎁", "gift present")
            )
        ),
        EmojiCategory(
            id = "travel",
            icon = "🚗",
            label = "Travel & Places",
            emojis = listOf(
                e("🚗", "car"), e("🚕", "taxi"), e("🚙", "suv"),
                e("🚌", "bus"), e("🚓", "police"), e("🚑", "ambulance"),
                e("🚚", "truck delivery"), e("🛵", "scooter delivery"), e("🚲", "bike"),
                e("🚆", "train"), e("🚇", "metro subway"), e("✈️", "plane flight"),
                e("🚀", "rocket"), e("⛵", "boat"), e("🏠", "home house"),
                e("🏢", "office building"), e("🏥", "hospital"), e("🏨", "hotel"),
                e("🏪", "store shop"), e("🏫", "school"), e("🌆", "city"),
                e("🗺️", "map"), e("🧭", "compass"), e("📍", "pin location")
            )
        ),
        EmojiCategory(
            id = "objects",
            icon = "💡",
            label = "Objects & Symbols",
            emojis = listOf(
                e("📱", "phone mobile"), e("💻", "laptop"), e("⌨️", "keyboard"),
                e("📷", "camera"), e("📺", "tv"), e("⏰", "alarm clock"),
                e("🔋", "battery"), e("💡", "idea bulb"), e("💸", "money"),
                e("💵", "cash dollar"), e("💳", "card pay"), e("💎", "gem diamond"),
                e("🔧", "wrench"), e("🔒", "lock"), e("🔑", "key"),
                e("📦", "package box"), e("📝", "note write"), e("📅", "calendar"),
                e("🔍", "search"), e("🛍️", "shopping bag"), e("🛒", "shopping cart"),
                e("✅", "check yes done"), e("❌", "cross no cancel"), e("⚠️", "warning"),
                e("❓", "question"), e("❗", "exclamation"), e("💬", "chat bubble"),
                e("🔔", "bell notify"), e("🌐", "globe web"), e("➡️", "arrow right")
            )
        )
    )

    private val allEntries: List<EmojiEntry> by lazy {
        categories.flatMap { it.emojis }
    }

    @Suppress("unused")
    fun search(query: String): List<String> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return emptyList()
        return allEntries
            .filter { it.keywords.contains(q) || it.char.contains(q) }
            .map { it.char }
            .distinct()
    }
}
