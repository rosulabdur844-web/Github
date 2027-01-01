package com.example.ui.sheets

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.ClinicDepartments
import com.example.data.ClinicReport
import com.example.data.ClinicToken
import com.example.data.ReportStatus
import com.example.data.TokenPriority
import com.example.data.TokenStatus
import com.example.data.ZamZamClinicInfo
import com.example.ui.LocalClinicStrings
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.NotoSansBengali

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TokenEditorSheet(
    existing: ClinicToken?,
    defaultDepartment: String,
    prefillDoctor: String = "",
    prefillDepartment: String = "",
    onDismiss: () -> Unit,
    onSaveNew: (
        patientName: String,
        age: String,
        phone: String,
        department: String,
        doctor: String,
        priority: TokenPriority,
        notes: String,
    ) -> Unit,
    onSaveEdit: (ClinicToken) -> Unit,
) {
    val strings = LocalClinicStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var name by remember(existing) { mutableStateOf(existing?.patientName ?: "") }
    var age by remember(existing) { mutableStateOf(existing?.age ?: "") }
    var phone by remember(existing) { mutableStateOf(existing?.phone ?: "") }
    var department by remember(existing, prefillDepartment) {
        mutableStateOf(
            existing?.department
                ?: prefillDepartment.ifBlank { defaultDepartment }
        )
    }
    var doctor by remember(existing, prefillDoctor) {
        mutableStateOf(existing?.doctor ?: prefillDoctor)
    }
    var notes by remember(existing) { mutableStateOf(existing?.notes ?: "") }
    var priority by remember(existing) { mutableStateOf(existing?.priority ?: TokenPriority.NORMAL) }
    var status by remember(existing) { mutableStateOf(existing?.status ?: TokenStatus.WAITING) }
    var showError by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = if (existing == null) strings.newToken
                else "${strings.editToken} #${existing.number}",
                style = MaterialTheme.typography.headlineMedium,
            )

            OutlinedTextField(
                value = name,
                onValueChange = {
                    name = it
                    showError = false
                },
                label = { Text(strings.patientName) },
                isError = showError && name.isBlank(),
                supportingText = if (showError && name.isBlank()) {
                    { Text(strings.nameRequired) }
                } else null,
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sheet_token_name"),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = age,
                    onValueChange = { age = it.filter { ch -> ch.isDigit() }.take(3) },
                    label = { Text(strings.age) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(0.36f)
                        .testTag("sheet_token_age"),
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text(strings.phone) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(0.64f)
                        .testTag("sheet_token_phone"),
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = strings.quickDoctorPick,
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = NotoSansBengali),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ZamZamClinicInfo.doctors) { doc ->
                        FilterChip(
                            selected = doctor == doc.nameBn,
                            onClick = {
                                doctor = doc.nameBn
                                department = doc.departmentName
                            },
                            label = {
                                Text(
                                    text = doc.nameBn,
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = NotoSansBengali),
                                )
                            },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("pick_doc_${doc.id}"),
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = strings.department,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ZamZamClinicInfo.clinicDepartments) { dept ->
                        FilterChip(
                            selected = department.equals(dept, ignoreCase = true),
                            onClick = { department = dept },
                            label = {
                                Text(
                                    text = dept,
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = NotoSansBengali),
                                )
                            },
                            modifier = Modifier.height(48.dp),
                        )
                    }
                }
            }

            OutlinedTextField(
                value = doctor,
                onValueChange = { doctor = it },
                label = { Text(strings.doctor) },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = NotoSansBengali),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sheet_token_doctor"),
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = strings.priority,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    TokenPriority.entries.forEachIndexed { index, item ->
                        SegmentedButton(
                            selected = priority == item,
                            onClick = { priority = item },
                            shape = SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = TokenPriority.entries.size,
                            ),
                            modifier = Modifier.testTag("sheet_priority_${item.wire}"),
                        ) {
                            Text(strings.priorityLabel(item))
                        }
                    }
                }
            }

            if (existing != null) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = strings.status,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(TokenStatus.entries) { st ->
                            FilterChip(
                                selected = status == st,
                                onClick = { status = st },
                                label = { Text(strings.tokenStatusLabel(st)) },
                                modifier = Modifier.height(48.dp),
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text(strings.notes) },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sheet_token_notes"),
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, bottom = 22.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("sheet_token_cancel"),
                ) {
                    Text(strings.cancel)
                }
                Button(
                    onClick = {
                        if (name.isBlank()) {
                            showError = true
                            return@Button
                        }
                        if (existing == null) {
                            onSaveNew(name, age, phone, department, doctor, priority, notes)
                        } else {
                            onSaveEdit(
                                existing.copy(
                                    patientName = name.trim(),
                                    age = age.trim(),
                                    phone = phone.trim(),
                                    department = department.trim().ifBlank { "General" },
                                    doctor = doctor.trim(),
                                    priority = priority,
                                    status = status,
                                    notes = notes.trim(),
                                )
                            )
                        }
                        onDismiss()
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("sheet_token_save"),
                ) {
                    Text(strings.save, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportEditorSheet(
    existing: ClinicReport?,
    onDismiss: () -> Unit,
    onSaveNew: (
        patientName: String,
        phone: String,
        testName: String,
        tokenRef: String,
        status: ReportStatus,
        resultSummary: String,
    ) -> Unit,
    onSaveEdit: (ClinicReport) -> Unit,
) {
    val strings = LocalClinicStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var patientName by remember(existing) { mutableStateOf(existing?.patientName ?: "") }
    var phone by remember(existing) { mutableStateOf(existing?.phone ?: "") }
    var testName by remember(existing) { mutableStateOf(existing?.testName ?: "") }
    var tokenRef by remember(existing) { mutableStateOf(existing?.tokenRef ?: "") }
    var status by remember(existing) { mutableStateOf(existing?.status ?: ReportStatus.PENDING) }
    var resultSummary by remember(existing) { mutableStateOf(existing?.resultSummary ?: "") }
    var showError by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = if (existing == null) strings.newReport
                else "${strings.editReport} R-${existing.id}",
                style = MaterialTheme.typography.headlineMedium,
            )

            OutlinedTextField(
                value = patientName,
                onValueChange = {
                    patientName = it
                    showError = false
                },
                label = { Text(strings.patientName) },
                isError = showError && patientName.isBlank(),
                supportingText = if (showError && patientName.isBlank()) {
                    { Text(strings.nameRequired) }
                } else null,
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sheet_report_name"),
            )

            OutlinedTextField(
                value = testName,
                onValueChange = {
                    testName = it
                    showError = false
                },
                label = { Text(strings.testName) },
                isError = showError && testName.isBlank(),
                supportingText = if (showError && testName.isBlank()) {
                    { Text(strings.testRequired) }
                } else null,
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sheet_report_test"),
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(ClinicDepartments.commonTests) { preset ->
                    FilterChip(
                        selected = testName.equals(preset, ignoreCase = true),
                        onClick = {
                            testName = preset
                            showError = false
                        },
                        label = { Text(preset) },
                        modifier = Modifier.height(48.dp),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text(strings.phone) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(0.62f)
                        .testTag("sheet_report_phone"),
                )
                OutlinedTextField(
                    value = tokenRef,
                    onValueChange = { tokenRef = it },
                    label = { Text(strings.tokenRef) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(0.38f)
                        .testTag("sheet_report_token_ref"),
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = strings.status,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ReportStatus.entries) { st ->
                        FilterChip(
                            selected = status == st,
                            onClick = { status = st },
                            label = { Text(strings.reportStatusLabel(st)) },
                            modifier = Modifier.height(48.dp),
                        )
                    }
                }
            }

            OutlinedTextField(
                value = resultSummary,
                onValueChange = { resultSummary = it },
                label = { Text(strings.resultSummary) },
                minLines = 3,
                maxLines = 5,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sheet_report_result"),
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, bottom = 22.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("sheet_report_cancel"),
                ) {
                    Text(strings.cancel)
                }
                Button(
                    onClick = {
                        if (patientName.isBlank() || testName.isBlank()) {
                            showError = true
                            return@Button
                        }
                        if (existing == null) {
                            onSaveNew(patientName, phone, testName, tokenRef, status, resultSummary)
                        } else {
                            onSaveEdit(
                                existing.copy(
                                    patientName = patientName.trim(),
                                    phone = phone.trim(),
                                    testName = testName.trim(),
                                    tokenRef = tokenRef.trim(),
                                    status = status,
                                    resultSummary = resultSummary.trim(),
                                )
                            )
                        }
                        onDismiss()
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("sheet_report_save"),
                ) {
                    Text(strings.save, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
fun ImportJsonDialog(
    onImport: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val strings = LocalClinicStrings.current
    var text by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.importJson) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = strings.importHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(2.dp))
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    minLines = 5,
                    maxLines = 9,
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("import_json_field"),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (text.isNotBlank()) {
                        onImport(text)
                        onDismiss()
                    }
                },
                enabled = text.isNotBlank(),
                modifier = Modifier.testTag("import_json_confirm"),
            ) {
                Text(strings.save)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("import_json_cancel"),
            ) {
                Text(strings.cancel)
            }
        },
    )
}
