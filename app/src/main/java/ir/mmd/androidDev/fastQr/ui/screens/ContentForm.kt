package ir.mmd.androidDev.fastQr.ui.screens

import android.content.ClipboardManager
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDialog
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import ir.mmd.androidDev.fastQr.R
import ir.mmd.androidDev.fastQr.content.ContentDraft
import ir.mmd.androidDev.fastQr.content.ContentType
import ir.mmd.androidDev.fastQr.content.WifiSecurity
import ir.mmd.androidDev.fastQr.qr.QrMatrix
import ir.mmd.androidDev.fastQr.ui.components.ConnectedChoice
import ir.mmd.androidDev.fastQr.ui.label
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

@Composable
fun Form(draft: ContentDraft, onChange: (ContentDraft) -> Unit, modifier: Modifier = Modifier) {
	Surface(
		shape = MaterialTheme.shapes.extraLarge,
		color = MaterialTheme.colorScheme.surfaceContainer,
		modifier = modifier.fillMaxWidth()
	) {
		AnimatedContent(
			targetState = draft.type,
			transitionSpec = { fadeIn() togetherWith fadeOut() },
			label = "form"
		) { type ->
			Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
				Fields(type, draft, onChange)
			}
		}
	}
}

@Composable
private fun Fields(type: ContentType, draft: ContentDraft, onChange: (ContentDraft) -> Unit) {
	when (type) {
		ContentType.TEXT -> Field(
			R.string.field_text, draft.text, { onChange(draft.copy(text = it)) }, lines = 4, canPaste = true
		)
		
		ContentType.LINK -> Field(
			R.string.field_url, draft.url, { onChange(draft.copy(url = it)) }, KeyboardType.Uri, canPaste = true
		)
		
		ContentType.WIFI -> {
			Field(R.string.field_ssid, draft.ssid, { onChange(draft.copy(ssid = it)) })
			ConnectedChoice(
				WifiSecurity.entries, draft.wifiSecurity,
				{ onChange(draft.copy(wifiSecurity = it)) },
				{ stringResource(it.label) },
				Modifier.padding(vertical = 4.dp)
			)
			if (draft.wifiSecurity != WifiSecurity.NONE) {
				PasswordField(draft.wifiPassword) { onChange(draft.copy(wifiPassword = it)) }
			}
			Row(
				verticalAlignment = Alignment.CenterVertically,
				modifier = Modifier
					.fillMaxWidth()
					.toggleable(draft.wifiHidden, role = Role.Switch) { onChange(draft.copy(wifiHidden = it)) }
					.padding(horizontal = 4.dp, vertical = 4.dp)
			) {
				Text(stringResource(R.string.field_wifi_hidden), Modifier.weight(1f))
				Switch(draft.wifiHidden, onCheckedChange = null)
			}
		}
		
		ContentType.CONTACT -> {
			Field(R.string.field_name, draft.name, { onChange(draft.copy(name = it)) }, words = true)
			Field(R.string.field_phone, draft.contactPhone, { onChange(draft.copy(contactPhone = it)) }, KeyboardType.Phone)
			Field(R.string.field_email, draft.contactEmail, { onChange(draft.copy(contactEmail = it)) }, KeyboardType.Email)
			Field(R.string.field_organization, draft.organization, { onChange(draft.copy(organization = it)) }, words = true)
			Field(R.string.field_website, draft.website, { onChange(draft.copy(website = it)) }, KeyboardType.Uri)
		}
		
		ContentType.EMAIL -> {
			Field(R.string.field_email, draft.email, { onChange(draft.copy(email = it)) }, KeyboardType.Email)
			Field(R.string.field_subject, draft.subject, { onChange(draft.copy(subject = it)) })
			Field(R.string.field_message, draft.emailBody, { onChange(draft.copy(emailBody = it)) }, lines = 3)
		}
		
		ContentType.PHONE ->
			Field(R.string.field_phone, draft.phone, { onChange(draft.copy(phone = it)) }, KeyboardType.Phone)
		
		ContentType.SMS -> {
			Field(R.string.field_phone, draft.smsNumber, { onChange(draft.copy(smsNumber = it)) }, KeyboardType.Phone)
			Field(R.string.field_message, draft.smsBody, { onChange(draft.copy(smsBody = it)) }, lines = 3)
		}
		
		// Number pads often lack the minus sign or the decimal point, so this gets a full keyboard.
		ContentType.LOCATION -> {
			Field(R.string.field_latitude, draft.latitude, { onChange(draft.copy(latitude = it)) }, KeyboardType.Ascii)
			Field(R.string.field_longitude, draft.longitude, { onChange(draft.copy(longitude = it)) }, KeyboardType.Ascii)
		}
		
		ContentType.EVENT -> {
			Field(R.string.field_title, draft.eventTitle, { onChange(draft.copy(eventTitle = it)) })
			DateTimeField(R.string.field_starts, draft.eventStart) { onChange(draft.copy(eventStart = it)) }
			DateTimeField(R.string.field_ends, draft.eventEnd) { onChange(draft.copy(eventEnd = it)) }
			Field(R.string.field_place, draft.eventPlace, { onChange(draft.copy(eventPlace = it)) })
		}
	}
}

