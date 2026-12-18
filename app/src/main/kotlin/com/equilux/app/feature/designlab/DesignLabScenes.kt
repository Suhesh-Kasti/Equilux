package com.equilux.app.feature.designlab

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.equilux.app.R
import com.equilux.core.design.components.AnimatedEqIcon
import com.equilux.core.design.components.EqCard
import com.equilux.core.design.components.EqMomentIcon
import com.equilux.core.design.components.MomentIcon
import com.equilux.core.design.components.MoodFaceIcon
import com.equilux.core.design.components.PillChip
import com.equilux.core.design.components.PrimaryPillButton
import com.equilux.core.design.icons.EqIconPaths
import com.equilux.core.design.icons.EqIcons
import com.equilux.core.design.scene.Companion
import com.equilux.core.design.scene.DumbbellScene
import com.equilux.core.design.scene.EqCompanionStyle
import com.equilux.core.design.scene.EquiluxMarkScene
import com.equilux.core.design.scene.FlameScene
import com.equilux.core.design.scene.HeartScene
import com.equilux.core.design.scene.LayerSceneState
import com.equilux.core.design.scene.LumiMood
import com.equilux.core.design.scene.MoonStarsScene
import com.equilux.core.design.scene.SceneTrigger
import com.equilux.core.design.scene.ShoeScene
import com.equilux.core.design.scene.SparkleScene
import com.equilux.core.design.scene.SunScene
import com.equilux.core.design.scene.WaterDropScene
import com.equilux.core.design.scene.rememberLayerSceneState
import com.equilux.core.design.tokens.EqColors
import com.equilux.core.design.tokens.EqSpacing
import com.equilux.core.design.tokens.LocalCalmMode
import com.equilux.core.design.tokens.LocalEqColors
import com.equilux.core.domain.preferences.ThemeSettings

private enum class LabScene(
    val labelRes: Int,
) {
    DROP(R.string.design_lab_scene_drop),
    FLAME(R.string.design_lab_scene_flame),
    SUN(R.string.design_lab_scene_sun),
    MOON(R.string.design_lab_scene_moon),
    HEART(R.string.design_lab_scene_heart),
    SPARKLE(R.string.design_lab_scene_sparkle),
    SHOE(R.string.design_lab_scene_shoe),
    DUMBBELL(R.string.design_lab_scene_dumbbell),
    MARK(R.string.design_lab_scene_mark),
    LUMI(R.string.design_lab_scene_lumi),
}

@Composable
fun ScenesShowcase(
    modifier: Modifier = Modifier,
    companionName: String = ThemeSettings.DEFAULT_COMPANION_NAME,
) {
    var sceneIndex by rememberSaveable { mutableIntStateOf(0) }
    var styleIndex by rememberSaveable { mutableIntStateOf(0) }
    var moodIndex by rememberSaveable { mutableIntStateOf(0) }
    var playCount by rememberSaveable { mutableIntStateOf(0) }
    val state = rememberLayerSceneState()
    val lumiState = rememberLayerSceneState()
    val scene = LabScene.entries[sceneIndex]
    val activeState = if (scene == LabScene.LUMI) lumiState else state
    val calm = LocalCalmMode.current
    val colors = LocalEqColors.current
    EqCard(modifier = modifier.fillMaxWidth()) {
        SceneSelectorRow(
            selectedIndex = sceneIndex,
            companionName = companionName,
            onSelect = { sceneIndex = it },
        )
        Spacer(modifier = Modifier.height(EqSpacing.s))
        SceneCanvas(
            scene = scene,
            state = state,
            lumiState = lumiState,
            styleIndex = styleIndex,
            moodIndex = moodIndex,
            playCount = playCount,
        )
        if (scene == LabScene.LUMI) {
            LumiControls(
                styleIndex = styleIndex,
                moodIndex = moodIndex,
                onStyleSelect = { styleIndex = it },
                onMoodSelect = {
                    moodIndex = it
                    playCount += 1
                },
            )
        }
        if (calm) {
            Spacer(modifier = Modifier.height(EqSpacing.s))
            Text(
                text = stringResource(R.string.design_lab_calm_paused),
                style = MaterialTheme.typography.bodySmall,
                color = colors.secondaryText,
            )
        }
        Spacer(modifier = Modifier.height(EqSpacing.s))
        SceneTriggerRow(
            onTrigger = { activeState.trigger(it) },
            onPlay = {
                if (scene == LabScene.LUMI) {
                    playCount += 1
                } else {
                    state.trigger(SceneTrigger.Tap)
                }
            },
        )
    }
}

