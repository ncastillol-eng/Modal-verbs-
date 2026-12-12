package com.example

import com.example.model.ModalCurriculum
import com.example.model.lessonXp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ModalQuizTest {
    @Test fun completionBonusDoesNotInventCorrectAnswers() {
        assertEquals(20L, lessonXp(0))
        assertEquals(35L, lessonXp(1))
        assertEquals(80L, lessonXp(4))
    }

    @Test fun answerKeysMatchTheSpokenSentences() {
        for (unit in ModalCurriculum.units) {
            val positions = unit.challenges.map { item ->
                assertEquals(item.id, 1, item.options.count { it == item.correctOption })
                assertEquals(item.id, item.fullEnglish,
                    item.sentenceWithBlank.replace("____", item.correctOption))
                item.options.indexOf(item.correctOption)
            }
            assertTrue(unit.id, positions.distinct().size > 1)
        }
    }
}
