package com.example.articledownloader.ui.theme

import androidx.compose.ui.graphics.Color

// 主题色定义（更自然的配色方案）
object ThemeColors {
    // 蓝色主题
    val Blue = Color(0xFF1E88E5)
    val BlueLight = Color(0xFF64B5F6)
    val BlueDark = Color(0xFF1565C0)
    
    // 绿色主题
    val Green = Color(0xFF43A047)
    val GreenLight = Color(0xFF66BB6A)
    val GreenDark = Color(0xFF2E7D32)
    
    // 紫色主题
    val Purple = Color(0xFF8E24AA)
    val PurpleLight = Color(0xFFAB47BC)
    val PurpleDark = Color(0xFF6A1B9A)
    
    // 橙色主题
    val Orange = Color(0xFFFF9800)
    val OrangeLight = Color(0xFFFFB74D)
    val OrangeDark = Color(0xFFF57C00)
    
    // 红色主题
    val Red = Color(0xFFEF5350)
    val RedLight = Color(0xFFE57373)
    val RedDark = Color(0xFFD32F2F)
    
    // 青色主题
    val Teal = Color(0xFF26A69A)
    val TealLight = Color(0xFF4DB6AC)
    val TealDark = Color(0xFF00897B)
    
    // 粉色主题
    val Pink = Color(0xFFEC407A)
    val PinkLight = Color(0xFFF06292)
    val PinkDark = Color(0xFFC2185B)
    
    // 琥珀色主题
    val Amber = Color(0xFFFFCA28)
    val AmberLight = Color(0xFFFFD54F)
    val AmberDark = Color(0xFFFFB300)
}

// 主题枚举
enum class AppTheme(
    val themeName: String,
    val primary: Color,
    val primaryLight: Color,
    val primaryDark: Color
) {
    BLUE("蓝色", ThemeColors.Blue, ThemeColors.BlueLight, ThemeColors.BlueDark),
    GREEN("绿色", ThemeColors.Green, ThemeColors.GreenLight, ThemeColors.GreenDark),
    PURPLE("紫色", ThemeColors.Purple, ThemeColors.PurpleLight, ThemeColors.PurpleDark),
    ORANGE("橙色", ThemeColors.Orange, ThemeColors.OrangeLight, ThemeColors.OrangeDark),
    RED("红色", ThemeColors.Red, ThemeColors.RedLight, ThemeColors.RedDark),
    TEAL("青色", ThemeColors.Teal, ThemeColors.TealLight, ThemeColors.TealDark),
    PINK("粉色", ThemeColors.Pink, ThemeColors.PinkLight, ThemeColors.PinkDark),
    AMBER("琥珀", ThemeColors.Amber, ThemeColors.AmberLight, ThemeColors.AmberDark);
    
    companion object {
        fun fromName(name: String): AppTheme = values().find { it.name == name } ?: BLUE
    }
}

// 旧的颜色定义（向后兼容）
val Purple80 = Color(0xFFD0BCFF)
val PurpleGrey80 = Color(0xFFCCC2DC)
val Pink80 = Color(0xFFEFB8C8)

val Purple40 = Color(0xFF6650a4)
val PurpleGrey40 = Color(0xFF625b71)
val Pink40 = Color(0xFF7D5260)
