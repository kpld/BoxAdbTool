package com.box.adbtool.data

object LogFilter {

    fun filter(logs: List<String>, query: String): List<String> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return logs
        return logs.filter { it.contains(trimmed, ignoreCase = true) }
    }

    fun appendWithLimit(
        current: List<String>,
        newLines: List<String>,
        maxLines: Int
    ): List<String> {
        if (maxLines <= 0) return emptyList()
        if (newLines.isEmpty()) return current.takeLast(maxLines)
        val total = current.size + newLines.size
        if (total <= maxLines) {
            return current + newLines
        }
        val dropCount = total - maxLines
        return if (dropCount >= current.size) {
            newLines.takeLast(maxLines)
        } else {
            current.subList(dropCount, current.size) + newLines
        }
    }
}
