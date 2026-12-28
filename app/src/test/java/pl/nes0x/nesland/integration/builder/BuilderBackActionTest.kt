package pl.nes0x.nesland.integration.builder

import org.junit.Assert.assertEquals
import org.junit.Test
import pl.nes0x.taskerislandintegration.builder.BuilderBackAction
import pl.nes0x.taskerislandintegration.builder.builderBackAction

class BuilderBackActionTest {
    @Test
    fun backClosesSubgroupBeforeLeavingOptionList() {
        assertEquals(
            BuilderBackAction.OptionSubgroup,
            builderBackAction(
                focusedOption = "options",
                focusedSubgroup = 1,
                hasPreview = true,
                previewExpanded = false,
                previousStep = 0,
            ),
        )
        assertEquals(
            BuilderBackAction.OptionList,
            builderBackAction(
                focusedOption = "options",
                focusedSubgroup = null,
                hasPreview = true,
                previewExpanded = true,
                previousStep = 0,
            ),
        )
    }

    @Test
    fun backCollapsesExpandedPreviewBeforeSteps() {
        assertEquals(
            BuilderBackAction.CollapsePreview,
            builderBackAction(
                focusedOption = null,
                focusedSubgroup = null,
                hasPreview = true,
                previewExpanded = true,
                previousStep = 0,
            ),
        )
    }

    @Test
    fun backReturnsToPreviousStep() {
        assertEquals(
            BuilderBackAction.PreviousStep,
            builderBackAction(
                focusedOption = null,
                focusedSubgroup = null,
                hasPreview = true,
                previewExpanded = false,
                previousStep = 0,
            ),
        )
    }

    @Test
    fun backExitsOnFirstStepWhenPreviewIsCollapsed() {
        assertEquals(
            BuilderBackAction.Exit,
            builderBackAction(
                focusedOption = null,
                focusedSubgroup = null,
                hasPreview = true,
                previewExpanded = false,
                previousStep = null,
            ),
            // The exit step still goes through the unsaved-changes confirmation in the screen.
        )
    }
}
