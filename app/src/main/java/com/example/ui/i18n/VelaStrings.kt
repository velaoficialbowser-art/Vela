package com.example.ui.i18n

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import com.example.data.PermissionDecision
import com.example.data.SearchEngine
import com.example.ui.theme.AccentColorVariant

enum class AppLanguage(val tag: String, val nativeName: String) {
    PT_BR("pt-BR", "Português (Brasil)"),
    EN_US("en-US", "English (US)");

    companion object {
        fun fromTag(tag: String?): AppLanguage =
            if (tag != null && tag.startsWith("en", ignoreCase = true)) EN_US else PT_BR
    }
}

object VelaLang {
    @Volatile
    var currentTag: String = AppLanguage.PT_BR.tag

    val isEnglish: Boolean
        get() = currentTag.startsWith("en", ignoreCase = true)

    fun tr(pt: String, en: String): String = if (isEnglish) en else pt

    fun isEnglishTag(tag: String): Boolean = tag.startsWith("en", ignoreCase = true)
}

val LocalVelaLanguage = staticCompositionLocalOf { AppLanguage.PT_BR.tag }

@Composable
@ReadOnlyComposable
fun tr(pt: String, en: String): String {
    val tag = LocalVelaLanguage.current
    return if (VelaLang.isEnglishTag(tag)) en else pt
}

@Composable
@ReadOnlyComposable
fun isEnglishUi(): Boolean = VelaLang.isEnglishTag(LocalVelaLanguage.current)

fun AccentColorVariant.localizedName(tag: String = VelaLang.currentTag): String {
    val en = VelaLang.isEnglishTag(tag)
    return when (this) {
        AccentColorVariant.ROSE -> if (en) "Rose" else "Rosa"
        AccentColorVariant.LAVENDER -> if (en) "Lavender" else "Lavanda"
        AccentColorVariant.CORAL -> "Coral"
        AccentColorVariant.SAGE -> if (en) "Sage" else "Sálvia"
        AccentColorVariant.GRAPHITE -> if (en) "Graphite" else "Grafite"
    }
}

@Composable
@ReadOnlyComposable
fun AccentColorVariant.localizedName(): String = localizedName(LocalVelaLanguage.current)

fun SearchEngine.localizedDescription(tag: String = VelaLang.currentTag): String {
    val en = VelaLang.isEnglishTag(tag)
    return when (this) {
        SearchEngine.DUCKDUCKGO -> if (en) "Private search with no tracking" else "Busca privada sem rastreamento"
        SearchEngine.GOOGLE -> if (en) "Fast and comprehensive results" else "Resultados rápidos e abrangentes"
        SearchEngine.STARTPAGE -> if (en) "Google results with anonymity" else "Resultados do Google com anonimato"
        SearchEngine.ECOSIA -> if (en) "Plant trees with every search" else "Plante árvores a cada pesquisa"
    }
}

@Composable
@ReadOnlyComposable
fun SearchEngine.localizedDescription(): String = localizedDescription(LocalVelaLanguage.current)

fun PermissionDecision.localizedLabel(tag: String = VelaLang.currentTag): String {
    val en = VelaLang.isEnglishTag(tag)
    return when (this) {
        PermissionDecision.ASK -> if (en) "Always ask" else "Perguntar sempre"
        PermissionDecision.ALLOW -> if (en) "Allowed" else "Permitida"
        PermissionDecision.BLOCK -> if (en) "Blocked" else "Bloqueada"
    }
}

@Composable
@ReadOnlyComposable
fun PermissionDecision.localizedLabel(): String = localizedLabel(LocalVelaLanguage.current)
