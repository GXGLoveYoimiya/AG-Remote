package com.local.agremote.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class UnderlineTagTest {
    @Test fun noTags() {
        assertEquals("abc" to emptyList<IntRange>(), stripUnderlineTags("abc"))
    }

    @Test fun singleTag() {
        val (t, r) = stripUnderlineTags("今月は <u>残業</u>しなければ")
        assertEquals("今月は 残業しなければ", t)
        assertEquals(listOf(4..5), r)
    }

    @Test fun multipleTags() {
        val (t, r) = stripUnderlineTags("わたしの <u>趣味</u>は <u>切手</u>を")
        assertEquals("わたしの 趣味は 切手を", t)
        assertEquals(listOf(5..6, 9..10), r)
    }

    @Test fun unclosedTagIsDropped() {
        val (t, r) = stripUnderlineTags("a<U>b")
        assertEquals("ab", t)
        assertEquals(emptyList<IntRange>(), r)
    }
}
