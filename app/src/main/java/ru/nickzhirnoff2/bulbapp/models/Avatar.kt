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

/** The chosen avatar: an icon plus a backdrop color. */
data class Avatar(
    val icon: AvatarIcon,
    val color: AvatarColor,
) {
    companion object {
        val DEFAULT = Avatar(icon = AvatarIcon.ALIEN, color = AvatarColor.LILAC)
    }
}
