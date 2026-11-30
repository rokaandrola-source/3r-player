package com.mohamedgamil.r3player

import com.mohamedgamil.r3player.audio.FocusAction
import com.mohamedgamil.r3player.audio.FocusConfig
import com.mohamedgamil.r3player.audio.FocusLoss
import com.mohamedgamil.r3player.audio.FocusMode
import com.mohamedgamil.r3player.audio.FocusPolicy
import org.junit.Assert.assertEquals
import org.junit.Test

// 3R Player - Copyright (c) 2026 Mohamed Gamil. All Rights Reserved.
class FocusPolicyTest {
    private fun cfg(mode: FocusMode = FocusMode.SMART, call: Boolean = true, duck: Boolean = true) = FocusConfig(mode, call, duck)

    @Test fun callPausesWhenEnabled() = assertEquals(FocusAction.PAUSE_RESUMABLE, FocusPolicy.decide(FocusLoss.TRANSIENT, true, cfg()))
    @Test fun callDucksWhenPauseOnCallDisabled() = assertEquals(FocusAction.DUCK, FocusPolicy.decide(FocusLoss.TRANSIENT, true, cfg(call = false)))
    @Test fun voiceMessageDucks() = assertEquals(FocusAction.DUCK, FocusPolicy.decide(FocusLoss.TRANSIENT_CAN_DUCK, false, cfg()))
    @Test fun duckDisabledPauses() = assertEquals(FocusAction.PAUSE_RESUMABLE, FocusPolicy.decide(FocusLoss.TRANSIENT_CAN_DUCK, false, cfg(duck = false)))
    @Test fun permanentLossPausesForGood() = assertEquals(FocusAction.PAUSE_FOR_GOOD, FocusPolicy.decide(FocusLoss.PERMANENT, false, cfg()))
    @Test fun ignoreModeDoesNothing() = assertEquals(FocusAction.NONE, FocusPolicy.decide(FocusLoss.PERMANENT, true, cfg(FocusMode.IGNORE)))
    @Test fun alwaysPauseAndAlwaysDuck() {
        assertEquals(FocusAction.PAUSE_RESUMABLE, FocusPolicy.decide(FocusLoss.TRANSIENT_CAN_DUCK, false, cfg(FocusMode.ALWAYS_PAUSE)))
        assertEquals(FocusAction.DUCK, FocusPolicy.decide(FocusLoss.TRANSIENT, false, cfg(FocusMode.ALWAYS_DUCK)))
    }
    @Test fun duckLevelIsClamped() { assertEquals(0.3f, FocusPolicy.duckLevel(30), 0.0001f); assertEquals(1f, FocusPolicy.duckLevel(500), 0f); assertEquals(0f, FocusPolicy.duckLevel(-4), 0f) }
    @Test fun modeParsing() { assertEquals(FocusMode.IGNORE, FocusMode.from("ignore")); assertEquals(FocusMode.SMART, FocusMode.from("whatever")) }
}
