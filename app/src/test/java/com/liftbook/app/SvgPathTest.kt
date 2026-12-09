package com.liftbook.app

import com.liftbook.app.ui.components.normalizeSvgPath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SvgPathTest {
    @Test fun expandsPackedArcFlags() {
        // The exact path that crashed Android's PathParser.
        val crashed = "M438.7 444.36c-2.09-4.03-.13-6.83 3.63-8.81 10.22-5.36 16.79-11 24.23-18.07a1.71 1.71 0 012.89 1.12" +
            "c.33 4.74-.81 14.39-5.53 17.22-4.68 2.82-18.74 10.02-24.39 9.14q-.57-.09-.83-.6z"
        val n = normalizeSvgPath(crashed)
        assertTrue(n, n.contains("a 1.71 1.71 0 0 1 2.89 1.12 "))
        assertTrue(n, n.contains("c -2.09 -4.03 -.13 -6.83 3.63 -8.81"))
        assertEquals("M 1 2 a 1.87 1.86 59.6 0 1 -2.6 -.68 z", normalizeSvgPath("M1 2a1.87 1.86 59.6 01-2.6-.68z"))
    }

    @Test fun everyArcInTheBodyArtHasSevenArguments() {
        // Every path must tokenize into whole commands (arc = 7 numbers), or PathParser would fail.
        val all = com.liftbook.app.ui.components.ART_FRONT + com.liftbook.app.ui.components.ART_BACK
        val arity = mapOf('m' to 2, 'l' to 2, 'h' to 1, 'v' to 1, 'c' to 6, 's' to 4, 'q' to 4, 't' to 2, 'a' to 7, 'z' to 0)
        all.forEach { (slug, d) ->
            val tokens = normalizeSvgPath(d).split(' ')
            var cmd = ' '; var count = 0
            fun check() { val a = arity[cmd.lowercaseChar()] ?: return; if (a > 0) assertEquals("$slug: bad arity for $cmd in $d", 0, count % a) }
            tokens.forEach { t ->
                if (t.length == 1 && t[0].isLetter()) { check(); cmd = t[0]; count = 0 } else count++
            }
            check()
        }
    }
}
