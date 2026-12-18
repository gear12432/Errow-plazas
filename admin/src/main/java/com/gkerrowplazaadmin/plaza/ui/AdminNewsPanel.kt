package com.gkerrowplazaadmin.plaza.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gkerrowplazaadmin.plaza.data.AdminAnnouncementRecord
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AdminNewsPanel(
    announcements: List<AdminAnnouncementRecord>,
    isBusy: Boolean,
    onSaveAnnouncement: (
        existingId: String?,
        title: String,
        summary: String,
        body: String,
        published: Boolean,
        authorName: String
    ) -> Unit,
    onDeleteAnnouncement: (String) -> Unit
) {
    var editingId by remember { mutableStateOf<String?>(null) }
    var title by remember { mutableStateOf("") }
    var summary by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var authorName by remember { mutableStateOf("Errow Plaza Team") }
    var published by remember { mutableStateOf(true) }
    var showForm by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<AdminAnnouncementRecord?>(null) }

    val dateFormatter = remember { SimpleDateFormat("MMM d, yyyy • h:mm a", Locale.getDefault()) }

    fun resetForm() {
        editingId = null
        title = ""
        summary = ""
        body = ""
        authorName = "Errow Plaza Team"
        published = true
        showForm = false
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF1F5F9)),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF0B1F3A))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Latest News & Announcements",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Published items appear immediately on the User App Home Screen & News tab.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF93C5FD)
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Button(
                        onClick = {
                            editingId = null
                            title = ""
                            summary = ""
                            body = ""
                            authorName = "Errow Plaza Team"
                            published = true
                            showForm = true
                        },
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF087BFF)),
                        modifier = Modifier.testTag("admin_new_announcement_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("New", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        if (showForm) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = if (editingId == null) "Create Announcement" else "Edit Announcement",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF0F172A)
                        )
                        OutlinedTextField(
                            value = title,
                            onValueChange = { if (it.length <= 120) title = it },
                            label = { Text("Headline Title") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_news_title_input")
                        )
                        OutlinedTextField(
                            value = summary,
                            onValueChange = { if (it.length <= 280) summary = it },
                            label = { Text("Short Summary (shown on Home Screen)") },
                            maxLines = 2,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_news_summary_input")
                        )
                        OutlinedTextField(
                            value = body,
                            onValueChange = { if (it.length <= 3000) body = it },
                            label = { Text("Full Details") },
                            minLines = 3,
                            maxLines = 8,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_news_body_input")
                        )
                        OutlinedTextField(
                            value = authorName,
                            onValueChange = { if (it.length <= 100) authorName = it },
                            label = { Text("Author Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFFF8FAFC))
                                .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(12.dp))
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (published) "Published (Live in User App)" else "Draft (Hidden from Users)",
                                    fontWeight = FontWeight.Bold,
                                    color = if (published) Color(0xFF15803D) else Color(0xFF64748B)
                                )
                                Text(
                                    text = "Toggle OFF to keep unpublished",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF64748B)
                                )
                            }
                            Switch(
                                checked = published,
                                onCheckedChange = { published = it },
                                modifier = Modifier.testTag("admin_news_publish_switch")
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { resetForm() },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Cancel", fontWeight = FontWeight.Bold)
                            }
                            Button(
                                onClick = {
                                    onSaveAnnouncement(editingId, title, summary, body, published, authorName)
                                    resetForm()
                                },
                                enabled = !isBusy && title.isNotBlank() && summary.isNotBlank() && body.isNotBlank(),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF087BFF)),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("admin_news_save_button")
                            ) {
                                Text(
                                    if (editingId == null) "Publish / Save" else "Update News",
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }

        if (announcements.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFEFF6FF)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Campaign,
                                contentDescription = null,
                                tint = Color(0xFF087BFF),
                                modifier = Modifier.size(30.dp)
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = "No announcements yet",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0F172A)
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Tap New above to publish news that shows up immediately inside the User App.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF64748B)
                        )
                    }
                }
            }
        } else {
            items(announcements, key = { it.id }) { item ->
                val tsMillis = item.updatedAt?.toDate()?.time ?: item.createdAt?.toDate()?.time
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                editingId = item.id
                                title = item.title
                                summary = item.summary
                                body = item.body
                                authorName = item.authorName.ifBlank { "Errow Plaza Team" }
                                published = item.published
                                showForm = true
                            }
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (item.published) "LIVE" else "DRAFT",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (item.published) Color(0xFF15803D) else Color(0xFF64748B),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (item.published) Color(0xFFDCFCE7) else Color(0xFFF1F5F9))
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                            Row {
                                IconButton(
                                    onClick = {
                                        editingId = item.id
                                        title = item.title
                                        summary = item.summary
                                        body = item.body
                                        authorName = item.authorName.ifBlank { "Errow Plaza Team" }
                                        published = item.published
                                        showForm = true
                                    }
                                ) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Edit announcement", tint = Color(0xFF087BFF))
                                }
                                IconButton(
                                    onClick = { pendingDelete = item }
                                ) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Delete announcement", tint = Color(0xFFDC2626))
                                }
                            }
                        }
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF0F172A)
                        )
                        Text(
                            text = item.summary,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFF475569),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (tsMillis != null) {
                            Text(
                                text = "${item.authorName.ifBlank { "Errow Plaza Team" }} • ${dateFormatter.format(Date(tsMillis))}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF94A3B8)
                            )
                        }
                    }
                }
            }
        }
    }

    pendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Delete Announcement?", fontWeight = FontWeight.Bold) },
            text = { Text("Remove \"${target.title}\" permanently?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteAnnouncement(target.id)
                        pendingDelete = null
                    }
                ) {
                    Text("Delete", color = Color(0xFFDC2626), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}
