package com.v.monee.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.database.Cursor
import android.provider.ContactsContract
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.v.monee.ui.kit.*
import kotlinx.coroutines.launch

/**
 * Contact picker — choose a payee from phone contacts.
 * Shows contacts that have a phone number; tapping one pre-fills the Pay screen.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContactsScreen(
    onContactSelected: (name: String, mobile: String?, upiId: String?) -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var contacts by remember { mutableStateOf(listOf<ContactItem>()) }
    var searchQuery by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var permissionGranted by remember { mutableStateOf(false) }

    // Define loadContacts before first use
    fun loadContacts() {
        isLoading = true
        scope.launch {
            val cursor = context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                null, null, null, null
            )
            val list = mutableListOf<ContactItem>()
            if (cursor != null) {
                cursor.use { c ->
                    while (c.moveToNext()) {
                        val nameIdx = c.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                        val mobileIdx = c.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                        val name = if (nameIdx >= 0) c.getString(nameIdx) ?: "" else ""
                        val mobile = if (mobileIdx >= 0) c.getString(mobileIdx) ?: "" else ""
                        val normalized = mobile.filter { it.isDigit() || it == '+' }
                        list.add(ContactItem(name = name, mobile = normalized, upiId = null))
                    }
                }
            }
            contacts = list.sortedBy { it.name }
            isLoading = false
        }
    }

    val contactsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        permissionGranted = granted
        if (granted) {
            loadContacts()
        } else {
            Toast.makeText(context, "Contacts permission required to pick a payee", Toast.LENGTH_SHORT).show()
        }
    }

    if (!permissionGranted) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(16.dp)
        ) {
            MoneeEmptyState(
                icon = Icons.Filled.People,
                title = "Contacts permission needed",
                description = "Allow Monee to read your contacts so you can pick a payee without typing.",
                onPrimaryAction = {
                    contactsLauncher.launch(Manifest.permission.READ_CONTACTS)
                },
                primaryActionLabel = "Grant permission",
                modifier = Modifier
            )
        }
        return
    }

    // Filtered list
    val filtered = remember(contacts, searchQuery) {
        contacts.filter {
            searchQuery.isBlank() ||
                it.name.contains(searchQuery, ignoreCase = true) ||
                it.mobile.contains(searchQuery, ignoreCase = true) ||
                (it.upiId?.contains(searchQuery, ignoreCase = true) ?: false)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Top bar
        TopAppBar(
            title = { Text("Choose a contact", color = MaterialTheme.colorScheme.onBackground) },
            navigationIcon = {
                IconButton(onClick = onBackClick) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.background,
                navigationIconContentColor = MaterialTheme.colorScheme.onBackground,
                titleContentColor = MaterialTheme.colorScheme.onBackground
            )
        )

        // Search
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search name or number…") },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        )

        // List
        if (isLoading) {
            ShimmerBox(
                modifier = Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 16.dp),
                width = 200.dp,
                height = 56.dp
            )
        } else if (filtered.isEmpty()) {
            MoneeEmptyState(
                icon = Icons.Filled.PersonOutline,
                title = "No contacts found",
                description = if (searchQuery.isBlank()) {
                    "Add some contacts to your phone and they'll appear here."
                } else {
                    "Try a different search."
                },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 32.dp)
                    .weight(1f)
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filtered, key = { it.mobile }) { contact ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = {
                                onContactSelected(contact.name, contact.mobile, contact.upiId)
                            }),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Person,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = contact.name,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = contact.mobile,
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                                    maxLines = 1
                                )
                            }
                            Icon(
                                imageVector = Icons.Filled.ChevronRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            isLoading = false
            return@LaunchedEffect
        }
        isLoading = true
        loadContacts()
    }
}

private data class ContactItem(
    val name: String,
    val mobile: String,
    val upiId: String?
)
