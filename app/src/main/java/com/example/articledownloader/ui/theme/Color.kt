package com.example.articledownloader.ui.theme

import androidx.compose.ui.graphics.Color

// 主题色定义
object ThemeColors {
    // 蓝色主题（默认）
    val Blue = Color(0xFF2196F3)
    val BlueLight = Color(0xFFBBDEFB)
    val BlueDark = Color(0xFF1976D2)
    
    // 绿色主题
    val Green = Color(0xFF4CAF50)
    val GreenLight = Color(0xFFC8E6C9)
    val GreenDark = Color(0xFF388E3C)
    
    // 紫色主题
    val Purple = Color(0xFF9C27B0)
    val PurpleLight = Color(0xFFE1BEE7)
    val PurpleDark = Color(0xFF7B1FA2)
    
    // 橙色主题
    val Orange = Color(0xFFFF9800)
    val OrangeLight = Color(0xFFFFE0B2)
    val OrangeDark = Color(0xFFF57C00)
    
    // 红色主题
    val Red = Color(0xFFF44336)
    val RedLight = Color(0xFFFFCDD2)
    val RedDark = Color(0xFFD32F2F)
    
    // 青色主题
    val Teal = Color(0xFF009688)
    val TealLight = Color(0xFFB2DFDB)
    val TealDark = Color(0xFF00796B)
    
    // 粉色主题
    val Pink = Color(0xFFE91E63)
    val PinkLight = Color(0xFFF8BBD0)
    val PinkDark = Color(0xFFC2185B)
    
    // 琥珀色主题
    val Amber = Color(0xFFFFC107)
    val AmberLight = Color(0xFFFFECB3)
    val AmberDark = Color(0xFFFFA000)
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
