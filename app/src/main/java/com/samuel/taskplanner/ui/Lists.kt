package com.samuel.taskplanner.ui

import com.samuel.taskplanner.R

val CATEGORY_COLORS: List<Long> = listOf(
    0xFF2962FF, 0xFF7C4DFF, 0xFF00ACC1, 0xFF43A047,
    0xFFFB8C00, 0xFFE53935, 0xFFD81B60, 0xFF6D4C41
)

// Emoji picker content: group title, then the emojis of that group.
val EMOJI_GROUPS: List<Pair<Int, List<String>>> = listOf(
    R.string.emoji_group_work to listOf("💼", "💻", "🖥️", "⌨️", "🖨️", "📞", "📱", "✉️", "📧", "📅", "🗓️", "📊", "📈", "📋", "📝", "📎", "📌", "🧾", "🏦", "🤝", "🎯", "⏰", "📡", "🔌", "🔋", "💡", "🖱️", "📷", "🎧"),
    R.string.emoji_group_home to listOf("🏠", "🧹", "🧺", "🛏️", "🚿", "🧼", "🌱", "🔧", "🔨", "🛠️", "🚪", "🛋️", "🍳", "🗑️", "📺", "🐶", "🐱", "🚰"),
    R.string.emoji_group_study to listOf("📚", "📖", "🎓", "✏️", "🖊️", "📐", "🔬", "🧪", "🧮", "🌍", "🎒", "🗒️", "🧠", "🏫"),
    R.string.emoji_group_health to listOf("💊", "🩺", "💪", "🏃", "🚴", "🧘", "🏋️", "🥗", "🍎", "💧", "😴", "🦷", "🧴", "❤️", "🩹", "🏊", "⚽"),
    R.string.emoji_group_shopping to listOf("🛒", "🛍️", "🎁", "💰", "💳", "💵", "🏷️", "📦", "👕", "👟", "💄"),
    R.string.emoji_group_travel to listOf("✈️", "🚗", "🚌", "🚆", "🚲", "⛽", "🗺️", "🧳", "🏖️", "🏨", "⛺", "🚕", "🛳️"),
    R.string.emoji_group_fun to listOf("🎉", "🎂", "🎮", "🎬", "🎵", "🎤", "🎨", "🏀", "🎲", "🎭", "🍿", "🎈", "🎊"),
    R.string.emoji_group_food to listOf("☕", "🍕", "🍔", "🍽️", "🥤", "🍰", "🍌", "🥖", "🍗", "🍚", "🍜", "🍫"),
    R.string.emoji_group_other to listOf("⭐", "🔥", "✅", "❗", "❓", "🔔", "🕌", "🙏", "🌟", "🔒", "🔑", "🌙", "☀️", "🌧️")
)
