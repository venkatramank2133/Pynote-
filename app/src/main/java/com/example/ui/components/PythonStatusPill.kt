package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.python.PythonEngineState
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberRun
import com.example.ui.theme.CoralContainer
import com.example.ui.theme.CoralDelete
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldNeon

@Composable
fun PythonStatusPill(
  state: PythonEngineState,
  onRetry: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val bgColor by
    animateColorAsState(
      targetValue =
        when (state) {
          PythonEngineState.Loading -> AmberContainer
          PythonEngineState.Ready -> EmeraldContainer
          is PythonEngineState.Error -> CoralContainer
        },
      label = "status_bg",
    )
  val accentColor by
    animateColorAsState(
      targetValue =
        when (state) {
          PythonEngineState.Loading -> AmberRun
          PythonEngineState.Ready -> EmeraldNeon
          is PythonEngineState.Error -> CoralDelete
        },
      label = "status_accent",
    )

  Surface(
    modifier =
      modifier
        .minimumInteractiveComponentSize()
        .testTag("python_status_pill")
        .then(
          if (state is PythonEngineState.Error) {
            Modifier.clickable(
              onClickLabel = stringResource(R.string.cd_reload_python),
              onClick = onRetry,
            )
          } else {
            Modifier
          }
        ),
    shape = RoundedCornerShape(999.dp),
    color = bgColor,
    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      when (state) {
        PythonEngineState.Loading -> {
          CircularProgressIndicator(
            modifier = Modifier.size(14.dp),
            strokeWidth = 2.dp,
            color = accentColor,
          )
          Text(
            text = stringResource(R.string.python_status_loading),
            style = MaterialTheme.typography.labelSmall,
            color = accentColor,
            fontWeight = FontWeight.SemiBold,
          )
        }
        PythonEngineState.Ready -> {
          Icon(
            imageVector = Icons.Rounded.CheckCircle,
            contentDescription = null,
            tint = accentColor,
            modifier = Modifier.size(15.dp),
          )
          Text(
            text = stringResource(R.string.python_status_ready),
            style = MaterialTheme.typography.labelSmall,
            color = accentColor,
            fontWeight = FontWeight.SemiBold,
          )
        }
        is PythonEngineState.Error -> {
          Icon(
            imageVector = Icons.Rounded.Refresh,
            contentDescription = stringResource(R.string.cd_reload_python),
            tint = accentColor,
            modifier = Modifier.size(15.dp),
          )
          Text(
            text = stringResource(R.string.python_status_error),
            style = MaterialTheme.typography.labelSmall,
            color = accentColor,
            fontWeight = FontWeight.SemiBold,
          )
        }
      }
    }
  }
}
