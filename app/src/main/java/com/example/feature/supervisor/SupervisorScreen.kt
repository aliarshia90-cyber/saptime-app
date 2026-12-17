package com.example.feature.supervisor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.SupervisorAccount
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.calendar.PersianDigits
import com.example.core.designsystem.LocalSabttimeTheme
import com.example.core.preferences.SupervisorCardLayout
import com.example.core.preferences.UserPreferencesRepository
import com.example.data.local.entity.TeamMemberEntity
import com.example.ui.SabttimeUiState
import com.example.ui.components.SabttimeThemedBackdrop
import com.example.ui.components.SabttimeThemedCard

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SupervisorScreen(
  uiState: SabttimeUiState,
  onSaveSupervisorName: (String) -> Unit,
  onOpenProUpgrade: () -> Unit,
  onShowMessage: (String) -> Unit,
  modifier: Modifier = Modifier,
  viewModel: SupervisorViewModel = viewModel(),
) {
  val theme = LocalSabttimeTheme.current
  val supState by viewModel.uiState.collectAsStateWithLifecycle()

  var isPasswordUnlocked by rememberSaveable { mutableStateOf(false) }
  var passwordInput by remember { mutableStateOf("") }

  var supervisorNameInput by remember(uiState.supervisorName) { mutableStateOf(uiState.supervisorName) }
  var editingMember by remember { mutableStateOf<TeamMemberEntity?>(null) }
  var showAddMemberDialog by remember { mutableStateOf(false) }

  LaunchedEffect(supState.statusMessage) {
    supState.statusMessage?.let { msg ->
      onShowMessage(msg)
      viewModel.clearMessage()
    }
  }

  SabttimeThemedBackdrop(theme = theme, modifier = modifier.fillMaxSize()) {
    // 1. PRO Feature Gate (always unlocked in ownerUnlocked)
    if (!uiState.isProUnlocked) {
      Box(modifier = Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
        SabttimeThemedCard(
          theme = theme,
          headerBandTitle = "تب سرپرست (نسخه حرفه‌ای PRO)",
          modifier = Modifier.widthIn(max = 520.dp),
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Rounded.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
            Text("بخش اختصاصی مدیریت تیم و سرپرست", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          }
          Text(
            text = "این بخش شامل تعریف نامحدود اعضای تیم، ثبت ورود/خروج و مرخصی هر عضو، محاسبه حقوق و مزایا، نمودارهای مقایسه راندمان، امتیازدهی، تقویم روزهای خاص و خروجی PDF/Excel/تصویر است که با فعال‌سازی نسخه PRO مایکت در دسترس قرار می‌گیرد.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Button(
            onClick = onOpenProUpgrade,
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("supervisor_open_pro_upgrade"),
          ) {
            Icon(Icons.Rounded.WorkspacePremium, contentDescription = null)
            Spacer(modifier = Modifier.width(6.dp))
            Text("ارتقا به نسخه PRO در مایکت")
          }
        }
      }
      return@SabttimeThemedBackdrop
    }

    // 2. Optional Supervisor Password Gate
    if (uiState.isSupervisorPasswordEnabled && !isPasswordUnlocked) {
      Box(modifier = Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
        SabttimeThemedCard(
          theme = theme,
          headerBandTitle = "ورود امن به تب سرپرست",
          modifier = Modifier.widthIn(max = 480.dp),
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Rounded.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text("لطفاً رمز عبور سرپرست را وارد کنید", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          }
          OutlinedTextField(
            value = passwordInput,
            onValueChange = { passwordInput = it },
            label = { Text("رمز عبور سرپرست") },
            visualTransformation = PasswordVisualTransformation(),
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("supervisor_unlock_input"),
          )
          Button(
            onClick = {
              if (UserPreferencesRepository.verifySupervisorPassword(passwordInput, uiState.supervisorPasswordHash)) {
                isPasswordUnlocked = true
                passwordInput = ""
              } else {
                onShowMessage("رمز عبور سرپرست اشتباه است.")
              }
            },
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("supervisor_unlock_button"),
          ) {
            Text("ورود به پنل سرپرست")
          }
        }
      }
      return@SabttimeThemedBackdrop
    }

    // Member Add / Edit Dialog
    if (showAddMemberDialog || editingMember != null) {
      MemberEditorDialog(
        initialMember = editingMember,
        onSave = { entity ->
          viewModel.saveMember(entity)
          showAddMemberDialog = false
          editingMember = null
        },
        onDismiss = {
          showAddMemberDialog = false
          editingMember = null
        },
      )
    }

    Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
      PrimaryTabRow(
        selectedTabIndex = SupervisorSubTab.entries.indexOf(supState.selectedSubTab),
        containerColor = MaterialTheme.colorScheme.surface,
      ) {
        SupervisorSubTab.entries.forEach { tab ->
          Tab(
            selected = supState.selectedSubTab == tab,
            onClick = { viewModel.selectSubTab(tab) },
            modifier = Modifier.testTag("supervisor_tab_${tab.name}"),
            text = { Text(tab.titleFa, maxLines = 1) },
          )
        }
      }

      LazyColumn(
        modifier = Modifier.fillMaxSize().widthIn(max = 760.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        // Top Supervisor Name + Quick Add Member Card
        item {
          SabttimeThemedCard(theme = theme, headerBandTitle = "مدیریت سرپرست") {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.SupervisorAccount, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column {
                  Text(
                    text = if (uiState.supervisorName.isBlank()) "سرپرست تیم" else "سرپرست: ${uiState.supervisorName}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                  )
                  Text(
                    text = "تعداد اعضای ثبت‌شده: ${PersianDigits.formatInt(supState.members.size)} نفر",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }

              Button(
                onClick = {
                  editingMember = null
                  showAddMemberDialog = true
                },
                modifier = Modifier.height(48.dp).testTag("supervisor_add_member_btn"),
              ) {
                Icon(Icons.Rounded.PersonAdd, contentDescription = "افزودن عضو جدید", modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("عضو جدید")
              }
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              OutlinedTextField(
                value = supervisorNameInput,
                onValueChange = { supervisorNameInput = it },
                label = { Text("نام سرپرست") },
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("supervisor_name_input"),
              )
              FilledTonalButton(
                onClick = {
                  onSaveSupervisorName(supervisorNameInput)
                  onShowMessage("نام سرپرست ذخیره شد.")
                },
                modifier = Modifier.height(48.dp).testTag("supervisor_save_name_btn"),
              ) {
                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("ثبت نام")
              }
            }
          }
        }

        when (supState.selectedSubTab) {
          SupervisorSubTab.MEMBERS -> {
            if (supState.members.isEmpty()) {
              item {
                SabttimeThemedCard(theme = theme) {
                  Text(
                    text = "هنوز هیچ عضوی اضافه نشده است.",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                  )
                  Text(
                    text = "برای شروع مدیریت تیم، دکمه «عضو جدید» (+) را بزنید و نام، مدرک، سمت، سن و حقوق و مزایای عضو را ثبت کنید.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            } else if (
              uiState.supervisorCardLayout == SupervisorCardLayout.COMPACT_GRID &&
                supState.expandedMemberId == null
            ) {
              val pairs = supState.members.chunked(2)
              items(pairs) { pair ->
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  pair.forEach { stats ->
                    Box(modifier = Modifier.weight(1f)) {
                      MemberExpandableCard(
                        stats = stats,
                        theme = theme,
                        cardLayout = uiState.supervisorCardLayout,
                        chartLayout = uiState.supervisorChartLayout,
                        chartsEnabled = uiState.supervisorChartsEnabled,
                        isExpanded = false,
                        onToggleExpand = { viewModel.toggleExpandedMember(stats.member.id) },
                        onEditFullProfile = { editingMember = stats.member },
                        onDeleteMember = { viewModel.deleteMember(stats.member.id) },
                        onQuickSaveInline = { updated -> viewModel.saveMember(updated) },
                        onLogDailyAttendance = { checkIn, checkOut, status, lHours, lDays, bonus, note ->
                          viewModel.saveMemberDailyRecord(
                            member = stats.member,
                            checkInMinute = checkIn,
                            checkOutMinute = checkOut,
                            status = status,
                            leaveHours = lHours,
                            leaveDays = lDays,
                            bonusRial = bonus,
                            note = note,
                          )
                        },
                        onDeleteRecord = viewModel::deleteMemberRecord,
                      )
                    }
                  }
                  if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                }
              }
            } else {
              items(supState.members, key = { it.member.id }) { stats ->
                MemberExpandableCard(
                  stats = stats,
                  theme = theme,
                  cardLayout = uiState.supervisorCardLayout,
                  chartLayout = uiState.supervisorChartLayout,
                  chartsEnabled = uiState.supervisorChartsEnabled,
                  isExpanded = supState.expandedMemberId == stats.member.id,
                  onToggleExpand = { viewModel.toggleExpandedMember(stats.member.id) },
                  onEditFullProfile = { editingMember = stats.member },
                  onDeleteMember = { viewModel.deleteMember(stats.member.id) },
                  onQuickSaveInline = { updated -> viewModel.saveMember(updated) },
                  onLogDailyAttendance = { checkIn, checkOut, status, lHours, lDays, bonus, note ->
                    viewModel.saveMemberDailyRecord(
                      member = stats.member,
                      checkInMinute = checkIn,
                      checkOutMinute = checkOut,
                      status = status,
                      leaveHours = lHours,
                      leaveDays = lDays,
                      bonusRial = bonus,
                      note = note,
                    )
                  },
                  onDeleteRecord = viewModel::deleteMemberRecord,
                )
              }
            }
          }

          SupervisorSubTab.REPORTS -> {
            item {
              SupervisorReportsContent(
                supState = supState,
                supervisorName = uiState.supervisorName,
                theme = theme,
                chartLayout = uiState.supervisorChartLayout,
                chartsEnabled = uiState.supervisorChartsEnabled,
                reportsEnabled = uiState.supervisorReportsEnabled,
                onSaveRating = viewModel::updateMemberRating,
                onExportReport = { fmt -> viewModel.exportTeamReport(fmt, uiState.supervisorName) },
                onShiftCalendarMonth = viewModel::shiftCalendarMonth,
                onSelectDate = viewModel::selectCalendarDate,
                onSelectSpecialMember = viewModel::selectSpecialMember,
                onAddSpecialDate = viewModel::addSpecialDate,
                onDeleteSpecialDate = viewModel::deleteSpecialDate,
              )
            }
          }
        }
      }
    }
  }
}
