package com.example.ui.screens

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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.NoteEntity
import com.example.data.NoteType
import com.example.ui.components.PythonStatusPill
import com.example.ui.theme.BorderEmerald
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CyanContainer
import com.example.ui.theme.CyanElectric
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldNeon
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.HomeViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(
  viewModel: HomeViewModel,
  onOpenNote: (Long) -> Unit,
  modifier: Modifier = Modifier,
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val snackbarHostState = remember { SnackbarHostState() }
  val scope = rememberCoroutineScope()
  val focusManager = LocalFocusManager.current
  val emptyTitleMessage = stringResource(R.string.error_empty_title)

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = ObsidianBg,
    contentWindowInsets = WindowInsets.safeDrawing,
    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
  ) { innerPadding ->
    Box(
      modifier =
        Modifier.fillMaxSize()
          .background(
            Brush.verticalGradient(
              colors = listOf(Color(0xFF0D181E), ObsidianBg, Color(0xFF080C10))
            )
          )
          .padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      LazyColumn(
        modifier = Modifier.fillMaxSize().widthIn(max = 720.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        item(key = "header") {
          HomeHeader(
            pythonState = uiState.pythonEngineState,
            onRetryPython = viewModel::reloadPython,
          )
        }

        item(key = "search_bar") {
          OutlinedTextField(
            value = uiState.searchQuery,
            onValueChange = viewModel::onSearchQueryChange,
            modifier = Modifier.fillMaxWidth().testTag("search_title_input"),
            singleLine = true,
            placeholder = {
              Text(
                text = stringResource(R.string.search_title_hint),
                color = TextMuted,
              )
            },
            leadingIcon = {
              Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = EmeraldNeon,
              )
            },
            trailingIcon = {
              if (uiState.searchQuery.isNotEmpty()) {
                IconButton(
                  onClick = { viewModel.onSearchQueryChange("") },
                  modifier = Modifier.testTag("clear_search_button"),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.cd_clear_search),
                    tint = TextSecondary,
                  )
                }
              }
            },
            shape = RoundedCornerShape(14.dp),
            colors =
              OutlinedTextFieldDefaults.colors(
                focusedContainerColor = ObsidianSurface,
                unfocusedContainerColor = ObsidianSurface,
                focusedBorderColor = EmeraldNeon,
                unfocusedBorderColor = BorderSubtle,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary,
                cursorColor = EmeraldNeon,
              ),
          )
        }

        item(key = "create_card") {
          CreateNoteCard(
            title = uiState.newNoteTitle,
            selectedType = uiState.newNoteType,
            onTitleChange = viewModel::onNewNoteTitleChange,
            onTypeChange = viewModel::onNewNoteTypeChange,
            onCreateClick = {
              focusManager.clearFocus()
              viewModel.createNewNote(
                onSuccess = onOpenNote,
                onEmptyTitle = {
                  scope.launch { snackbarHostState.showSnackbar(emptyTitleMessage) }
                },
              )
            },
          )
        }

        item(key = "list_header") {
          Row(
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text =
                stringResource(
                  R.string.notes_page_header,
                  uiState.currentPage,
                  uiState.totalPages,
                ),
              style = MaterialTheme.typography.titleLarge,
              color = TextPrimary,
            )
            Text(
              text = stringResource(R.string.notes_total_summary, uiState.totalFilteredCount),
              style = MaterialTheme.typography.labelSmall,
              color = TextSecondary,
            )
          }
        }

        if (uiState.pagedNotes.isEmpty()) {
          item(key = "empty_state") {
            EmptyNotesCard(
              isSearching = uiState.searchQuery.isNotBlank(),
              showStarterAction = uiState.totalAllNotesCount == 0 && uiState.searchQuery.isBlank(),
              onCreateStarter = { viewModel.createStarterSample(onSuccess = onOpenNote) },
              onClearSearch = { viewModel.onSearchQueryChange("") },
            )
          }
        } else {
          items(items = uiState.pagedNotes, key = { it.id }) { note ->
            NoteListCard(note = note, onClick = { onOpenNote(note.id) })
          }
        }

        item(key = "pagination_bar") {
          AnimatedVisibility(visible = uiState.totalFilteredCount > 0) {
            PaginationControls(
              currentPage = uiState.currentPage,
              totalPages = uiState.totalPages,
              pageNumbers = uiState.pageNumbers,
              onPageSelected = viewModel::goToPage,
              onPrevPage = viewModel::prevPage,
              onNextPage = viewModel::nextPage,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun HomeHeader(
  pythonState: com.example.python.PythonEngineState,
  onRetryPython: () -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = EmeraldContainer,
        border = BorderStroke(1.dp, EmeraldNeon.copy(alpha = 0.5f)),
        modifier = Modifier.size(46.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = Icons.Rounded.Terminal,
            contentDescription = null,
            tint = EmeraldNeon,
            modifier = Modifier.size(26.dp),
          )
        }
      }
      Column {
        Text(
          text = stringResource(R.string.app_name),
          style = MaterialTheme.typography.headlineLarge,
          color = EmeraldNeon,
        )
        Text(
          text = stringResource(R.string.home_subtitle),
          style = MaterialTheme.typography.bodyMedium,
          color = TextSecondary,
        )
      }
    }

    PythonStatusPill(state = pythonState, onRetry = onRetryPython)
  }
}

