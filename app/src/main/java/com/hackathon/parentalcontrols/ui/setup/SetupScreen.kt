package com.hackathon.parentalcontrols.ui.setup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.hackathon.parentalcontrols.data.auth.PinAuthenticator
import com.hackathon.parentalcontrols.domain.profile.AgeBand

@Composable
fun SetupScreen(error: String? = null, onComplete: (pin: String, nickname: String, ageBand: AgeBand) -> Unit) {
    var pin by rememberSaveable { mutableStateOf("") }
    var confirm by rememberSaveable { mutableStateOf("") }
    var nickname by rememberSaveable { mutableStateOf("") }
    var ageBand by rememberSaveable { mutableStateOf(AgeBand.AGE_13_15) }
    var seenWelcome by rememberSaveable { mutableStateOf(false) }
    if (!seenWelcome) { WelcomeScreen(onContinue = { seenWelcome = true }); return }

    val pinValid = PinAuthenticator.isValidFormat(pin)
    val canContinue = pinValid && pin == confirm && nickname.isNotBlank()

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("Set up Family App Check", style = MaterialTheme.typography.headlineSmall)
        Text(
            "This prototype helps a parent review an app before a child uses it. Everything stays on this " +
                "device. Parent mode is a local PIN gate, not a security boundary against someone who controls the device.",
        )

        Text("Parent PIN", style = MaterialTheme.typography.titleMedium)
        Text("${PinAuthenticator.MIN_LENGTH}–${PinAuthenticator.MAX_LENGTH} digits. There is no reset: if it is forgotten, app data must be cleared.")
        OutlinedTextField(
            value = pin, onValueChange = { pin = it.filter(Char::isDigit).take(PinAuthenticator.MAX_LENGTH) },
            label = { Text("PIN") }, singleLine = true, visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword), modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = confirm, onValueChange = { confirm = it.filter(Char::isDigit).take(PinAuthenticator.MAX_LENGTH) },
            label = { Text("Confirm PIN") }, singleLine = true, visualTransformation = PasswordVisualTransformation(),
            isError = confirm.isNotEmpty() && confirm != pin,
            supportingText = { if (confirm.isNotEmpty() && confirm != pin) Text("PINs do not match") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword), modifier = Modifier.fillMaxWidth(),
        )

        Text("Child profile", style = MaterialTheme.typography.titleMedium)
        OutlinedTextField(
            value = nickname, onValueChange = { nickname = it.take(30) },
            label = { Text("Nickname") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
        )
        Text("Age band (used to pick the assessment rubric; no birth date is stored)")
        Column(Modifier.selectableGroup()) {
            AgeBand.entries.forEach { band ->
                Row(
                    Modifier.fillMaxWidth().selectable(selected = band == ageBand, role = Role.RadioButton, onClick = { ageBand = band })
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(selected = band == ageBand, onClick = null)
                    Text(band.label, Modifier.padding(start = 12.dp))
                }
            }
        }

        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        Button(onClick = { onComplete(pin, nickname.trim(), ageBand) }, enabled = canContinue, modifier = Modifier.fillMaxWidth()) {
            Text("Save and switch to Child mode")
        }
    }
}
