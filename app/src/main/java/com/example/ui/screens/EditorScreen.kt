package com.example.ui.screens

import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FindReplace
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.NoteType
import com.example.ui.components.PythonStatusPill
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberRun
import com.example.ui.theme.BorderEmerald
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CoralContainer
import com.example.ui.theme.CoralDelete
import com.example.ui.theme.CyanContainer
import com.example.ui.theme.CyanElectric
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldNeon
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.PlusJakartaSansFontFamily
import com.example.ui.theme.TerminalBg
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.EditorUiState
import com.example.ui.viewmodel.EditorViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorScreen(
  viewModel: EditorViewModel,
  onNavigateBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val snackbarHostState = remember { SnackbarHostState() }
  val scope = rememberCoroutineScope()
  val context = LocalContext.current
  @Suppress("DEPRECATION")
  val clipboardManager = LocalClipboardManager.current
  val editorFocusRequester = remember { FocusRequester() }

  var showDeleteDialog by remember { mutableStateOf(false) }
  var showRenameDialog by remember { mutableStateOf(false) }

  val savedMsg = stringResource(R.string.msg_saved)
  val exportedMsg = stringResource(R.string.msg_exported)
  val exportFailedMsg = stringResource(R.string.msg_export_failed)
  val pythonNotReadyMsg = stringResource(R.string.msg_python_not_ready)

  LaunchedEffect(uiState.isLoaded, uiState.isMissing) {
    if (uiState.isLoaded && uiState.isMissing) {
      onNavigateBack()
    }
  }

  BackHandler {
    viewModel.saveNote(onSaved = { onNavigateBack() })
  }

  val exportLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
      if (uri != null) {
        try {
          context.contentResolver.openOutputStream(uri)?.use { stream ->
            stream.write(uiState.contentField.text.toByteArray(Charsets.UTF_8))
          }
          scope.launch { snackbarHostState.showSnackbar(exportedMsg) }
        } catch (_: Exception) {
          scope.launch { snackbarHostState.showSnackbar(exportFailedMsg) }
        }
      }
    }

  Scaffold(
    modifier = modifier.fillMaxSize().imePadding(),
    containerColor = ObsidianBg,
    contentWindowInsets = WindowInsets.safeDrawing,
    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    topBar = {
      TopAppBar(
        colors =
          TopAppBarDefaults.topAppBarColors(
            containerColor = ObsidianSurface,
            titleContentColor = TextPrimary,
          ),
        navigationIcon = {
          IconButton(
            onClick = { viewModel.saveNote(onSaved = { onNavigateBack() }) },
            modifier = Modifier.testTag("editor_back_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
              contentDescription = stringResource(R.string.cd_back),
              tint = TextPrimary,
            )
          }
        },
        title = {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier =
              Modifier.minimumInteractiveComponentSize()
                .clickable { showRenameDialog = true }
                .testTag("editor_title_button"),
          ) {
            Surface(
              shape = RoundedCornerShape(6.dp),
              color =
                if (uiState.noteType == NoteType.CODE) EmeraldContainer else CyanContainer,
            ) {
              Text(
                text = if (uiState.noteType == NoteType.CODE) ".PY" else "TXT",
                style = MaterialTheme.typography.labelSmall,
                color = if (uiState.noteType == NoteType.CODE) EmeraldNeon else CyanElectric,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
              )
            }
            Text(
              text = uiState.title.ifBlank { "Untitled" },
              style = MaterialTheme.typography.titleLarge,
              color = EmeraldNeon,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f, fill = false),
            )
            Icon(
              imageVector = Icons.Rounded.Edit,
              contentDescription = stringResource(R.string.cd_rename_note),
              tint = TextSecondary,
              modifier = Modifier.size(16.dp),
            )
          }
        },
        actions = {
          IconButton(
            onClick = viewModel::toggleFindPanel,
            modifier = Modifier.testTag("toggle_find_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.FindReplace,
              contentDescription = stringResource(R.string.cd_find_replace),
              tint = if (uiState.isFindPanelVisible) CyanElectric else TextSecondary,
            )
          }
          IconButton(
            onClick = {
              val shareIntent =
                Intent(Intent.ACTION_SEND).apply {
                  type = "text/plain"
                  putExtra(Intent.EXTRA_SUBJECT, uiState.title)
                  putExtra(Intent.EXTRA_TEXT, uiState.contentField.text)
                }
              context.startActivity(Intent.createChooser(shareIntent, uiState.title))
            },
            modifier = Modifier.testTag("share_note_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Share,
              contentDescription = stringResource(R.string.action_share),
              tint = TextSecondary,
            )
          }
        },
      )
    },
  ) { innerPadding ->
    Box(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      Column(
        modifier =
          Modifier.fillMaxSize()
            .widthIn(max = 820.dp)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        AnimatedVisibility(visible = uiState.isFindPanelVisible) {
          FindReplacePanel(
            uiState = uiState,
            onFindInCodeChange = viewModel::onFindInCodeQueryChange,
            onFindPrev = {
              if (viewModel.findPrev() != null) {
                editorFocusRequester.requestFocus()
              }
            },
            onFindNext = {
              if (viewModel.findNext() != null) {
                editorFocusRequester.requestFocus()
              }
            },
            onFindTargetChange = viewModel::onFindTargetChange,
            onReplaceWithChange = viewModel::onReplaceWithChange,
            onReplaceAll = {
              val count = viewModel.replaceAll()
              val msg =
                if (count > 0) context.getString(R.string.msg_replaced, count)
                else context.getString(R.string.find_count_none)
              scope.launch { snackbarHostState.showSnackbar(msg) }
            },
          )
        }

        CodeEditorSurface(
          uiState = uiState,
          focusRequester = editorFocusRequester,
          onContentChange = viewModel::onContentChange,
          onRetryPython = viewModel::reloadPython,
          modifier = Modifier.weight(1f),
        )

        EditorActionBar(
          isRunning = uiState.isRunning,
          onSave = {
            viewModel.saveNote(
              onSaved = { scope.launch { snackbarHostState.showSnackbar(savedMsg) } }
            )
          },
          onRun = {
            viewModel.runPythonCode(
              onEngineNotReady = {
                scope.launch { snackbarHostState.showSnackbar(pythonNotReadyMsg) }
              }
            )
          },
          onExport = {
            viewModel.saveNote()
            exportLauncher.launch(viewModel.suggestedExportFilename())
          },
          onDelete = { showDeleteDialog = true },
        )

        OutputConsoleCard(
          uiState = uiState,
          onCopy = {
            val out = uiState.executionOutput
            if (out.isNotEmpty()) {
              clipboardManager.setText(AnnotatedString(out))
              Toast.makeText(context, "Copied output", Toast.LENGTH_SHORT).show()
            }
          },
          onClear = viewModel::clearOutput,
        )
      }
    }
  }

  if (showDeleteDialog) {
    AlertDialog(
      onDismissRequest = { showDeleteDialog = false },
      containerColor = ObsidianSurface,
      titleContentColor = TextPrimary,
      textContentColor = TextSecondary,
      title = { Text(text = stringResource(R.string.dialog_delete_title)) },
      text = {
        Text(text = stringResource(R.string.dialog_delete_message, uiState.title))
      },
      confirmButton = {
        Button(
          onClick = {
            showDeleteDialog = false
            viewModel.deleteNote(onDeleted = onNavigateBack)
          },
          colors =
            ButtonDefaults.buttonColors(
              containerColor = CoralDelete,
              contentColor = Color.White,
            ),
          modifier = Modifier.testTag("confirm_delete_button"),
        ) {
          Text(text = stringResource(R.string.action_confirm_delete))
        }
      },
      dismissButton = {
        TextButton(
          onClick = { showDeleteDialog = false },
          modifier = Modifier.testTag("cancel_delete_button"),
        ) {
          Text(text = stringResource(R.string.action_cancel), color = TextSecondary)
        }
      },
    )
  }

  if (showRenameDialog) {
    RenameAndTypeDialog(
      initialTitle = uiState.title,
      initialType = uiState.noteType,
      onDismiss = { showRenameDialog = false },
      onConfirm = { updatedTitle, updatedType ->
        viewModel.onTitleChange(updatedTitle)
        viewModel.onNoteTypeChange(updatedType)
        viewModel.saveNote()
        showRenameDialog = false
      },
    )
  }
}

