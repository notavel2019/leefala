package com.example.domain

/**
 * Pure state machine for the silent (audio-off) tap-to-advance teleprompter flow:
 * 1. Initially waiting (revealed = false) -> tap reveals phrase 0.
 * 2. Showing phrase i (< lastIndex) -> tap advances to phrase i + 1.
 * 3. Showing last phrase -> tap marks completed (user finished speaking the last phrase).
 * 4. Completed -> tap restarts at phrase 0 (revealed = true).
 */
data class SilentPrompterStep(
    val index: Int,
    val revealed: Boolean,
    val completed: Boolean,
)

object SilentPrompterNavigator {

    fun onScreenTap(
        currentIndex: Int,
        revealed: Boolean,
        completed: Boolean,
        sentenceCount: Int,
    ): SilentPrompterStep {
        if (sentenceCount <= 0) {
            return SilentPrompterStep(index = 0, revealed = false, completed = false)
        }
        val safeIdx = currentIndex.coerceIn(0, sentenceCount - 1)
        return when {
            !revealed -> SilentPrompterStep(index = safeIdx, revealed = true, completed = false)
            completed -> SilentPrompterStep(index = 0, revealed = true, completed = false)
            safeIdx < sentenceCount - 1 -> SilentPrompterStep(
                index = safeIdx + 1,
                revealed = true,
                completed = false,
            )
            else -> SilentPrompterStep(index = safeIdx, revealed = true, completed = true)
        }
    }

    fun onPrevious(
        currentIndex: Int,
        revealed: Boolean,
        completed: Boolean,
        sentenceCount: Int,
    ): SilentPrompterStep {
        if (sentenceCount <= 0) {
            return SilentPrompterStep(index = 0, revealed = false, completed = false)
        }
        val safeIdx = currentIndex.coerceIn(0, sentenceCount - 1)
        return when {
            completed -> SilentPrompterStep(index = safeIdx, revealed = true, completed = false)
            !revealed -> SilentPrompterStep(index = safeIdx, revealed = true, completed = false)
            else -> SilentPrompterStep(
                index = (safeIdx - 1).coerceAtLeast(0),
                revealed = true,
                completed = false,
            )
        }
    }

    fun onReset(): SilentPrompterStep = SilentPrompterStep(
        index = 0,
        revealed = false,
        completed = false,
    )
}