@Composable
private fun CreateNoteCard(
  title: String,
  selectedType: NoteType,
  onTitleChange: (String) -> Unit,
  onTypeChange: (NoteType) -> Unit,
  onCreateClick: () -> Unit,
) {
  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(18.dp),
    color = ObsidianSurface,
    border = BorderStroke(1.dp, BorderEmerald),
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        FilterChip(
          selected = selectedType == NoteType.TEXT,
          onClick = { onTypeChange(NoteType.TEXT) },
          modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("type_text_chip"),
          label = {
            Text(
              text = stringResource(R.string.note_type_text),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          },
          leadingIcon = {
            Icon(
              imageVector = Icons.Rounded.Description,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
          },
          colors =
            FilterChipDefaults.filterChipColors(
              selectedContainerColor = CyanContainer,
              selectedLabelColor = CyanElectric,
              selectedLeadingIconColor = CyanElectric,
              containerColor = ObsidianSurfaceHigh,
              labelColor = TextSecondary,
              iconColor = TextSecondary,
            ),
          border =
            FilterChipDefaults.filterChipBorder(
              enabled = true,
              selected = selectedType == NoteType.TEXT,
              selectedBorderColor = CyanElectric.copy(alpha = 0.6f),
              borderColor = BorderSubtle,
            ),
        )

        FilterChip(
          selected = selectedType == NoteType.CODE,
          onClick = { onTypeChange(NoteType.CODE) },
          modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("type_code_chip"),
          label = {
            Text(
              text = stringResource(R.string.note_type_code),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          },
          leadingIcon = {
            Icon(
              imageVector = Icons.Rounded.Code,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
          },
          colors =
            FilterChipDefaults.filterChipColors(
              selectedContainerColor = EmeraldContainer,
              selectedLabelColor = EmeraldNeon,
              selectedLeadingIconColor = EmeraldNeon,
              containerColor = ObsidianSurfaceHigh,
              labelColor = TextSecondary,
              iconColor = TextSecondary,
            ),
          border =
            FilterChipDefaults.filterChipBorder(
              enabled = true,
              selected = selectedType == NoteType.CODE,
              selectedBorderColor = EmeraldNeon.copy(alpha = 0.6f),
              borderColor = BorderSubtle,
            ),
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedTextField(
          value = title,
          onValueChange = onTitleChange,
          modifier = Modifier.weight(1f).testTag("new_note_title_input"),
          singleLine = true,
          placeholder = {
            Text(
              text = stringResource(R.string.new_note_title_hint),
              color = TextMuted,
            )
          },
          keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
          keyboardActions = KeyboardActions(onDone = { onCreateClick() }),
          shape = RoundedCornerShape(12.dp),
          colors =
            OutlinedTextFieldDefaults.colors(
              focusedContainerColor = ObsidianSurfaceHigh,
              unfocusedContainerColor = ObsidianSurfaceHigh,
              focusedBorderColor = EmeraldNeon,
              unfocusedBorderColor = BorderSubtle,
              focusedTextColor = TextPrimary,
              unfocusedTextColor = TextPrimary,
              cursorColor = EmeraldNeon,
            ),
        )

        Button(
          onClick = onCreateClick,
          modifier = Modifier.height(54.dp).testTag("create_note_button"),
          shape = RoundedCornerShape(12.dp),
          colors =
            ButtonDefaults.buttonColors(
              containerColor = EmeraldNeon,
              contentColor = ObsidianBg,
            ),
          contentPadding = PaddingValues(horizontal = 16.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.Add,
            contentDescription = null,
            modifier = Modifier.size(20.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = stringResource(R.string.action_new_note),
            fontWeight = FontWeight.Bold,
          )
        }
      }
    }
  }
}

@Composable
private fun NoteListCard(
  note: NoteEntity,
  onClick: () -> Unit,
) {
  val isCode = note.noteType == NoteType.CODE
  val accentColor = if (isCode) EmeraldNeon else CyanElectric
  val badgeBg = if (isCode) EmeraldContainer else CyanContainer
  val formattedDate = remember(note.updatedAt) {
    SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()).format(Date(note.updatedAt))
  }
  val previewText = remember(note.content) {
    note.content.lineSequence().firstOrNull { it.isNotBlank() }?.trim() ?: ""
  }

  Surface(
    modifier =
      Modifier.fillMaxWidth()
        .clip(RoundedCornerShape(16.dp))
        .clickable(onClick = onClick)
        .testTag("note_card_${note.id}"),
    shape = RoundedCornerShape(16.dp),
    color = ObsidianSurface,
    border = BorderStroke(1.dp, BorderSubtle),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Box(
        modifier =
          Modifier.width(4.dp)
            .height(44.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(accentColor)
      )

      Surface(
        shape = RoundedCornerShape(10.dp),
        color = badgeBg,
        modifier = Modifier.size(40.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = if (isCode) Icons.Rounded.Code else Icons.Rounded.Description,
            contentDescription = note.noteType.label,
            tint = accentColor,
            modifier = Modifier.size(22.dp),
          )
        }
      }

      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(3.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = note.title,
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
          )
          Surface(
            shape = RoundedCornerShape(6.dp),
            color = badgeBg,
          ) {
            Text(
              text = if (isCode) ".PY" else "TXT",
              style = MaterialTheme.typography.labelSmall,
              color = accentColor,
              modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            )
          }
        }

        if (previewText.isNotEmpty()) {
          Text(
            text = previewText,
            style =
              MaterialTheme.typography.bodyMedium.copy(
                fontFamily =
                  if (isCode) JetBrainsMonoFontFamily else MaterialTheme.typography.bodyMedium.fontFamily
              ),
            color = TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }

        Text(
          text = formattedDate,
          style = MaterialTheme.typography.labelSmall,
          color = TextMuted,
        )
      }

      Icon(
        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
        contentDescription = null,
        tint = accentColor,
      )
    }
  }
}

