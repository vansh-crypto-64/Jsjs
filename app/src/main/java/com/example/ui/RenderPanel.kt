package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.ExportFormat
import com.example.model.RenderResolution
import com.example.ui.theme.NovaBlue
import com.example.ui.theme.StudioBgDeep
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioPanelDark
import com.example.ui.theme.StudioPanelMid
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun RenderPanel(
  resolution: RenderResolution,
  format: ExportFormat,
  onSelectResolution: (RenderResolution) -> Unit,
  onSelectFormat: (ExportFormat) -> Unit,
  onRenderClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var showResMenu by remember { mutableStateOf(false) }
  var showFmtMenu by remember { mutableStateOf(false) }

  Column(
    modifier =
      modifier
        .width(236.dp)
        .background(StudioPanelDark)
        .border(1.dp, StudioBorder)
        .padding(10.dp),
    verticalArrangement = Arrangement.spacedBy(7.dp),
  ) {
    // Big bright blue Render CTA button matching screenshot
    Row(
      modifier =
        Modifier.fillMaxWidth()
          .height(34.dp)
          .clip(RoundedCornerShape(6.dp))
          .background(NovaBlue)
          .clickable(onClick = onRenderClick)
          .testTag("render_cta_button"),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
    ) {
      Icon(
        imageVector = Icons.Rounded.PlayArrow,
        contentDescription = null,
        tint = Color.White,
        modifier = Modifier.size(18.dp),
      )
      Spacer(Modifier.width(4.dp))
      Text(
        text = stringResource(R.string.render_button),
        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
        color = Color.White,
      )
    }

    // Output Resolution dropdown
    Text(
      text = stringResource(R.string.output_resolution_label),
      style = MaterialTheme.typography.bodySmall,
      color = TextSecondary,
    )
    Box {
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(5.dp))
            .background(StudioBgDeep)
            .border(1.dp, StudioBorder, RoundedCornerShape(5.dp))
            .clickable { showResMenu = true }
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(resolution.label, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
        Icon(Icons.Rounded.ArrowDropDown, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(16.dp))
      }
      DropdownMenu(
        expanded = showResMenu,
        onDismissRequest = { showResMenu = false },
        modifier = Modifier.background(StudioPanelMid),
      ) {
        RenderResolution.entries.forEach { res ->
          DropdownMenuItem(
            text = { Text(res.label, color = TextPrimary) },
            onClick = {
              showResMenu = false
              onSelectResolution(res)
            },
          )
        }
      }
    }

    // Format dropdown
    Text(
      text = stringResource(R.string.format_label),
      style = MaterialTheme.typography.bodySmall,
      color = TextSecondary,
    )
    Box {
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(5.dp))
            .background(StudioBgDeep)
            .border(1.dp, StudioBorder, RoundedCornerShape(5.dp))
            .clickable { showFmtMenu = true }
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(format.label, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
        Icon(Icons.Rounded.ArrowDropDown, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(16.dp))
      }
      DropdownMenu(
        expanded = showFmtMenu,
        onDismissRequest = { showFmtMenu = false },
        modifier = Modifier.background(StudioPanelMid),
      ) {
        ExportFormat.entries.forEach { fmt ->
          DropdownMenuItem(
            text = { Text(fmt.label, color = TextPrimary) },
            onClick = {
              showFmtMenu = false
              onSelectFormat(fmt)
            },
          )
        }
      }
    }
  }
}
