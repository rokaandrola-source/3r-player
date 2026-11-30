package com.mohamedgamil.r3player

import com.mohamedgamil.r3player.domain.LrcParser
import org.junit.Assert.assertEquals
import org.junit.Test

// 3R Player - Copyright (c) 2026 Mohamed Gamil. All Rights Reserved.
class LrcParserTest {
    @Test fun parsesTimesAndText() {
        val l = LrcParser.parse("[ti:x]\n[00:01.50] Hello\n[01:02.3]World\nnot a line")
        assertEquals(2, l.size)
        assertEquals(1500L, l[0].timeMs); assertEquals("Hello", l[0].text)
        assertEquals(62_300L, l[1].timeMs)
    }
    @Test fun multipleTagsOnOneLineAreSorted() {
        val l = LrcParser.parse("[00:10.00][00:05.00]Chorus")
        assertEquals(listOf(5000L, 10_000L), l.map { it.timeMs })
        assertEquals("Chorus", l[0].text)
    }
    @Test fun activeIndexTracksPosition() {
        val l = LrcParser.parse("[00:01.00]a\n[00:05.00]b")
        assertEquals(-1, LrcParser.activeIndex(l, 500)); assertEquals(0, LrcParser.activeIndex(l, 1000)); assertEquals(1, LrcParser.activeIndex(l, 99_000))
    }
    @Test fun garbageDoesNotCrash() = assertEquals(0, LrcParser.parse("\u0000\u0001 [xx:yy] ###").size)
}
