package com.example

import com.example.domain.SilentPrompterNavigator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SilentPrompterNavigatorTest {

    @Test
    fun firstTapRevealsFirstPhrase_thenAdvancesPhraseByPhrase_thenCompletesAndRestarts() {
        val total = 3

        // Tap 1: waiting -> reveals phrase 0
        val step1 = SilentPrompterNavigator.onScreenTap(
            currentIndex = 0,
            revealed = false,
            completed = false,
            sentenceCount = total,
        )
        assertEquals(0, step1.index)
        assertTrue(step1.revealed)
        assertFalse(step1.completed)

        // Tap 2: phrase 0 -> phrase 1
        val step2 = SilentPrompterNavigator.onScreenTap(
            currentIndex = step1.index,
            revealed = step1.revealed,
            completed = step1.completed,
            sentenceCount = total,
        )
        assertEquals(1, step2.index)
        assertTrue(step2.revealed)
        assertFalse(step2.completed)

        // Tap 3: phrase 1 -> phrase 2 (last)
        val step3 = SilentPrompterNavigator.onScreenTap(
            currentIndex = step2.index,
            revealed = step2.revealed,
            completed = step2.completed,
            sentenceCount = total,
        )
        assertEquals(2, step3.index)
        assertTrue(step3.revealed)
        assertFalse(step3.completed)

        // Tap 4: last phrase -> completed
        val step4 = SilentPrompterNavigator.onScreenTap(
            currentIndex = step3.index,
            revealed = step3.revealed,
            completed = step3.completed,
            sentenceCount = total,
        )
        assertEquals(2, step4.index)
        assertTrue(step4.revealed)
        assertTrue(step4.completed)

        // Tap 5: completed -> restarts cleanly at phrase 0 revealed
        val step5 = SilentPrompterNavigator.onScreenTap(
            currentIndex = step4.index,
            revealed = step4.revealed,
            completed = step4.completed,
            sentenceCount = total,
        )
        assertEquals(0, step5.index)
        assertTrue(step5.revealed)
        assertFalse(step5.completed)
    }

    @Test
    fun previousAndResetBehavePredictably() {
        val prevFromCompleted = SilentPrompterNavigator.onPrevious(
            currentIndex = 2,
            revealed = true,
            completed = true,
            sentenceCount = 3,
        )
        assertEquals(2, prevFromCompleted.index)
        assertTrue(prevFromCompleted.revealed)
        assertFalse(prevFromCompleted.completed)

        val prevNormal = SilentPrompterNavigator.onPrevious(
            currentIndex = 2,
            revealed = true,
            completed = false,
            sentenceCount = 3,
        )
        assertEquals(1, prevNormal.index)
        assertTrue(prevNormal.revealed)
        assertFalse(prevNormal.completed)

        val reset = SilentPrompterNavigator.onReset()
        assertEquals(0, reset.index)
        assertFalse(reset.revealed)
        assertFalse(reset.completed)
    }

    @Test
    fun emptyScriptIsHandledSafely() {
        val step = SilentPrompterNavigator.onScreenTap(
            currentIndex = 0,
            revealed = false,
            completed = false,
            sentenceCount = 0,
        )
        assertEquals(0, step.index)
        assertFalse(step.revealed)
        assertFalse(step.completed)
    }
}
