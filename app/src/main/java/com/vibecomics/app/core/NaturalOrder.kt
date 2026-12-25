package com.vibecomics.app.core

/**
 * Natural ("human") ordering: "page2" comes before "page10", and numeric runs are
 * compared by value, so archive pages always land in reading order.
 */
object NaturalOrder : Comparator<String> {
    override fun compare(a: String?, b: String?): Int {
        if (a === b) return 0
        if (a == null) return -1
        if (b == null) return 1
        var i = 0
        var j = 0
        while (i < a.length && j < b.length) {
            val ca = a[i]
            val cb = b[j]
            if (ca.isDigit() && cb.isDigit()) {
                val si = i
                while (i < a.length && a[i].isDigit()) i++
                val sj = j
                while (j < b.length && b[j].isDigit()) j++
                val na = a.substring(si, i).trimStart('0')
                val nb = b.substring(sj, j).trimStart('0')
                if (na.length != nb.length) return na.length - nb.length
                val cmp = na.compareTo(nb)
                if (cmp != 0) return cmp
            } else {
                val la = ca.lowercaseChar()
                val lb = cb.lowercaseChar()
                if (la != lb) return la.compareTo(lb)
                i++
                j++
            }
        }
        val ra = a.length - i
        val rb = b.length - j
        if (ra != rb) return ra - rb
        val exact = a.compareTo(b)
        return if (exact != 0) exact else a.length - b.length
    }
}

/** Entries that must never show up as comic pages. */
fun isJunkEntry(name: String): Boolean {
    val normalized = name.replace('\\', '/')
    if (normalized.startsWith("__MACOSX/") || normalized.contains("/__MACOSX/")) return true
    val file = normalized.substringAfterLast('/')
    if (file.startsWith("._") || file.startsWith(".")) return true
    return false
}