@Composable
private fun FindReplacePanel(
  uiState: EditorUiState,
  onFindInCodeChange: (String) -> Unit,
  onFindPrev: () -> Unit,
  onFindNext: () -> Unit,
  onFindTargetChange: (String) -> Unit,
  onReplaceWithChange: (String) -> Unit,
  onReplaceAll: () -> Unit,
) {
  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(14.dp),
    color = ObsidianSurface,
    border = BorderStroke(1.dp, CyanElectric.copy(alpha = 0.4f)),
  ) {
    Column(
      modifier = Modifier.padding(10.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        OutlinedTextField(
          value = uiState.findInCodeQuery,
          onValueChange = onFindInCodeChange,
          modifier = Modifier.weight(1f).testTag("find_in_code_input"),
          singleLine = true,
          placeholder = {
            Text(
              text = stringResource(R.string.find_in_code_hint),
              color = TextMuted,
              fontSize = 13.sp,
            )
          },
          shape = RoundedCornerShape(10.dp),
          colors =
            OutlinedTextFieldDefaults.colors(
              focusedContainerColor = ObsidianSurfaceHigh,
              unfocusedContainerColor = ObsidianSurfaceHigh,
              focusedBorderColor = AmberRun,
              unfocusedBorderColor = BorderSubtle,
              focusedTextColor = TextPrimary,
              unfocusedTextColor = TextPrimary,
              cursorColor = AmberRun,
            ),
        )

        OutlinedButton(
          onClick = onFindPrev,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("find_prev_button"),
          shape = RoundedCornerShape(10.dp),
          contentPadding = PaddingValues(horizontal = 10.dp),
          border = BorderStroke(1.dp, AmberRun.copy(alpha = 0.6f)),
          colors = ButtonDefaults.outlinedButtonColors(contentColor = AmberRun),
        ) {
          Text(text = stringResource(R.string.action_find_prev), fontSize = 12.sp)
        }

        Button(
          onClick = onFindNext,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("find_next_button"),
          shape = RoundedCornerShape(10.dp),
          contentPadding = PaddingValues(horizontal = 12.dp),
          colors =
            ButtonDefaults.buttonColors(
              containerColor = CyanElectric,
              contentColor = ObsidianBg,
            ),
        ) {
          Text(
            text = stringResource(R.string.action_find_next),
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
          )
        }
      }

      val matchLabel =
        when {
          uiState.findInCodeQuery.isEmpty() -> stringResource(R.string.find_count_idle)
          uiState.matchRanges.isEmpty() -> stringResource(R.string.find_count_none)
          else ->
            stringResource(
              R.string.find_count_matched,
              uiState.matchRanges.size,
              uiState.activeMatchIndex + 1,
            )
        }
      val matchColor =
        when {
          uiState.findInCodeQuery.isEmpty() -> AmberRun
          uiState.matchRanges.isEmpty() -> CoralDelete
          else -> EmeraldNeon
        }

      Text(
        text = matchLabel,
        style = MaterialTheme.typography.labelSmall,
        color = matchColor,
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        OutlinedTextField(
          value = uiState.findTarget,
          onValueChange = onFindTargetChange,
          modifier = Modifier.weight(1f).testTag("replace_target_input"),
          singleLine = true,
          placeholder = {
            Text(
              text = stringResource(R.string.find_replace_target_hint),
              color = TextMuted,
              fontSize = 12.sp,
            )
          },
          shape = RoundedCornerShape(10.dp),
          colors =
            OutlinedTextFieldDefaults.colors(
              focusedContainerColor = ObsidianSurfaceHigh,
              unfocusedContainerColor = ObsidianSurfaceHigh,
              focusedBorderColor = CyanElectric,
              unfocusedBorderColor = BorderSubtle,
              focusedTextColor = TextPrimary,
              unfocusedTextColor = TextPrimary,
            ),
        )

        OutlinedTextField(
          value = uiState.replaceWith,
          onValueChange = onReplaceWithChange,
          modifier = Modifier.weight(1f).testTag("replace_value_input"),
          singleLine = true,
          placeholder = {
            Text(
              text = stringResource(R.string.find_replace_value_hint),
              color = TextMuted,
              fontSize = 12.sp,
            )
          },
          shape = RoundedCornerShape(10.dp),
          colors =
            OutlinedTextFieldDefaults.colors(
              focusedContainerColor = ObsidianSurfaceHigh,
              unfocusedContainerColor = ObsidianSurfaceHigh,
              focusedBorderColor = CyanElectric,
              unfocusedBorderColor = BorderSubtle,
              focusedTextColor = TextPrimary,
              unfocusedTextColor = TextPrimary,
            ),
        )

        Button(
          onClick = onReplaceAll,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("replace_all_button"),
          shape = RoundedCornerShape(10.dp),
          contentPadding = PaddingValues(horizontal = 12.dp),
          colors =
            ButtonDefaults.buttonColors(
              containerColor = CyanContainer,
              contentColor = CyanElectric,
            ),
        ) {
          Text(
            text = stringResource(R.string.action_replace_all),
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
          )
        }
      }
    }
  }
}

