package com.example.articledownloader.ui

/** 中间省略号：超长时保留开头和结尾，中间用 … 代替。 */
fun String.middleEllipsis(maxLength: Int = 24): String {
    if (length <= maxLength) return this
    val head = (maxLength - 1) / 2
    val tail = maxLength - 1 - head
    return take(head) + "…" + takeLast(tail)
}
