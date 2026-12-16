package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppPreferences
import com.example.data.model.CameraFilterConfig
import com.example.data.model.UserProfile
import com.example.ui.admin.AdminFilterManagementTab
import com.example.ui.social.CameraEffectKey
import com.example.ui.social.CameraFilterCategory
import com.example.ui.social.CameraFilterLibrary
import com.example.ui.social.CapturedMediaDraft
import com.example.ui.social.CropAspectPreset
import com.example.ui.social.FullScreenCameraScreen
import com.example.ui.social.LiveFilterClockFormatter
import com.example.ui.social.MediaPreviewEditorScreen
import com.example.ui.social.MediaStickerItem
import com.example.ui.social.PhotoFilterPipeline
import com.example.ui.theme.SocialTheme
import com.example.ui.viewmodel.SecretChatController
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CameraAndFilterRedesignTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `filter library includes all 5 user-facing categories and honors remote admin overrides and api compatibility`() {
        val defaults = CameraFilterLibrary.DEFAULT_FILTERS
        assertTrue(defaults.any { it.category == CameraFilterCategory.FACE_AR })
        assertTrue(defaults.any { it.category == CameraFilterCategory.DATE_TIME })
        assertTrue(defaults.any { it.category == CameraFilterCategory.GREETING })
        assertTrue(defaults.any { it.category == CameraFilterCategory.FRAME })
        assertTrue(defaults.any { it.category == CameraFilterCategory.PROFESSIONAL })
        assertEquals(CameraEffectKey.ORIGINAL, defaults.first().effectKey)

        // Admin disables pro_warm, adds a custom featured filter, and sets minApiLevel 99 on another
        val mergedForApi36 = CameraFilterLibrary.mergeWithRemoteConfigs(
            remoteConfigs = listOf(
                CameraFilterConfig(id = "pro_warm", key = "WARM", name = "Warm", category = "professional", enabled = false),
                CameraFilterConfig(id = "custom_sunrise", key = "WARM", name = "Campus Sunrise", category = "greeting", enabled = true, featured = true, minApiLevel = 24),
                CameraFilterConfig(id = "future_ar", key = "AR_STUDY_CROWN", name = "Future AR", category = "face_ar", enabled = true, minApiLevel = 99)
            ),
            apiLevel = 36,
            includeDisabled = false
        )
        assertFalse(mergedForApi36.any { it.id == "pro_warm" })
        assertFalse(mergedForApi36.any { it.id == "future_ar" })
        assertTrue(mergedForApi36.any { it.id == "custom_sunrise" && it.name == "Campus Sunrise" })
        assertEquals(CameraEffectKey.ORIGINAL, mergedForApi36.first().effectKey)

        // Category filtering always keeps Original first, and Favorites only shows favorited items + Original
        val favFiltered = CameraFilterLibrary.filterForCategory(
            filters = mergedForApi36,
            category = CameraFilterCategory.FAVORITES,
            favoriteIds = setOf("custom_sunrise")
        )
        assertEquals(2, favFiltered.size)
        assertEquals("custom_sunrise", favFiltered[1].id)
    }

    @Test
    fun `live date and time formatter uses dynamic device timestamps and locale rather than hardcoded dates`() {
        val tsMorning = 1_735_689_600_000L // Jan 1, 2025 UTC
        val tsLater = tsMorning + 43L * 86_400_000L + 3_600_000L

        val dateA = LiveFilterClockFormatter.formatDateTimeText(CameraEffectKey.DT_DAY_MONTH, tsMorning, Locale.US)
        val dateB = LiveFilterClockFormatter.formatDateTimeText(CameraEffectKey.DT_DAY_MONTH, tsLater, Locale.US)
        assertNotEquals(dateA, dateB)

        val timeA = LiveFilterClockFormatter.formatDateTimeText(CameraEffectKey.DT_LIVE_TIME, tsMorning, Locale.US)
        val timeB = LiveFilterClockFormatter.formatDateTimeText(CameraEffectKey.DT_LIVE_TIME, tsMorning + 5 * 60_000L, Locale.US)
        assertNotEquals(timeA, timeB)
        assertTrue(LiveFilterClockFormatter.formatDateTimeText(CameraEffectKey.DT_WEEKDAY, tsMorning, Locale.US).isNotBlank())
        assertTrue(LiveFilterClockFormatter.formatDateTimeText(CameraEffectKey.DT_TIMESTAMP_CARD, tsMorning, Locale.US).contains("•"))
    }

    @Test
    fun `filter intensity scaling and full photo editor export apply crop, text, and stickers cleanly`() {
        val warmDef = CameraFilterLibrary.DEFAULT_FILTERS.first { it.id == "pro_warm" }
        val scaledHalf = CameraFilterLibrary.scaleColorMatrix(warmDef.matrix, 0.5f)
        assertNotNull(scaledHalf)
        // Half intensity blends halfway between identity [0]=1.0 and warm [0]=1.18
        assertEquals(1.09f, scaledHalf!![0], 0.001f)

        val adjusted = CameraFilterLibrary.buildAdjustedMatrix(
            baseMatrix = warmDef.matrix,
            intensity = 1f,
            brightnessDelta = 0.2f,
            contrastScale = 1.2f,
            saturationScale = 1.1f
        )
        assertNotNull(adjusted)
        assertEquals(20, adjusted!!.size)

        val wideSrc = Bitmap.createBitmap(120, 60, Bitmap.Config.ARGB_8888).apply {
            eraseColor(Color.rgb(90, 140, 210))
        }
        val exported = PhotoFilterPipeline.applyFullPipelineToBitmap(
            source = wideSrc,
            filter = warmDef,
            intensity = 0.85f,
            cropPreset = CropAspectPreset.SQUARE_1_1,
            brightnessDelta = 0.1f,
            contrastScale = 1.15f,
            saturationScale = 1.1f,
            customGreetingSubtext = "Good Morning!",
            editorOverlayText = "Exam Ready",
            editorTextColor = Color.WHITE,
            stickers = listOf(MediaStickerItem("s1", "✨", 0.5f, 0.5f)),
            isLowEndDevice = true
        )
        assertEquals(60, exported.width)
        assertEquals(60, exported.height)
        assertFalse(exported.isRecycled)
    }

    @Test
    fun `favorite filter ids persist per user in AppPreferences`() = runBlocking {
        val prefs = AppPreferences(ApplicationProvider.getApplicationContext<Context>())
        val uid = "uid_fav_${System.nanoTime()}"
        val ctrl = SecretChatController(prefs, uid)

        assertTrue(ctrl.currentPrefs().favoriteFilterIds.isEmpty())
        ctrl.toggleFavoriteFilter("pro_warm")
        assertTrue("pro_warm" in ctrl.currentPrefs().favoriteFilterIds)
        ctrl.toggleFavoriteFilter("pro_warm")
        assertFalse("pro_warm" in ctrl.currentPrefs().favoriteFilterIds)
    }

    @Test
    fun `full screen camera closes back to home, switches filter categories, toggles favorites, and sends capture to editor`() {
        var closed = false
        var toggledFavId = ""
        var capturedDraft: CapturedMediaDraft? = null

        composeTestRule.setContent {
            SocialTheme {
                FullScreenCameraScreen(
                    availableFilters = CameraFilterLibrary.DEFAULT_FILTERS,
                    favoriteFilterIds = emptySet(),
                    onToggleFavoriteFilter = { toggledFavId = it },
                    onClose = { closed = true },
                    onMediaReadyForEditor = { capturedDraft = it }
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("full_screen_camera_root").assertIsDisplayed()

        // Switch to Face & AR category, select Cat Whiskers, toggle favorite, then shoot photo -> goes to editor draft
        composeTestRule.onNodeWithTag("camera_filter_categories_row")
            .performScrollToNode(hasTestTag("camera_category_tab_face_ar"))
        composeTestRule.onNodeWithTag("camera_category_tab_face_ar").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("camera_circular_filter_carousel")
            .performScrollToNode(hasTestTag("filter_circle_ar_cat_whiskers"))
        composeTestRule.onNodeWithTag("filter_circle_ar_cat_whiskers").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("camera_favorite_filter_button").performClick()
        assertEquals("ar_cat_whiskers", toggledFavId)

        composeTestRule.onNodeWithTag("camera_shutter_button").performClick()
        composeTestRule.waitForIdle()
        val draft = capturedDraft!!
        assertEquals("ar_cat_whiskers", draft.filter.id)
        assertFalse(draft.isVideo)

        composeTestRule.onNodeWithTag("camera_close_button").performClick()
        assertTrue(closed)
    }

    @Test
    fun `media preview editor requires explicit share action after editing crop, text, and stickers`() {
        var memorySavedTitle = ""
        var storyVisibility = ""
        var autoSent = false
        val draftBitmap = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888).apply {
            eraseColor(Color.rgb(255, 180, 120))
        }

        composeTestRule.setContent {
            SocialTheme {
                MediaPreviewEditorScreen(
                    draft = CapturedMediaDraft(
                        bitmap = draftBitmap,
                        filter = CameraFilterLibrary.DEFAULT_FILTERS.first { it.id == "pro_warm" },
                        filterIntensity = 0.8f
                    ),
                    friends = listOf(UserProfile(userId = "f1", username = "rohan", displayName = "Rohan")),
                    onDiscardBack = {},
                    onSendSnap = { _, _, _ -> autoSent = true },
                    onPostStory = { _, vis, _ -> storyVisibility = vis },
                    onSaveMemory = { title, _, _, _ -> memorySavedTitle = title },
                    onPostFeed = { _, _, _ -> autoSent = true }
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("media_preview_editor_screen").assertIsDisplayed()
        assertFalse(autoSent)

        // Apply Crop 1:1, Text overlay, Sticker, and Caption before saving Memory
        composeTestRule.onNodeWithTag("editor_tool_crop").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("crop_preset_square_1_1").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("editor_tool_text").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("editor_overlay_text_input").performScrollTo().performTextInput("Focus Mode")
        composeTestRule.onNodeWithTag("editor_tool_stickers").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("editor_sticker_0").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("editor_caption_input").performScrollTo().performTextInput("Library Snap")

        composeTestRule.onNodeWithTag("editor_save_memory_button").performScrollTo().performClick()
        assertEquals("Library Snap", memorySavedTitle)

        // Explicit 24h Story audience selection
        composeTestRule.onNodeWithTag("editor_post_story_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("All Friends").performClick()
        assertEquals("friends", storyVisibility)
        assertFalse(autoSent)
    }

    @Test
    fun `admin filter management tab creates custom filters and toggles enable state`() {
        var savedConfig: CameraFilterConfig? = null
        composeTestRule.setContent {
            SocialTheme {
                AdminFilterManagementTab(
                    remoteConfigs = emptyList(),
                    onSaveFilter = { savedConfig = it },
                    onDeleteFilter = { _, _ -> }
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("admin_filters_tab_root").assertIsDisplayed()

        // Scroll to built-in filter card and toggle enable/disable
        composeTestRule.onNodeWithTag("admin_filters_tab_root")
            .performScrollToNode(hasTestTag("admin_filter_toggle_pro_warm"))
        composeTestRule.onNodeWithTag("admin_filter_toggle_pro_warm").performClick()
        val toggled = savedConfig!!
        assertEquals("pro_warm", toggled.id)
        assertFalse(toggled.enabled)

        // Open Add Custom Filter dialog and publish a new filter
        composeTestRule.onNodeWithTag("admin_filters_tab_root")
            .performScrollToNode(hasTestTag("admin_add_filter_button"))
        composeTestRule.onNodeWithTag("admin_add_filter_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("admin_filter_name_input").performTextInput("Golden Exam Glow")
        composeTestRule.onNodeWithTag("admin_filter_save_button").performClick()
        val created = savedConfig
        assertNotNull(created)
        assertEquals("Golden Exam Glow", created?.name)
        assertTrue(created?.enabled == true)
    }

    @Test
    fun `curated 16 lens categories, lens search, and 47 lenses with post-capture presets export normal non-circular media`() {
        val defaults = CameraFilterLibrary.DEFAULT_FILTERS
        assertEquals(47, defaults.size)
        assertEquals(16, CameraFilterCategory.entries.size)

        val trending = CameraFilterLibrary.filterForCategory(
            filters = defaults,
            category = CameraFilterCategory.TRENDING,
            favoriteIds = emptySet()
        )
        assertTrue(trending.size > 5)
        assertEquals("pro_original", trending.first().id)

        val recent = CameraFilterLibrary.filterForCategory(
            filters = defaults,
            category = CameraFilterCategory.RECENT,
            favoriteIds = emptySet(),
            recentIds = listOf("aes_golden_hour", "ar_3d_cube")
        )
        assertEquals(listOf("pro_original", "aes_golden_hour", "ar_3d_cube"), recent.map { it.id })

        val searchResults = CameraFilterLibrary.searchFilters(defaults, "golden")
        assertTrue(searchResults.any { it.id == "aes_golden_hour" })

        val wideSrc = Bitmap.createBitmap(160, 90, Bitmap.Config.ARGB_8888).apply {
            eraseColor(Color.rgb(110, 150, 210))
        }
        val exported = PhotoFilterPipeline.applyFullPipelineToBitmap(
            source = wideSrc,
            filter = defaults.first { it.id == "aes_dark_mood" },
            intensity = 0.9f,
            cropPreset = CropAspectPreset.ORIGINAL,
            postFilter = com.example.ui.social.PostCaptureFilterPreset.GOLDEN_FILM,
            postOverlay = com.example.ui.social.PostCaptureOverlayPreset.MINIMAL_TIMESTAMP
        )
        // Normal rectangular aspect ratio strictly preserved (never cropped to square/circle for circular lens UI)
        assertEquals(160, exported.width)
        assertEquals(90, exported.height)
    }

    @Test
    fun `recent filter history and camera preferences persist per user in SecretChatController`() = runBlocking {
        val prefs = AppPreferences(ApplicationProvider.getApplicationContext<Context>())
        val uid = "uid_cam_${System.nanoTime()}"
        val ctrl = SecretChatController(prefs, uid)

        ctrl.recordRecentFilter("aes_golden_hour")
        ctrl.recordRecentFilter("ar_world_cube")
        assertEquals("ar_world_cube", ctrl.currentPrefs().recentFilterIds.first())
        assertTrue("aes_golden_hour" in ctrl.currentPrefs().recentFilterIds)

        ctrl.updateCameraPreferences(showGridDefault = true, lightweightMode = true, saveOriginalAspect = true)
        val updated = ctrl.currentPrefs()
        assertTrue(updated.cameraShowGridDefault)
        assertTrue(updated.cameraLightweightMode)
        assertTrue(updated.cameraSaveOriginalAspect)
    }

    @Test
    fun `camera lens search dialog finds and activates selected lens`() {
        var recordedRecent = ""
        composeTestRule.setContent {
            SocialTheme {
                FullScreenCameraScreen(
                    availableFilters = CameraFilterLibrary.DEFAULT_FILTERS,
                    favoriteFilterIds = emptySet(),
                    onToggleFavoriteFilter = {},
                    onClose = {},
                    onMediaReadyForEditor = {},
                    onRecordRecentFilter = { recordedRecent = it }
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("camera_search_lenses_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("lens_search_input").performTextInput("Golden Hour")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("lens_search_item_aes_golden_hour").performClick()
        assertEquals("aes_golden_hour", recordedRecent)
    }

    @Test
    fun `editor applies separate post-capture filters and graphic overlays and resets cleanly`() {
        val draftBitmap = Bitmap.createBitmap(80, 60, Bitmap.Config.ARGB_8888).apply {
            eraseColor(Color.rgb(200, 140, 100))
        }
        composeTestRule.setContent {
            SocialTheme {
                MediaPreviewEditorScreen(
                    draft = CapturedMediaDraft(
                        bitmap = draftBitmap,
                        filter = CameraFilterLibrary.DEFAULT_FILTERS.first { it.id == "aes_golden_hour" },
                        filterIntensity = 0.85f
                    ),
                    friends = emptyList(),
                    onDiscardBack = {},
                    onSendSnap = { _, _, _ -> },
                    onPostStory = { _, _, _ -> },
                    onSaveMemory = { _, _, _, _ -> },
                    onPostFeed = { _, _, _ -> }
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("editor_main_scroll").performTouchInput { swipeUp() }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("post_filter_post_warm").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Applied Warmth grading", substring = true).performScrollTo().assertIsDisplayed()

        composeTestRule.onNodeWithTag("editor_tool_overlays").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("post_overlay_ov_min_time").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("editor_reset_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("editor_main_scroll").performTouchInput { swipeDown() }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("editor_post_filter_badge", useUnmergedTree = true).assertTextContains("None", substring = true)
    }
}
