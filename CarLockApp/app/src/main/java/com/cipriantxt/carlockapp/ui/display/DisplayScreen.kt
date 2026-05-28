package com.cipriantxt.carlockapp.ui.display

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.collectAsState
import com.cipriantxt.carlockapp.R

private const val MAX_NAME_LENGTH = 16
private const val MAX_PHONE_LENGTH = 16
private val VALID_NAME_CHARS = Regex("[a-zA-Z ]*")
private val VALID_PHONE_CHARS = Regex("[0-9 +()-]*")

@Composable
fun DisplayScreen(viewModel: DisplayViewModel) {
    val settings by viewModel.settings.collectAsState()

    var name by remember(settings.contactName) { mutableStateOf(settings.contactName) }
    var number by remember(settings.contactNumber) { mutableStateOf(settings.contactNumber) }
    var showOnDisplay by remember(settings.displayVisible) { mutableStateOf(settings.displayVisible) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant
            )
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Image(
                    painter = painterResource(R.drawable.back_lcd1602_800dp),
                    contentDescription = null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp),
                    contentScale = ContentScale.Crop
                )

                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = stringResource(R.string.contact_title),
                        style = MaterialTheme.typography.titleLarge
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.contact_desc),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Column(modifier = Modifier.padding(16.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = {
                            if (it.length <= MAX_NAME_LENGTH && it.matches(VALID_NAME_CHARS)) {
                                name = it
                            }
                        },
                        label = { Text(stringResource(R.string.contact_name)) },
                        singleLine = true,
                        supportingText = { Text("${name.length}/$MAX_NAME_LENGTH") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(Modifier.height(8.dp))

                    OutlinedTextField(
                        value = number,
                        onValueChange = {
                            if (it.length <= MAX_PHONE_LENGTH && it.matches(VALID_PHONE_CHARS)) {
                                number = it
                            }
                        },
                        label = { Text(stringResource(R.string.contact_phone_number)) },
                        singleLine = true,
                        supportingText = { Text("${number.length}/$MAX_PHONE_LENGTH") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(Modifier.height(8.dp))

                    Switch(
                        checked = showOnDisplay,
                        onCheckedChange = {
                            showOnDisplay = it
                            viewModel.switchDisplayVisibility(showOnDisplay)
                        }
                    )
                    Text(
                        text = stringResource(R.string.contact_show),
                        style = MaterialTheme.typography.bodyMedium
                    )

                    Spacer(Modifier.height(16.dp))

                    Button(
                        onClick = { viewModel.saveContactInfo(name, number) },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text(stringResource(R.string.contact_save_btn))
                    }
                }
            }
        }
    }
}
