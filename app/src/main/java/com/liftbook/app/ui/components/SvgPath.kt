package com.liftbook.app.ui.components

/**
 * Rewrites SVG path data so Android's PathParser can read it.
 *
 * Minified SVG writes arc flags without separators, e.g. `a1.71 1.71 0 012.89 1.12`
 * (large-arc = 0, sweep = 1, x = 2.89). PathParser reads `012.89` as one number and crashes,
 * so this tokenizer emits every number — and each single-character arc flag — space-separated.
 */
fun normalizeSvgPath(d: String): String {
    val out = StringBuilder(d.length + d.length / 4)
    var i = 0
    var cmd = ' '
    var arg = 0
    while (i < d.length) {
        val c = d[i]
        when {
            c.isLetter() && c != 'e' && c != 'E' -> {
                cmd = c; arg = 0
                out.append(c).append(' ')
                i++
            }
            c == ',' || c.isWhitespace() -> i++
            (cmd == 'a' || cmd == 'A') && (arg % 7 == 3 || arg % 7 == 4) && (c == '0' || c == '1') -> {
                // large-arc / sweep flag: always exactly one character
                out.append(c).append(' ')
                i++; arg++
            }
            else -> {
                val start = i
                if (d[i] == '-' || d[i] == '+') i++
                var dot = false
                var exp = false
                while (i < d.length) {
                    val ch = d[i]
                    when {
                        ch.isDigit() -> i++
                        ch == '.' && !dot && !exp -> { dot = true; i++ }
                        (ch == 'e' || ch == 'E') && !exp -> {
                            exp = true; i++
                            if (i < d.length && (d[i] == '-' || d[i] == '+')) i++
                        }
                        else -> break
                    }
                }
                if (i == start) { i++; continue } // stray character: skip it
                out.append(d, start, i).append(' ')
                arg++
            }
        }
    }
    return out.toString().trimEnd()
}
