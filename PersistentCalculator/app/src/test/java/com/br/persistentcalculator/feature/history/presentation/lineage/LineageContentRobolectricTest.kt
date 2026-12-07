package com.br.persistentcalculator.feature.history.presentation.lineage

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.br.persistentcalculator.core.designsystem.theme.PersistentCalculatorTheme
import com.br.persistentcalculator.core.navigation.ContinueMode
import com.br.persistentcalculator.core.ui.SemanticsTags
import java.math.BigDecimal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Tela da cadeia (spec 08, R2). */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w411dp-h891dp")
class LineageContentRobolectricTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val root = LineageNodeUi("root", "2+3", BigDecimal(5))
    private val parent = LineageNodeUi("parent", "5×4", BigDecimal(20))
    private val current = LineageNodeUi("current", "20−1", BigDecimal(19))
    private val child = LineageNodeUi("child", "19÷2", BigDecimal("9.5"))
    private val withBranches = OperationLineageUi(
        ancestors = listOf(root, parent),
        current = current,
        children = listOf(child),
        branch = BranchUi(position = 2, total = 3, previousId = "a", nextId = "c"),
    )

    private val events = mutableListOf<LineageUiEvent>()

    private fun setContent(state: LineageUiState) {
        composeRule.setContent { PersistentCalculatorTheme { LineageContent(uiState = state, onEvent = { events += it }) } }
    }

    private fun node(id: String) = composeRule.onNodeWithTag(SemanticsTags.LINEAGE_NODE_PREFIX + id)

    private fun top(tag: String) = composeRule.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot.top

    @Test
    fun `given chain when shown then the timeline goes from the root to the highlighted current then its children`() {
        setContent(LineageUiState.Content(withBranches))

        node("root").assertIsDisplayed()
        node("parent").assertIsDisplayed()
        composeRule.onNodeWithTag(SemanticsTags.LINEAGE_CURRENT).assertIsDisplayed()
        node("child").assertIsDisplayed()
        composeRule.onNodeWithText("= 9.5", useUnmergedTree = true).assertIsDisplayed()
        val order = listOf(
            SemanticsTags.LINEAGE_NODE_PREFIX + "root",
            SemanticsTags.LINEAGE_NODE_PREFIX + "parent",
            SemanticsTags.LINEAGE_CURRENT,
            SemanticsTags.LINEAGE_CHILDREN_HEADER,
            SemanticsTags.LINEAGE_NODE_PREFIX + "child",
        ).map(::top)
        assertEquals(order.sorted(), order)
    }

    @Test
    fun `given current operation when read by accessibility then it is announced as current and is not clickable`() {
        setContent(LineageUiState.Content(withBranches))

        val config = composeRule.onNodeWithTag(SemanticsTags.LINEAGE_CURRENT).fetchSemanticsNode().config

        assertEquals("Current calculation", config[SemanticsProperties.StateDescription])
        assertTrue(config.none { it.key.name == "OnClick" })
    }

    @Test
    fun `given siblings when shown then it reads branch 2 of 3 with 48 dp arrows that send the events`() {
        setContent(LineageUiState.Content(withBranches))

        composeRule.onNodeWithTag(SemanticsTags.LINEAGE_BRANCH_POSITION).assertTextEquals("Branch 2 of 3")
        composeRule.onNodeWithTag(SemanticsTags.LINEAGE_PREVIOUS_BRANCH)
            .assertContentDescriptionEquals("Previous branch").assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp).performClick()
        composeRule.onNodeWithTag(SemanticsTags.LINEAGE_NEXT_BRANCH)
            .assertContentDescriptionEquals("Next branch").assertWidthIsAtLeast(48.dp).performClick()

        assertEquals(listOf(LineageUiEvent.PreviousBranchClicked, LineageUiEvent.NextBranchClicked), events)
    }

    @Test
    fun `given first branch when shown then previous is disabled and next is enabled`() {
        setContent(LineageUiState.Content(withBranches.copy(branch = BranchUi(1, 2, previousId = null, nextId = "b"))))

        composeRule.onNodeWithTag(SemanticsTags.LINEAGE_PREVIOUS_BRANCH).assertIsNotEnabled()
        composeRule.onNodeWithTag(SemanticsTags.LINEAGE_NEXT_BRANCH).assertIsEnabled()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w411dp-h891dp")
    fun `given root without children in portuguese when shown then there is no branch switcher and the empty text shows`() {
        setContent(LineageUiState.Content(OperationLineageUi(emptyList(), root, emptyList(), branch = null)))

        composeRule.onNodeWithTag(SemanticsTags.LINEAGE_BRANCH_POSITION).assertDoesNotExist()
        composeRule.onNodeWithTag(SemanticsTags.LINEAGE_NO_CHILDREN).assertTextEquals("Nenhuma continuação ainda")
        composeRule.onNodeWithText("Cadeia").assertIsDisplayed()
    }

    @Test
    fun `given chain when ancestor child continue edit and back are clicked then the events are sent`() {
        setContent(LineageUiState.Content(withBranches))

        node("root").performClick()
        node("child").performClick()
        composeRule.onNodeWithTag(SemanticsTags.LINEAGE_CONTINUE).assertHeightIsAtLeast(48.dp).performClick()
        composeRule.onNodeWithTag(SemanticsTags.LINEAGE_EDIT).assertHeightIsAtLeast(48.dp).performClick()
        composeRule.onNodeWithTag(SemanticsTags.LINEAGE_BACK).assertContentDescriptionEquals("Back").performClick()

        assertEquals(
            listOf(
                LineageUiEvent.OperationClicked("root"),
                LineageUiEvent.OperationClicked("child"),
                LineageUiEvent.ContinueClicked(ContinueMode.FROM_RESULT),
                LineageUiEvent.ContinueClicked(ContinueMode.EDIT_EXPRESSION),
                LineageUiEvent.BackClicked,
            ),
            events,
        )
    }

    @Test
    fun `given not found when shown then the message and back are shown`() {
        setContent(LineageUiState.NotFound)

        composeRule.onNodeWithTag(SemanticsTags.LINEAGE_NOT_FOUND).assertTextEquals("This calculation no longer exists")
        composeRule.onNodeWithTag(SemanticsTags.LINEAGE_BACK).performClick()

        assertEquals(listOf<LineageUiEvent>(LineageUiEvent.BackClicked), events)
    }

    @Test
    @Config(qualifiers = "w891dp-h411dp-land", fontScale = 2.0f)
    fun `given landscape with 200 percent font when shown then the bar and the current operation are reachable`() {
        setContent(LineageUiState.Content(withBranches))

        composeRule.onNodeWithTag(SemanticsTags.LINEAGE_BACK).assertIsDisplayed()
        node("root").assertIsDisplayed()
    }
}
