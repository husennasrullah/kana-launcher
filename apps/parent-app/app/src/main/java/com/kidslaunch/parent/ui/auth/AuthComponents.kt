package com.kidslaunch.parent.ui.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.kidslaunch.parent.R
import com.kidslaunch.parent.ui.common.ButtonSpinner
import com.kidslaunch.parent.ui.common.ParentButton
import com.kidslaunch.parent.ui.theme.ParentColors

@Composable
internal fun AuthTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    error: String?,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Next,
    password: Boolean = false,
    enabled: Boolean = true,
) {
    var revealed by remember { mutableStateOf(false) }
    val icon = when {
        password -> Icons.Outlined.Lock
        keyboardType == KeyboardType.Email -> Icons.Outlined.Email
        else -> Icons.Outlined.Person
    }
    val shape = MaterialTheme.shapes.small
    Column(modifier) {
        TextField(
            value = value,
            onValueChange = onValueChange,
            label = { Text(label) },
            leadingIcon = { Icon(icon, null) },
            trailingIcon = if (password) {
                {
                    IconButton(enabled = enabled, onClick = { revealed = !revealed }) {
                        Icon(
                            painterResource(if (revealed) R.drawable.ic_password_eye_off else R.drawable.ic_password_eye),
                            if (revealed) "Sembunyikan password" else "Tampilkan password",
                        )
                    }
                }
            } else null,
            isError = error != null,
            enabled = enabled,
            singleLine = true,
            visualTransformation = if (password && !revealed) PasswordVisualTransformation() else VisualTransformation.None,
            keyboardOptions = KeyboardOptions(keyboardType = if (password) KeyboardType.Password else keyboardType, imeAction = imeAction),
            modifier = Modifier.fillMaxWidth().shadow(4.dp, shape, clip = false),
            shape = shape,
            colors = TextFieldDefaults.colors(
                focusedContainerColor = ParentColors.Card, unfocusedContainerColor = ParentColors.Card,
                disabledContainerColor = ParentColors.Soft, errorContainerColor = ParentColors.Card,
                focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent,
                disabledIndicatorColor = Color.Transparent, errorIndicatorColor = Color.Transparent,
                focusedLabelColor = ParentColors.Primary, cursorColor = ParentColors.Primary,
            ),
        )
        if (error != null) {
            Text(error, color = ParentColors.Red, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(start = 12.dp, top = 4.dp))
        }
    }
}

@Composable
internal fun AuthSubmitButton(text: String, loading: Boolean, onClick: () -> Unit) {
    ParentButton(onClick = onClick, enabled = !loading, modifier = Modifier.fillMaxWidth()) {
        if (loading) ButtonSpinner() else Text(text)
    }
}

@Composable
internal fun AuthForm(content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) { content() }
}