@Composable
private fun SceneSelectorRow(
    selectedIndex: Int,
    companionName: String,
    onSelect: (Int) -> Unit,
) {
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(EqSpacing.xs),
    ) {
        LabScene.entries.forEachIndexed { index, item ->
            val label = if (item == LabScene.LUMI) {
                companionName.ifBlank { ThemeSettings.DEFAULT_COMPANION_NAME }
            } else {
                stringResource(item.labelRes)
            }
            PillChip(
                text = label,
                selected = index == selectedIndex,
                onClick = { onSelect(index) },
                modifier = Modifier.testTag("design_lab_scene_chip_${item.name.lowercase()}"),
            )
        }
    }
}

@Composable
private fun SceneCanvas(
    scene: LabScene,
    state: LayerSceneState,
    lumiState: LayerSceneState,
    styleIndex: Int,
    moodIndex: Int,
    playCount: Int,
) {
    Box(
        modifier = Modifier.fillMaxWidth().height(200.dp).testTag("design_lab_scene"),
        contentAlignment = Alignment.Center,
    ) {
        if (scene == LabScene.LUMI) {
            Companion(
                modifier = Modifier.fillMaxSize().testTag("design_lab_lumi"),
                state = lumiState,
                style = EqCompanionStyle.entries[styleIndex],
                mood = LumiMood.entries[moodIndex],
                play = playCount,
            )
        } else {
            SceneView(scene = scene, state = state)
        }
    }
}

@Composable
private fun LumiControls(
    styleIndex: Int,
    moodIndex: Int,
    onStyleSelect: (Int) -> Unit,
    onMoodSelect: (Int) -> Unit,
) {
    Spacer(modifier = Modifier.height(EqSpacing.s))
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(EqSpacing.xs),
    ) {
        EqCompanionStyle.entries.forEachIndexed { index, style ->
            PillChip(
                text = companionStyleLabel(style),
                selected = index == styleIndex,
                onClick = { onStyleSelect(index) },
            )
        }
    }
    Spacer(modifier = Modifier.height(EqSpacing.xs))
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(EqSpacing.xs),
    ) {
        LumiMood.entries.forEachIndexed { index, mood ->
            PillChip(
                text = lumiMoodLabel(mood),
                selected = index == moodIndex,
                onClick = { onMoodSelect(index) },
                modifier = Modifier.testTag("design_lab_mood_chip_${mood.name.lowercase()}"),
            )
        }
    }
}

@Composable
private fun SceneTriggerRow(
    onTrigger: (SceneTrigger) -> Unit,
    onPlay: () -> Unit,
) {
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(EqSpacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TriggerChip(stringResource(R.string.design_lab_trigger_tap)) { onTrigger(SceneTrigger.Tap) }
        TriggerChip(stringResource(R.string.design_lab_trigger_add)) { onTrigger(SceneTrigger.Add) }
        TriggerChip(stringResource(R.string.design_lab_trigger_success)) { onTrigger(SceneTrigger.Success) }
        TriggerChip(stringResource(R.string.design_lab_trigger_complete)) { onTrigger(SceneTrigger.Complete) }
        PrimaryPillButton(
            text = stringResource(R.string.design_lab_trigger),
            onClick = onPlay,
            modifier = Modifier.testTag("design_lab_scene_trigger"),
        )
    }
}

@Composable
private fun SceneView(
    scene: LabScene,
    state: LayerSceneState,
) {
    val modifier = Modifier.fillMaxSize()
    when (scene) {
        LabScene.DROP -> WaterDropScene(state = state, modifier = modifier)
        LabScene.FLAME -> FlameScene(state = state, modifier = modifier)
        LabScene.SUN -> SunScene(state = state, modifier = modifier)
        LabScene.MOON -> MoonStarsScene(state = state, modifier = modifier)
        LabScene.HEART -> HeartScene(state = state, modifier = modifier)
        LabScene.SPARKLE -> SparkleScene(state = state, modifier = modifier)
        LabScene.SHOE -> ShoeScene(state = state, modifier = modifier)
        LabScene.DUMBBELL -> DumbbellScene(state = state, modifier = modifier)
        LabScene.MARK -> EquiluxMarkScene(state = state, modifier = modifier)
        LabScene.LUMI -> Companion(modifier = modifier, state = state)
    }
}

@Composable
private fun TriggerChip(
    label: String,
    onClick: () -> Unit,
) {
    PillChip(text = label, onClick = onClick)
}

@Composable
private fun companionStyleLabel(style: EqCompanionStyle): String =
    when (style) {
        EqCompanionStyle.BLOB -> stringResource(R.string.companion_blob)
        EqCompanionStyle.CLOUD -> stringResource(R.string.companion_cloud)
        EqCompanionStyle.MOON -> stringResource(R.string.companion_moon)
        EqCompanionStyle.SPROUT -> stringResource(R.string.companion_sprout)
        EqCompanionStyle.STAR -> stringResource(R.string.companion_star)
        EqCompanionStyle.BUNNY -> stringResource(R.string.companion_bunny)
        EqCompanionStyle.DEWDROP -> stringResource(R.string.companion_dewdrop)
        EqCompanionStyle.BAKHRI -> stringResource(R.string.companion_bakhri)
    }