@Composable
private fun EmptyNotesCard(
  isSearching: Boolean,
  showStarterAction: Boolean,
  onCreateStarter: () -> Unit,
  onClearSearch: () -> Unit,
) {
  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(18.dp),
    color = ObsidianSurface,
    border = BorderStroke(1.dp, BorderSubtle),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(28.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Icon(
        imageVector = if (isSearching) Icons.Rounded.Search else Icons.Rounded.Terminal,
        contentDescription = null,
        tint = EmeraldNeon.copy(alpha = 0.75f),
        modifier = Modifier.size(44.dp),
      )
      Text(
        text =
          stringResource(
            if (isSearching) R.string.empty_search_title else R.string.empty_notes_title
          ),
        style = MaterialTheme.typography.titleLarge,
        color = TextPrimary,
      )
      Text(
        text =
          stringResource(
            if (isSearching) R.string.empty_search_subtitle else R.string.empty_notes_subtitle
          ),
        style = MaterialTheme.typography.bodyMedium,
        color = TextSecondary,
      )
      if (isSearching) {
        FilledTonalButton(
          onClick = onClearSearch,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("empty_clear_search_button"),
        ) {
          Text(text = stringResource(R.string.cd_clear_search))
        }
      } else if (showStarterAction) {
        Spacer(modifier = Modifier.height(4.dp))
        OutlinedButton(
          onClick = onCreateStarter,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("create_starter_button"),
          border = BorderStroke(1.dp, EmeraldNeon.copy(alpha = 0.6f)),
          colors = ButtonDefaults.outlinedButtonColors(contentColor = EmeraldNeon),
        ) {
          Icon(
            imageVector = Icons.Rounded.PlayArrow,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(text = "Try hello_pynotes.py")
        }
      }
    }
  }
}

@Composable
private fun PaginationControls(
  currentPage: Int,
  totalPages: Int,
  pageNumbers: List<Int>,
  onPageSelected: (Int) -> Unit,
  onPrevPage: () -> Unit,
  onNextPage: () -> Unit,
) {
  Column(
    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Row(
      horizontalArrangement = Arrangement.spacedBy(6.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      pageNumbers.forEach { page ->
        val isActive = page == currentPage
        Surface(
          modifier =
            Modifier.minimumInteractiveComponentSize()
              .clip(RoundedCornerShape(10.dp))
              .clickable { onPageSelected(page) }
              .testTag("page_number_$page"),
          shape = RoundedCornerShape(10.dp),
          color = if (isActive) EmeraldNeon else ObsidianSurfaceHigh,
          border = BorderStroke(1.dp, if (isActive) EmeraldNeon else BorderSubtle),
        ) {
          Box(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = page.toString(),
              style = MaterialTheme.typography.labelLarge,
              color = if (isActive) ObsidianBg else TextPrimary,
              fontWeight = FontWeight.Bold,
            )
          }
        }
      }
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
    ) {
      OutlinedButton(
        onClick = onPrevPage,
        enabled = currentPage > 1,
        modifier = Modifier.minimumInteractiveComponentSize().testTag("prev_page_button"),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, if (currentPage > 1) BorderEmerald else BorderSubtle),
        colors =
          ButtonDefaults.outlinedButtonColors(
            contentColor = EmeraldNeon,
            disabledContentColor = TextMuted,
          ),
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(text = stringResource(R.string.action_prev_page))
      }

      OutlinedButton(
        onClick = onNextPage,
        enabled = currentPage < totalPages,
        modifier = Modifier.minimumInteractiveComponentSize().testTag("next_page_button"),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, if (currentPage < totalPages) BorderEmerald else BorderSubtle),
        colors =
          ButtonDefaults.outlinedButtonColors(
            contentColor = EmeraldNeon,
            disabledContentColor = TextMuted,
          ),
      ) {
        Text(text = stringResource(R.string.action_next_page))
        Spacer(modifier = Modifier.width(6.dp))
        Icon(
          imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
      }
    }
  }
}
