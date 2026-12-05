package com.br.persistentcalculator.feature.calculator.domain.editor

import com.br.persistentcalculator.core.expression.model.GroupingKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GroupingMatcherTest {
    @Test
    fun `given nested parentheses when the outer closing is matched then it points to the outer opening`() {
        assertEquals(0, GroupingMatcher.matchingOpen("((1+2)×3)", closeIndex = 8))
        assertEquals(1, GroupingMatcher.matchingOpen("((1+2)×3)", closeIndex = 5))
    }

    @Test
    fun `given mixed groupings when each closing is matched then each finds its own kind`() {
        val expression = "{2×[3+(1+1)]}"

        assertEquals(6, GroupingMatcher.matchingOpen(expression, closeIndex = 10))
        assertEquals(3, GroupingMatcher.matchingOpen(expression, closeIndex = 11))
        assertEquals(0, GroupingMatcher.matchingOpen(expression, closeIndex = 12))
    }

    @Test
    fun `given function opening when its closing is matched then it points to the parenthesis after the name`() {
        assertEquals(5, GroupingMatcher.matchingOpen("2+sin(30)", closeIndex = 8))
    }

    @Test
    fun `given closing of another kind or without opening when matched then there is no pair`() {
        assertNull(GroupingMatcher.matchingOpen("(2+3]", closeIndex = 4))
        assertNull(GroupingMatcher.matchingOpen("2+3)", closeIndex = 3))
    }

    @Test
    fun `given index that is not a closing when matched then there is no pair`() {
        assertNull(GroupingMatcher.matchingOpen("(2+3)", closeIndex = 1))
        assertNull(GroupingMatcher.matchingOpen("(2+3)", closeIndex = 9))
    }

    @Test
    fun `given open groupings when listed then they go from the outermost to the innermost with their indexes`() {
        assertEquals(
            listOf(GroupingMatcher.OpenGrouping(2, GroupingKind.PARENTHESIS), GroupingMatcher.OpenGrouping(5, GroupingKind.BRACKET)),
            GroupingMatcher.openGroupings("2×(3+[4−1"),
        )
    }

    @Test
    fun `given closed groupings when listed then only the ones still open remain`() {
        assertEquals(listOf(GroupingMatcher.OpenGrouping(0, GroupingKind.BRACE)), GroupingMatcher.openGroupings("{[1]+(2)"))
        assertEquals(emptyList<GroupingMatcher.OpenGrouping>(), GroupingMatcher.openGroupings("[2+3]×{4}"))
    }

    @Test
    fun `given closing of another kind when listed then it does not close anything`() {
        assertEquals(listOf(GroupingMatcher.OpenGrouping(0, GroupingKind.PARENTHESIS)), GroupingMatcher.openGroupings("(2]"))
    }
}
