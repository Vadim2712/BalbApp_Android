package ru.nickzhirnoff2.bulbapp.models

/** Avatar icon set from the picker mockup. Declaration order = ribbon order. */
enum class AvatarIcon {
    WALKER,
    SURFBOARD,
    ALIEN,
    TEDDY,
    DAISY,
    MUSHROOM,
    MANEKI,
}

/** Avatar backdrop palette from the picker mockup. */
enum class AvatarColor(val hex: Long) {
    KHAKI(0xFFC2B280),
    LILAC(0xFFCAA2FF),
    PERIWINKLE(0xFF8B9CFF),
    GREEN(0xFF8ACE87),
    PURPLE(0xFF9E4DD4),
}

/**
 * The chosen avatar: an icon plus a backdrop color. The backend stores a
 * single [Avatar.index] (1-based); the mapping below flattens the icon×color
 * grid into that number, so the app and the web render the same picture for
 * the same index.
 */
data class Avatar(
    val icon: AvatarIcon,
    val color: AvatarColor,
) {
    /** 1-based position in the flattened icon×color grid. */
    val index: Int
        get() = icon.ordinal + AvatarIcon.entries.size * color.ordinal + 1

    companion object {
        val DEFAULT = Avatar(icon = AvatarIcon.ALIEN, color = AvatarColor.LILAC)

        /** Inverse of [Avatar.index]; anything out of the grid rounds to DEFAULT. */
        fun fromIndex(index: Int): Avatar {
            if (index < 1) return DEFAULT
            val icons = AvatarIcon.entries.size
            val colors = AvatarColor.entries.size
            val zero = index - 1
            if (zero >= icons * colors) return DEFAULT
            val icon = AvatarIcon.entries[zero % icons]
            val color = AvatarColor.entries[zero / icons]
            return Avatar(icon = icon, color = color)
        }
    }
}
