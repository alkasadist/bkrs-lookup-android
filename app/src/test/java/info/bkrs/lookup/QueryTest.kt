package info.bkrs.lookup

import org.junit.Assert.*
import org.junit.Test

class QueryTest {
    @Test fun selectedWord() {
        assertEquals("学习", query("我学习中文", 3, 1))
        assertEquals("учиться", query(" учиться ", 2, 2))
    }

    @Test fun ocr() {
        assertEquals("學习𠀀", hanOnly("1. 學 习\nABC！𠀀"))
        assertEquals("", hanOnly("hello 123"))
    }

    @Test fun lengthCountsCodePoints() {
        assertFalse("𠀀".repeat(50).tooLong())
        assertTrue("𠀀".repeat(51).tooLong())
    }
}