@Composable
private fun Field(
	label: Int,
	value: String,
	onChange: (String) -> Unit,
	keyboard: KeyboardType = KeyboardType.Text,
	lines: Int = 1,
	words: Boolean = false,
	canPaste: Boolean = false
) {
	val context = LocalContext.current
	OutlinedTextField(
		value = value,
		// One more than fits, so that pasting a whole book still says that it is too long.
		onValueChange = { onChange(it.take(QrMatrix.MAX_LENGTH + 1)) },
		label = { Text(stringResource(label)) },
		singleLine = lines == 1,
		minLines = lines,
		maxLines = if (lines == 1) 1 else 8,
		shape = MaterialTheme.shapes.large,
		keyboardOptions = KeyboardOptions(
			keyboardType = keyboard,
			capitalization = when {
				words -> KeyboardCapitalization.Words
				keyboard == KeyboardType.Text && label != R.string.field_ssid -> KeyboardCapitalization.Sentences
				else -> KeyboardCapitalization.None
			}
		),
		trailingIcon = when {
			value.isNotEmpty() -> {
				{
					IconButton(onClick = { onChange("") }) {
						Icon(painterResource(R.drawable.ic_close), stringResource(R.string.action_clear))
					}
				}
			}
			
			canPaste -> {
				{
					IconButton(onClick = {
						val clip = context.getSystemService(ClipboardManager::class.java).primaryClip
						clip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.text?.let { onChange(it.take(QrMatrix.MAX_LENGTH + 1).toString()) }
					}) {
						Icon(painterResource(R.drawable.ic_content_paste), stringResource(R.string.action_paste))
					}
				}
			}
			
			else -> null
		},
		modifier = Modifier.fillMaxWidth()
	)
}

@Composable
private fun PasswordField(value: String, onChange: (String) -> Unit) {
	var visible by rememberSaveable { mutableStateOf(false) }
	OutlinedTextField(
		value = value,
		onValueChange = onChange,
		label = { Text(stringResource(R.string.field_password)) },
		singleLine = true,
		shape = MaterialTheme.shapes.large,
		visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
		keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
		trailingIcon = {
			IconButton(onClick = { visible = !visible }) {
				Icon(
					painterResource(if (visible) R.drawable.ic_visibility_off else R.drawable.ic_visibility),
					stringResource(if (visible) R.string.field_password_hide else R.string.field_password_show)
				)
			}
		},
		modifier = Modifier.fillMaxWidth()
	)
}

private val EventTime = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmm", Locale.ROOT)

/** A read-only field that asks for a date and then a time. */
@Composable
private fun DateTimeField(label: Int, value: String, onChange: (String) -> Unit) {
	val current = remember(value) { if (value.isEmpty()) null else LocalDateTime.parse(value, EventTime) }
	var pickingDate by remember { mutableStateOf(false) }
	var date by remember { mutableStateOf<LocalDate?>(null) }
	
	val interactions = remember { MutableInteractionSource() }
	LaunchedEffect(interactions) {
		interactions.interactions.collect { if (it is PressInteraction.Release) pickingDate = true }
	}
	OutlinedTextField(
		value = current?.format(DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT)).orEmpty(),
		onValueChange = {},
		readOnly = true,
		label = { Text(stringResource(label)) },
		singleLine = true,
		shape = MaterialTheme.shapes.large,
		interactionSource = interactions,
		trailingIcon = {
			if (value.isEmpty()) IconButton(onClick = { pickingDate = true }) {
				Icon(painterResource(R.drawable.ic_event), stringResource(label))
			} else IconButton(onClick = { onChange("") }) {
				Icon(painterResource(R.drawable.ic_close), stringResource(R.string.action_clear))
			}
		},
		modifier = Modifier.fillMaxWidth()
	)
	
	if (pickingDate) {
		// The date picker works in UTC, whatever the time zone of the device.
		val picker = rememberDatePickerState(
			(current?.toLocalDate() ?: LocalDate.now()).atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli()
		)
		DatePickerDialog(
			onDismissRequest = { pickingDate = false },
			confirmButton = {
				TextButton(enabled = picker.selectedDateMillis != null, onClick = {
					date = picker.selectedDateMillis?.let {
						Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()
					}
					pickingDate = false
				}) { Text(stringResource(R.string.action_ok)) }
			},
			dismissButton = {
				TextButton(onClick = { pickingDate = false }) { Text(stringResource(R.string.action_cancel)) }
			}
		) { DatePicker(picker) }
	}
	
	date?.let { day ->
		val picker = rememberTimePickerState(current?.hour ?: 12, current?.minute ?: 0)
		TimePickerDialog(
			onDismissRequest = { date = null },
			title = { Text(stringResource(label)) },
			confirmButton = {
				TextButton(onClick = {
					onChange(day.atTime(picker.hour, picker.minute).format(EventTime))
					date = null
				}) { Text(stringResource(R.string.action_ok)) }
			},
			dismissButton = {
				TextButton(onClick = { date = null }) { Text(stringResource(R.string.action_cancel)) }
			}
		) { TimePicker(picker) }
	}
}