@Composable
private fun CodeEditorSurface(
  uiState: EditorUiState,
  focusRequester: FocusRequester,
  onContentChange: (androidx.compose.ui.text.input.TextFieldValue) -> Unit,
  onRetryPython: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val isCode = uiState.noteType == NoteType.CODE
  val lineCount = remember(uiState.contentField.text) {
    if (uiState.contentField.text.isEmpty()) 1 else uiState.contentField.text.count { it == '\n' } + 1
  }
  val customSelectionColors = remember {
    TextSelectionColors(
      handleColor = EmeraldNeon,
      backgroundColor = EmeraldNeon.copy(alpha = 0.28f),
    )
  }
  val scrollState = rememberScrollState()

  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(16.dp),
    color = if (isCode) TerminalBg else ObsidianSurface,
    border = BorderStroke(1.dp, if (isCode) BorderEmerald else BorderSubtle),
  ) {
    Column(modifier = Modifier.fillMaxSize()) {
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .background(ObsidianSurfaceHigh)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "$lineCount lines • ${uiState.contentField.text.length} chars",
          style = MaterialTheme.typography.labelSmall,
          color = TextSecondary,
        )
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = if (uiState.hasUnsavedChanges) "● Unsaved" else "✓ Saved",
            style = MaterialTheme.typography.labelSmall,
            color = if (uiState.hasUnsavedChanges) AmberRun else EmeraldNeon,
          )
          PythonStatusPill(state = uiState.pythonEngineState, onRetry = onRetryPython)
        }
      }

      Box(
        modifier =
          Modifier.weight(1f)
            .fillMaxWidth()
            .verticalScroll(scrollState)
            .padding(12.dp)
      ) {
        Row(modifier = Modifier.fillMaxWidth()) {
          if (isCode) {
            val gutterText = remember(lineCount) {
              (1..lineCount).joinToString("\n")
            }
            Text(
              text = gutterText,
              style =
                TextStyle(
                  fontFamily = JetBrainsMonoFontFamily,
                  fontSize = 13.sp,
                  lineHeight = 20.sp,
                  color = TextMuted,
                ),
              modifier = Modifier.padding(end = 10.dp),
            )
          }

          CompositionLocalProvider(LocalTextSelectionColors provides customSelectionColors) {
            Box(modifier = Modifier.weight(1f)) {
              if (uiState.contentField.text.isEmpty()) {
                Text(
                  text =
                    stringResource(
                      if (isCode) R.string.editor_placeholder_code else R.string.editor_placeholder_text
                    ),
                  style =
                    TextStyle(
                      fontFamily = if (isCode) JetBrainsMonoFontFamily else PlusJakartaSansFontFamily,
                      fontSize = if (isCode) 13.5.sp else 15.sp,
                      lineHeight = if (isCode) 20.sp else 22.sp,
                      color = TextMuted,
                    ),
                )
              }

              BasicTextField(
                value = uiState.contentField,
                onValueChange = onContentChange,
                modifier =
                  Modifier.fillMaxWidth()
                    .heightIn(min = 240.dp)
                    .focusRequester(focusRequester)
                    .testTag("editor_text_field"),
                textStyle =
                  TextStyle(
                    fontFamily = if (isCode) JetBrainsMonoFontFamily else PlusJakartaSansFontFamily,
                    fontSize = if (isCode) 13.5.sp else 15.sp,
                    lineHeight = if (isCode) 20.sp else 22.sp,
                    color = if (isCode) EmeraldNeon else TextPrimary,
                  ),
                cursorBrush = SolidColor(EmeraldNeon),
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun EditorActionBar(
  isRunning: Boolean,
  onSave: () -> Unit,
  onRun: () -> Unit,
  onExport: () -> Unit,
  onDelete: () -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Button(
      onClick = onSave,
      modifier = Modifier.weight(1f).height(48.dp).testTag("save_note_button"),
      shape = RoundedCornerShape(12.dp),
      contentPadding = PaddingValues(horizontal = 8.dp),
      colors =
        ButtonDefaults.buttonColors(
          containerColor = EmeraldNeon,
          contentColor = ObsidianBg,
        ),
    ) {
      Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
      Spacer(Modifier.width(4.dp))
      Text(
        text = stringResource(R.string.action_save),
        fontWeight = FontWeight.Bold,
        fontSize = 13.sp,
        maxLines = 1,
      )
    }

    Button(
      onClick = onRun,
      enabled = !isRunning,
      modifier = Modifier.weight(1f).height(48.dp).testTag("run_python_button"),
      shape = RoundedCornerShape(12.dp),
      contentPadding = PaddingValues(horizontal = 8.dp),
      colors =
        ButtonDefaults.buttonColors(
          containerColor = AmberRun,
          contentColor = ObsidianBg,
          disabledContainerColor = AmberContainer,
          disabledContentColor = AmberRun,
        ),
    ) {
      if (isRunning) {
        CircularProgressIndicator(
          modifier = Modifier.size(16.dp),
          strokeWidth = 2.dp,
          color = AmberRun,
        )
      } else {
        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
      }
      Spacer(Modifier.width(4.dp))
      Text(
        text = stringResource(R.string.action_run),
        fontWeight = FontWeight.Bold,
        fontSize = 13.sp,
        maxLines = 1,
      )
    }

    Button(
      onClick = onExport,
      modifier = Modifier.weight(1f).height(48.dp).testTag("export_note_button"),
      shape = RoundedCornerShape(12.dp),
      contentPadding = PaddingValues(horizontal = 8.dp),
      colors =
        ButtonDefaults.buttonColors(
          containerColor = CyanElectric,
          contentColor = ObsidianBg,
        ),
    ) {
      Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
      Spacer(Modifier.width(4.dp))
      Text(
        text = stringResource(R.string.action_export),
        fontWeight = FontWeight.Bold,
        fontSize = 13.sp,
        maxLines = 1,
      )
    }

    Button(
      onClick = onDelete,
      modifier = Modifier.weight(1f).height(48.dp).testTag("delete_note_button"),
      shape = RoundedCornerShape(12.dp),
      contentPadding = PaddingValues(horizontal = 8.dp),
      colors =
        ButtonDefaults.buttonColors(
          containerColor = CoralContainer,
          contentColor = CoralDelete,
        ),
    ) {
      Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
      Spacer(Modifier.width(4.dp))
      Text(
        text = stringResource(R.string.action_delete),
        fontWeight = FontWeight.Bold,
        fontSize = 13.sp,
        maxLines = 1,
      )
    }
  }
}

@Composable
private fun OutputConsoleCard(
  uiState: EditorUiState,
  onCopy: () -> Unit,
  onClear: () -> Unit,
) {
  val borderColor =
    when {
      uiState.executionIsError -> CoralDelete.copy(alpha = 0.65f)
      uiState.hasExecutedOnce -> BorderEmerald
      else -> BorderSubtle
    }
  val consoleScroll = rememberScrollState()

  Surface(
    modifier = Modifier.fillMaxWidth().testTag("output_console_card"),
    shape = RoundedCornerShape(14.dp),
    color = TerminalBg,
    border = BorderStroke(1.dp, borderColor),
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .background(ObsidianSurfaceHigh)
            .padding(horizontal = 12.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.Terminal,
            contentDescription = null,
            tint = if (uiState.executionIsError) CoralDelete else EmeraldNeon,
            modifier = Modifier.size(16.dp),
          )
          Text(
            text = stringResource(R.string.output_header),
            style = MaterialTheme.typography.labelLarge,
            color = TextPrimary,
          )
          if (uiState.hasExecutedOnce && !uiState.isRunning) {
            Text(
              text = "${uiState.executionDurationMs} ms",
              style = MaterialTheme.typography.labelSmall,
              color = TextMuted,
            )
          }
        }

        Row {
          IconButton(
            onClick = onCopy,
            enabled = uiState.executionOutput.isNotEmpty(),
            modifier = Modifier.size(36.dp).testTag("copy_output_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.ContentCopy,
              contentDescription = stringResource(R.string.cd_copy_output),
              tint = if (uiState.executionOutput.isNotEmpty()) TextSecondary else TextMuted,
              modifier = Modifier.size(16.dp),
            )
          }
          IconButton(
            onClick = onClear,
            enabled = uiState.hasExecutedOnce,
            modifier = Modifier.size(36.dp).testTag("clear_output_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Clear,
              contentDescription = stringResource(R.string.cd_clear_output),
              tint = if (uiState.hasExecutedOnce) TextSecondary else TextMuted,
              modifier = Modifier.size(16.dp),
            )
          }
        }
      }

      Box(
        modifier =
          Modifier.fillMaxWidth()
            .heightIn(min = 68.dp, max = 160.dp)
            .verticalScroll(consoleScroll)
            .padding(12.dp)
      ) {
        val textToShow =
          when {
            uiState.isRunning -> stringResource(R.string.output_running)
            !uiState.hasExecutedOnce -> stringResource(R.string.output_placeholder)
            uiState.executionOutput.isEmpty() -> stringResource(R.string.output_empty)
            else -> uiState.executionOutput
          }
        val textColor =
          when {
            uiState.isRunning -> AmberRun
            !uiState.hasExecutedOnce -> TextMuted
            uiState.executionIsError -> CoralDelete
            uiState.executionOutput.isEmpty() -> TextSecondary
            else -> EmeraldNeon
          }

        Text(
          text = textToShow,
          style =
            TextStyle(
              fontFamily = JetBrainsMonoFontFamily,
              fontSize = 13.sp,
              lineHeight = 19.sp,
              color = textColor,
            ),
          modifier = Modifier.testTag("output_console_text"),
        )
      }
    }
  }
}

@Composable
private fun RenameAndTypeDialog(
  initialTitle: String,
  initialType: NoteType,
  onDismiss: () -> Unit,
  onConfirm: (String, NoteType) -> Unit,
) {
  var titleDraft by remember { mutableStateOf(initialTitle) }
  var typeDraft by remember { mutableStateOf(initialType) }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = ObsidianSurface,
    titleContentColor = TextPrimary,
    title = { Text(text = "Note Settings") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(
          value = titleDraft,
          onValueChange = { titleDraft = it },
          singleLine = true,
          label = { Text("Title") },
          modifier = Modifier.fillMaxWidth().testTag("rename_title_input"),
          colors =
            OutlinedTextFieldDefaults.colors(
              focusedContainerColor = ObsidianSurfaceHigh,
              unfocusedContainerColor = ObsidianSurfaceHigh,
              focusedBorderColor = EmeraldNeon,
              unfocusedBorderColor = BorderSubtle,
              focusedTextColor = TextPrimary,
              unfocusedTextColor = TextPrimary,
            ),
        )

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          FilterChip(
            selected = typeDraft == NoteType.TEXT,
            onClick = { typeDraft = NoteType.TEXT },
            modifier = Modifier.weight(1f),
            label = { Text(stringResource(R.string.note_type_text)) },
            leadingIcon = {
              Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(16.dp))
            },
            colors =
              FilterChipDefaults.filterChipColors(
                selectedContainerColor = CyanContainer,
                selectedLabelColor = CyanElectric,
              ),
          )
          FilterChip(
            selected = typeDraft == NoteType.CODE,
            onClick = { typeDraft = NoteType.CODE },
            modifier = Modifier.weight(1f),
            label = { Text(stringResource(R.string.note_type_code)) },
            leadingIcon = {
              Icon(Icons.Rounded.Code, contentDescription = null, modifier = Modifier.size(16.dp))
            },
            colors =
              FilterChipDefaults.filterChipColors(
                selectedContainerColor = EmeraldContainer,
                selectedLabelColor = EmeraldNeon,
              ),
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = { onConfirm(titleDraft.trim().ifEmpty { initialTitle }, typeDraft) },
        colors =
          ButtonDefaults.buttonColors(
            containerColor = EmeraldNeon,
            contentColor = ObsidianBg,
          ),
        modifier = Modifier.testTag("confirm_rename_button"),
      ) {
        Text("Apply")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text(stringResource(R.string.action_cancel), color = TextSecondary)
      }
    },
  )
}
