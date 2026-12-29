package com.my.calculator.ui.components

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SettingsBrightness
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.my.calculator.R
import com.my.calculator.calculator.AngleUnit
import com.my.calculator.calculator.CopyFormat
import com.my.calculator.data.AppearanceMode
import com.my.calculator.data.CalculatorPreferences
import com.my.calculator.data.ThemeId
import com.my.calculator.ui.theme.CalculatorTheme
import com.my.calculator.ui.theme.calculatorBackdrop
import com.my.calculator.ui.theme.displayFontFor
import com.my.calculator.ui.theme.resolveIsDark
import com.my.calculator.ui.theme.resolveThemeBundle

@Composable
fun SettingsPanel(
  preferences: CalculatorPreferences,
  historyCount: Int,
  onSelectAppearanceMode: (AppearanceMode) -> Unit,
  onSelectTheme: (ThemeId) -> Unit,
  onSetDynamicColor: (Boolean) -> Unit,
  onSetAngleUnit: (AngleUnit) -> Unit,
  onSetDecimalPrecision: (Int?) -> Unit,
  onSetThousandsSeparator: (Boolean) -> Unit,
  onSetCopyFormat: (CopyFormat) -> Unit,
  onSetHapticsEnabled: (Boolean) -> Unit,
  onSetSoundEnabled: (Boolean) -> Unit,
  onClearHistory: () -> Unit,
  onClose: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = CalculatorTheme.colors
  val isDark = resolveIsDark(preferences.appearanceMode)
  var showClearDialog by remember { mutableStateOf(false) }
  val dynamicColorSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
  val dynamicColorToggleEnabled = dynamicColorSupported && preferences.themeId == ThemeId.PIXEL

  Column(modifier = modifier.fillMaxSize()) {
    // Header
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(start = 20.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(
        imageVector = Icons.Outlined.Settings,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(20.dp),
      )
      Spacer(modifier = Modifier.width(10.dp))
      Text(
        text = stringResource(R.string.settings_title),
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.weight(1f),
      )
      IconButton(
        onClick = onClose,
        modifier = Modifier.testTag("settings_close_button"),
      ) {
        Icon(
          imageVector = Icons.Outlined.Close,
          contentDescription = stringResource(R.string.cd_close_settings),
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    HorizontalDivider(color = colors.dividerSubtle, thickness = 1.dp)

    LazyColumn(
      modifier = Modifier
        .fillMaxWidth()
        .weight(1f)
        .testTag("settings_list"),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
      verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
      // Section 1: Appearance
      item(key = "section_appearance") {
        SettingsSectionCard(title = stringResource(R.string.settings_section_appearance)) {
          Text(
            text = stringResource(R.string.settings_appearance_mode),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
          )
          Spacer(modifier = Modifier.height(6.dp))
          AppearanceModeSelector(
            selected = preferences.appearanceMode,
            onSelect = onSelectAppearanceMode,
            modifier = Modifier.padding(horizontal = 16.dp),
          )

          Spacer(modifier = Modifier.height(18.dp))

          Text(
            text = stringResource(R.string.settings_theme_picker),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
          )
          Spacer(modifier = Modifier.height(8.dp))
          LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.testTag("settings_theme_picker"),
          ) {
            items(ThemeId.entries, key = { it.name }) { themeId ->
              ThemePreviewCard(
                themeId = themeId,
                isDark = isDark,
                dynamicColor = preferences.dynamicColorEnabled,
                isSelected = preferences.themeId == themeId,
                onClick = { onSelectTheme(themeId) },
              )
            }
          }

          Spacer(modifier = Modifier.height(12.dp))
          HorizontalDivider(
            color = colors.dividerSubtle,
            modifier = Modifier.padding(horizontal = 16.dp),
          )
          SettingsToggleRow(
            title = stringResource(R.string.settings_dynamic_color),
            subtitle = stringResource(
              if (dynamicColorToggleEnabled) {
                R.string.settings_dynamic_color_desc
              } else {
                R.string.settings_dynamic_color_unavailable
              },
            ),
            checked = preferences.dynamicColorEnabled && dynamicColorToggleEnabled,
            enabled = dynamicColorToggleEnabled,
            onCheckedChange = onSetDynamicColor,
            testTag = "settings_dynamic_color_switch",
          )
        }
      }

      // Section 2: Calculator
      item(key = "section_calculator") {
        SettingsSectionCard(title = stringResource(R.string.settings_section_calculator)) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = stringResource(R.string.settings_angle_unit),
              style = MaterialTheme.typography.bodyLarge,
              color = MaterialTheme.colorScheme.onSurface,
            )
            SegmentedOptionRow(
              options = listOf(
                AngleUnit.DEG to stringResource(R.string.angle_deg),
                AngleUnit.RAD to stringResource(R.string.angle_rad),
              ),
              selected = preferences.angleUnit,
              onSelect = onSetAngleUnit,
              testTagPrefix = "settings_angle_",
            )
          }

          HorizontalDivider(
            color = colors.dividerSubtle,
            modifier = Modifier.padding(horizontal = 16.dp),
          )

          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(vertical = 10.dp),
          ) {
            Text(
              text = stringResource(R.string.settings_decimal_precision),
              style = MaterialTheme.typography.bodyLarge,
              color = MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.padding(horizontal = 16.dp),
            )
            Spacer(modifier = Modifier.height(8.dp))
            val precisionOptions: List<Int?> = listOf(null, 0, 2, 4, 6, 8, 10, 12)
            LazyRow(
              contentPadding = PaddingValues(horizontal = 16.dp),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              modifier = Modifier.testTag("settings_precision_row"),
            ) {
              items(precisionOptions, key = { it?.toString() ?: "auto" }) { precision ->
                val isSelected = preferences.decimalPrecision == precision
                val label = precision?.toString() ?: stringResource(R.string.precision_auto)
                Surface(
                  modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(role = Role.RadioButton) { onSetDecimalPrecision(precision) }
                    .semantics { selected = isSelected }
                    .testTag("settings_precision_${precision ?: "auto"}"),
                  shape = RoundedCornerShape(12.dp),
                  color = if (isSelected) {
                    MaterialTheme.colorScheme.primary
                  } else {
                    MaterialTheme.colorScheme.surfaceVariant
                  },
                  border = if (!isSelected && colors.keyBorderWidth > 0.dp) {
                    BorderStroke(colors.keyBorderWidth, colors.keyHairline)
                  } else {
                    null
                  },
                ) {
                  Box(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                  ) {
                    Text(
                      text = label,
                      style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                      ),
                      color = if (isSelected) {
                        MaterialTheme.colorScheme.onPrimary
                      } else {
                        MaterialTheme.colorScheme.onSurface
                      },
                      maxLines = 1,
                    )
                  }
                }
              }
            }
          }

          HorizontalDivider(
            color = colors.dividerSubtle,
            modifier = Modifier.padding(horizontal = 16.dp),
          )

          SettingsToggleRow(
            title = stringResource(R.string.settings_thousands_separator),
            subtitle = stringResource(R.string.settings_thousands_separator_desc),
            checked = preferences.useThousandsSeparator,
            onCheckedChange = onSetThousandsSeparator,
            testTag = "settings_thousands_switch",
          )

          HorizontalDivider(
            color = colors.dividerSubtle,
            modifier = Modifier.padding(horizontal = 16.dp),
          )

          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 16.dp, vertical = 10.dp),
          ) {
            Text(
              text = stringResource(R.string.settings_copy_format),
              style = MaterialTheme.typography.bodyLarge,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(8.dp))
            SegmentedOptionRow(
              options = listOf(
                CopyFormat.FORMATTED to stringResource(R.string.copy_format_formatted),
                CopyFormat.RAW to stringResource(R.string.copy_format_raw),
              ),
              selected = preferences.copyFormat,
              onSelect = onSetCopyFormat,
              testTagPrefix = "settings_copy_",
              fillWidth = true,
            )
          }
        }
      }

      // Section 3: Feedback
      item(key = "section_feedback") {
        SettingsSectionCard(title = stringResource(R.string.settings_section_feedback)) {
          SettingsToggleRow(
            title = stringResource(R.string.settings_haptics),
            subtitle = stringResource(R.string.settings_haptics_desc),
            checked = preferences.hapticsEnabled,
            onCheckedChange = onSetHapticsEnabled,
            testTag = "settings_haptics_switch",
          )
          HorizontalDivider(
            color = colors.dividerSubtle,
            modifier = Modifier.padding(horizontal = 16.dp),
          )
          SettingsToggleRow(
            title = stringResource(R.string.settings_sound),
            subtitle = stringResource(R.string.settings_sound_desc),
            checked = preferences.soundEnabled,
            onCheckedChange = onSetSoundEnabled,
            testTag = "settings_sound_switch",
          )
        }
      }

      // Section 4: Data & About
      item(key = "section_data") {
        SettingsSectionCard(title = stringResource(R.string.settings_section_data)) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .minimumInteractiveComponentSize()
              .clickable(enabled = historyCount > 0) { showClearDialog = true }
              .alpha(if (historyCount > 0) 1f else 0.5f)
              .padding(horizontal = 16.dp, vertical = 14.dp)
              .testTag("settings_clear_history_row"),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Outlined.DeleteOutline,
              contentDescription = null,
              tint = colors.clearContent,
              modifier = Modifier.size(22.dp),
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = stringResource(R.string.settings_clear_history),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text = stringResource(R.string.settings_saved_entries, historyCount),
                style = MaterialTheme.typography.bodySmall,
                color = colors.displaySecondary,
              )
            }
          }

          HorizontalDivider(
            color = colors.dividerSubtle,
            modifier = Modifier.padding(horizontal = 16.dp),
          )

          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.Top,
          ) {
            Icon(
              imageVector = Icons.Outlined.Lock,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier
                .padding(top = 2.dp)
                .size(20.dp),
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = stringResource(R.string.settings_offline_title),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Spacer(modifier = Modifier.height(2.dp))
              Text(
                text = stringResource(R.string.settings_offline_desc),
                style = MaterialTheme.typography.bodySmall,
                color = colors.displaySecondary,
              )
            }
          }

          HorizontalDivider(
            color = colors.dividerSubtle,
            modifier = Modifier.padding(horizontal = 16.dp),
          )

          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Outlined.Palette,
                contentDescription = null,
                tint = colors.displayTertiary,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(10.dp))
              Text(
                text = stringResource(R.string.app_full_name),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
            Text(
              text = stringResource(R.string.app_version_label),
              style = MaterialTheme.typography.labelMedium,
              color = colors.displayTertiary,
            )
          }
        }
      }
    }
  }

  if (showClearDialog) {
    AlertDialog(
      onDismissRequest = { showClearDialog = false },
      containerColor = MaterialTheme.colorScheme.surfaceVariant,
      title = {
        Text(
          text = stringResource(R.string.history_clear_dialog_title),
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
      },
      text = {
        Text(
          text = stringResource(R.string.history_clear_dialog_message),
          style = MaterialTheme.typography.bodyLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      },
      confirmButton = {
        TextButton(
          onClick = {
            showClearDialog = false
            onClearHistory()
          },
          modifier = Modifier.testTag("settings_clear_confirm"),
        ) {
          Text(
            text = stringResource(R.string.history_clear_confirm),
            color = colors.clearContent,
          )
        }
      },
      dismissButton = {
        TextButton(
          onClick = { showClearDialog = false },
          modifier = Modifier.testTag("settings_clear_cancel"),
        ) {
          Text(
            text = stringResource(R.string.history_cancel),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      },
    )
  }
}

@Composable
private fun SettingsSectionCard(
  title: String,
  content: @Composable ColumnScope.() -> Unit,
) {
  val colors = CalculatorTheme.colors
  Column(modifier = Modifier.fillMaxWidth()) {
    Text(
      text = title.uppercase(),
      style = MaterialTheme.typography.labelSmall.copy(
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.8.sp,
      ),
      color = MaterialTheme.colorScheme.primary,
      modifier = Modifier.padding(start = 8.dp, bottom = 8.dp),
    )
    Surface(
      shape = RoundedCornerShape(20.dp),
      color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (colors.isDark) 0.55f else 0.72f),
      border = if (colors.keyBorderWidth > 0.dp) {
        BorderStroke(colors.keyBorderWidth, colors.keyHairline)
      } else {
        null
      },
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(vertical = 8.dp),
        content = content,
      )
    }
  }
}

@Composable
private fun AppearanceModeSelector(
  selected: AppearanceMode,
  onSelect: (AppearanceMode) -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = CalculatorTheme.colors
  val options = listOf(
    Triple(AppearanceMode.DEVICE, stringResource(R.string.appearance_device), Icons.Outlined.SettingsBrightness),
    Triple(AppearanceMode.LIGHT, stringResource(R.string.appearance_light), Icons.Outlined.LightMode),
    Triple(AppearanceMode.DARK, stringResource(R.string.appearance_dark), Icons.Outlined.DarkMode),
  )

  Surface(
    shape = RoundedCornerShape(14.dp),
    color = MaterialTheme.colorScheme.surface,
    border = if (colors.keyBorderWidth > 0.dp) {
      BorderStroke(colors.keyBorderWidth, colors.keyHairline)
    } else {
      null
    },
    modifier = modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(4.dp),
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      options.forEach { (mode, label, icon) ->
        val isSelected = mode == selected
        Surface(
          modifier = Modifier
            .weight(1f)
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(10.dp))
            .clickable(role = Role.RadioButton) { onSelect(mode) }
            .semantics { this.selected = isSelected }
            .testTag("appearance_mode_${mode.name.lowercase()}"),
          shape = RoundedCornerShape(10.dp),
          color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 6.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
          ) {
            Icon(
              imageVector = icon,
              contentDescription = null,
              tint = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
              text = label,
              style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
              ),
              color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun ThemePreviewCard(
  themeId: ThemeId,
  isDark: Boolean,
  dynamicColor: Boolean,
  isSelected: Boolean,
  onClick: () -> Unit,
) {
  val context = LocalContext.current
  val previewBundle = remember(themeId, isDark, dynamicColor, context) {
    resolveThemeBundle(themeId, isDark, dynamicColor, context)
  }
  val previewFont = displayFontFor(themeId)
  val nameRes = when (themeId) {
    ThemeId.DITHERING -> R.string.theme_dithering
    ThemeId.GLASS -> R.string.theme_glass
    ThemeId.NOTHING -> R.string.theme_nothing
    ThemeId.PIXEL -> R.string.theme_pixel
    ThemeId.MINIMAL -> R.string.theme_minimal
  }
  val descRes = when (themeId) {
    ThemeId.DITHERING -> R.string.theme_dithering_desc
    ThemeId.GLASS -> R.string.theme_glass_desc
    ThemeId.NOTHING -> R.string.theme_nothing_desc
    ThemeId.PIXEL -> R.string.theme_pixel_desc
    ThemeId.MINIMAL -> R.string.theme_minimal_desc
  }
  val selectedDesc = stringResource(R.string.cd_theme_selected)
  val title = stringResource(nameRes)
  val desc = stringResource(descRes)
  val cardShape = RoundedCornerShape(16.dp)
  val keyRadius = (previewBundle.extended.keyCornerRadius * 0.26f).coerceIn(3.dp, 8.dp)

  Surface(
    modifier = Modifier
      .width(126.dp)
      .clip(cardShape)
      .clickable(role = Role.RadioButton, onClick = onClick)
      .semantics {
        selected = isSelected
        contentDescription = if (isSelected) "$title, $desc, $selectedDesc" else "$title, $desc"
      }
      .testTag("theme_card_${themeId.name.lowercase()}"),
    shape = cardShape,
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(
      width = if (isSelected) 2.dp else 1.dp,
      color = if (isSelected) MaterialTheme.colorScheme.primary else CalculatorTheme.colors.dividerSubtle,
    ),
  ) {
    Column(modifier = Modifier.padding(8.dp)) {
      // Miniature live theme swatch using the target theme's real palette & backdrop
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(82.dp)
          .clip(RoundedCornerShape(10.dp))
          .calculatorBackdrop(previewBundle.extended, previewBundle.colorScheme.background)
          .padding(8.dp),
      ) {
        Column(
          modifier = Modifier.fillMaxSize(),
          verticalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Box(
              modifier = Modifier
                .size(6.dp)
                .background(previewBundle.colorScheme.primary, CircleShape),
            )
            Text(
              text = "42",
              style = MaterialTheme.typography.labelLarge.copy(
                fontFamily = previewFont,
                fontWeight = FontWeight.SemiBold,
              ),
              color = previewBundle.colorScheme.onBackground,
            )
          }

          // Miniature 2×3 keypad preview
          Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Box(
                modifier = Modifier
                  .weight(1f)
                  .height(14.dp)
                  .background(previewBundle.extended.functionKeySurface, RoundedCornerShape(keyRadius)),
              )
              Box(
                modifier = Modifier
                  .weight(1f)
                  .height(14.dp)
                  .background(previewBundle.extended.digitKeySurface, RoundedCornerShape(keyRadius)),
              )
              Box(
                modifier = Modifier
                  .weight(1f)
                  .height(14.dp)
                  .background(previewBundle.extended.operatorKeySurface, RoundedCornerShape(keyRadius)),
              )
            }
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Box(
                modifier = Modifier
                  .weight(1f)
                  .height(14.dp)
                  .background(previewBundle.extended.digitKeySurface, RoundedCornerShape(keyRadius)),
              )
              Box(
                modifier = Modifier
                  .weight(1f)
                  .height(14.dp)
                  .background(previewBundle.extended.digitKeySurface, RoundedCornerShape(keyRadius)),
              )
              Box(
                modifier = Modifier
                  .weight(1f)
                  .height(14.dp)
                  .background(previewBundle.extended.accentKeySurface, RoundedCornerShape(keyRadius)),
              )
            }
          }
        }

        if (isSelected) {
          Box(
            modifier = Modifier
              .align(Alignment.TopEnd)
              .size(18.dp)
              .background(MaterialTheme.colorScheme.primary, CircleShape),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Outlined.Check,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onPrimary,
              modifier = Modifier.size(12.dp),
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(8.dp))
      Text(
        text = title,
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = desc,
        style = MaterialTheme.typography.labelSmall,
        color = CalculatorTheme.colors.displayTertiary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun <T> SegmentedOptionRow(
  options: List<Pair<T, String>>,
  selected: T,
  onSelect: (T) -> Unit,
  testTagPrefix: String,
  fillWidth: Boolean = false,
) {
  val colors = CalculatorTheme.colors
  Surface(
    shape = RoundedCornerShape(12.dp),
    color = MaterialTheme.colorScheme.surface,
    border = if (colors.keyBorderWidth > 0.dp) {
      BorderStroke(colors.keyBorderWidth, colors.keyHairline)
    } else {
      null
    },
    modifier = if (fillWidth) Modifier.fillMaxWidth() else Modifier,
  ) {
    Row(
      modifier = Modifier.padding(3.dp),
      horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
      options.forEach { (value, label) ->
        val isSelected = value == selected
        val chipModifier = if (fillWidth) Modifier.weight(1f) else Modifier
        Surface(
          modifier = chipModifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(9.dp))
            .clickable(role = Role.RadioButton) { onSelect(value) }
            .semantics { this.selected = isSelected }
            .testTag("${testTagPrefix}${value.toString().lowercase()}"),
          shape = RoundedCornerShape(9.dp),
          color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
        ) {
          Box(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = label,
              style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
              ),
              color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun SettingsToggleRow(
  title: String,
  subtitle: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  testTag: String,
  enabled: Boolean = true,
) {
  val colors = CalculatorTheme.colors
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clickable(enabled = enabled, role = Role.Switch) { onCheckedChange(!checked) }
      .alpha(if (enabled) 1f else 0.5f)
      .padding(horizontal = 16.dp, vertical = 10.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = title,
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Spacer(modifier = Modifier.height(2.dp))
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = colors.displaySecondary,
      )
    }
    Spacer(modifier = Modifier.width(12.dp))
    Switch(
      checked = checked,
      onCheckedChange = if (enabled) onCheckedChange else null,
      enabled = enabled,
      colors = SwitchDefaults.colors(
        checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
        checkedTrackColor = MaterialTheme.colorScheme.primary,
      ),
      modifier = Modifier.testTag(testTag),
    )
  }
}