@Composable
private fun lumiMoodLabel(mood: LumiMood): String =
    when (mood) {
        LumiMood.IDLE -> stringResource(R.string.design_lab_mood_idle)
        LumiMood.HAPPY -> stringResource(R.string.design_lab_mood_happy)
        LumiMood.DRINK -> stringResource(R.string.design_lab_mood_drink)
        LumiMood.SLEEPY -> stringResource(R.string.design_lab_mood_sleepy)
        LumiMood.HOP -> stringResource(R.string.design_lab_mood_hop)
    }

private data class LabTabSpec(
    val labelRes: Int,
    val icon: ImageVector,
    val selectedIcon: ImageVector,
    val path: String,
)

@Composable
fun IconsShowcase(modifier: Modifier = Modifier) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var momentPlay by rememberSaveable { mutableIntStateOf(0) }
    var moodLevel by rememberSaveable { mutableIntStateOf(4) }
    val colors = LocalEqColors.current
    EqCard(modifier = modifier.fillMaxWidth()) {
        TabIconsSection(colors, selectedTab, onSelect = { selectedTab = it })
        Spacer(modifier = Modifier.height(EqSpacing.s))
        MomentIconsSection(colors, momentPlay, onPlay = { momentPlay += 1 })
        Spacer(modifier = Modifier.height(EqSpacing.s))
        MoodIconsSection(colors, moodLevel, onSelect = { moodLevel = it })
    }
}

@Composable
private fun TabIconsSection(
    colors: EqColors,
    selectedTab: Int,
    onSelect: (Int) -> Unit,
) {
    val tabSpecs = listOf(
        LabTabSpec(R.string.nav_today, EqIcons.Home, EqIcons.HomeFilled, EqIconPaths.HOME),
        LabTabSpec(R.string.nav_move, EqIcons.MoveSteps, EqIcons.MoveStepsFilled, EqIconPaths.MOVE_STEPS),
        LabTabSpec(R.string.nav_fuel, EqIcons.Fuel, EqIcons.FuelFilled, EqIconPaths.FUEL),
        LabTabSpec(R.string.nav_train, EqIcons.Train, EqIcons.TrainFilled, EqIconPaths.TRAIN),
    )
    SectionLabel(stringResource(R.string.design_lab_tab_icons), colors)
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(EqSpacing.s),
    ) {
        tabSpecs.forEachIndexed { index, spec ->
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                AnimatedEqIcon(
                    icon = spec.icon,
                    selectedIcon = spec.selectedIcon,
                    outlinePath = spec.path,
                    selected = selectedTab == index,
                    tint = if (selectedTab == index) colors.accent else colors.secondaryText,
                    modifier = Modifier
                        .size(48.dp)
                        .clickable(role = Role.Button) { onSelect(index) }
                        .testTag("design_lab_tab_icon_$index"),
                )
                Text(
                    text = stringResource(spec.labelRes),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.secondaryText,
                )
            }
        }
    }
    Spacer(modifier = Modifier.height(EqSpacing.xs))
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(EqSpacing.xs),
    ) {
        tabSpecs.forEachIndexed { index, spec ->
            PillChip(
                text = stringResource(spec.labelRes),
                selected = selectedTab == index,
                onClick = { onSelect(index) },
            )
        }
    }
}

@Composable
private fun MomentIconsSection(
    colors: EqColors,
    momentPlay: Int,
    onPlay: () -> Unit,
) {
    SectionLabel(stringResource(R.string.design_lab_moment_icons), colors)
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(EqSpacing.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        EqMomentIcon.entries.forEach { kind ->
            MomentIcon(
                kind = kind,
                play = momentPlay,
                modifier = Modifier.testTag("design_lab_moment_${kind.name.lowercase()}"),
            )
        }
        PrimaryPillButton(
            text = stringResource(R.string.design_lab_play),
            onClick = onPlay,
            modifier = Modifier.testTag("design_lab_moment_play"),
        )
    }
}

@Composable
private fun MoodIconsSection(
    colors: EqColors,
    moodLevel: Int,
    onSelect: (Int) -> Unit,
) {
    SectionLabel(stringResource(R.string.design_lab_mood_icons), colors)
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(EqSpacing.xs),
    ) {
        for (level in 1..5) {
            MoodFaceIcon(
                level = level,
                selected = moodLevel == level,
                onClick = { onSelect(level) },
                modifier = Modifier.testTag("design_lab_mood_$level"),
            )
        }
    }
}

@Composable
private fun SectionLabel(
    text: String,
    colors: EqColors,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = colors.secondaryText,
    )
}
