package com.heroicwarg.launcher

/**
 * A favorite shown on the right-edge dock. [packages] lists the package names
 * to try in order; [labelHint] is a fallback matched against app names.
 */
data class Favorite(val tag: String, val packages: List<String>, val labelHint: String)

val FAVORITES = listOf(
    Favorite("CL", listOf("com.anthropic.claude"), "claude"),
    Favorite("GM", listOf("com.google.android.apps.bard"), "gemini"),
    Favorite("IG", listOf("com.instagram.android"), "instagram"),
    Favorite("IS", listOf("com.camerasideas.instashot"), "inshot"),
    Favorite("DU", listOf("com.duolingo", "com.google.android.apps.tachyon"), "duo"),
    Favorite("WA", listOf("com.whatsapp", "com.whatsapp.w4b"), "whatsapp"),
    Favorite("WL", listOf("com.google.android.apps.walletnfcrel"), "wallet"),
    Favorite("GP", listOf("com.google.android.apps.nbu.paisa.user"), "gpay"),
)

/** Finds the installed app for a favorite, or null if it isn't installed. */
fun resolveFavorite(fav: Favorite, apps: List<AppEntry>): AppEntry? =
    fav.packages.firstNotNullOfOrNull { pkg -> apps.firstOrNull { it.packageName == pkg } }
        ?: apps.firstOrNull { it.label.contains(fav.labelHint, ignoreCase = true) }
