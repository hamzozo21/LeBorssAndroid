package com.leborss.app.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.leborss.app.ui.theme.LeBorss

@Composable
fun PrimaryButton(text: String, enabled: Boolean = true, loading: Boolean = false, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = enabled && !loading,
        colors = ButtonDefaults.buttonColors(
            containerColor = LeBorss.colors.accent,
            contentColor = LeBorss.colors.onAccent,
        ),
        modifier = Modifier.fillMaxWidth().height(48.dp),
    ) {
        if (loading) CircularProgressIndicator(
            color = LeBorss.colors.onAccent, strokeWidth = 2.dp,
            modifier = Modifier.size(20.dp),
        ) else Text(text, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
fun LeField(
    value: String, onValueChange: (String) -> Unit, label: String,
    password: Boolean = false, keyboard: KeyboardType = KeyboardType.Text,
) {
    OutlinedTextField(
        value = value, onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        visualTransformation = if (password) PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
        keyboardOptions = KeyboardOptions(keyboardType = keyboard),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = LeBorss.colors.accent,
            unfocusedBorderColor = LeBorss.colors.borderInput,
            focusedLabelColor = LeBorss.colors.accent,
            unfocusedLabelColor = LeBorss.colors.textMuted,
            focusedTextColor = LeBorss.colors.text,
            unfocusedTextColor = LeBorss.colors.text,
            cursorColor = LeBorss.colors.accent,
        ),
        modifier = Modifier.fillMaxWidth(),
    )
}
