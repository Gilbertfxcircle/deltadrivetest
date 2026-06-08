package com.deltaplax.nettools.ui.tools

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.deltaplax.nettools.ui.components.DeltaFooter
import com.deltaplax.nettools.ui.components.SectionHeader
import com.deltaplax.nettools.ui.components.StatusPill
import com.deltaplax.nettools.ui.components.clickableNoRipple
import com.deltaplax.nettools.ui.navigation.ToolCategory
import com.deltaplax.nettools.ui.navigation.ToolItem
import com.deltaplax.nettools.ui.navigation.ToolRegistry
import com.deltaplax.nettools.ui.theme.StatusWarn

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ToolsScreen(onToolClick: (String) -> Unit) {
    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Tools", fontWeight = FontWeight.Bold) },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.primary,
                titleContentColor = MaterialTheme.colorScheme.onPrimary
            )
        )

        val grouped = ToolRegistry.tools.groupBy { it.category }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ToolCategory.entries.forEach { category ->
                val tools = grouped[category].orEmpty()
                if (tools.isNotEmpty()) {
                    item(key = "header_${category.name}") {
                        SectionHeader(category.title, modifier = Modifier.padding(top = 8.dp))
                    }
                    items(tools.size, key = { tools[it].route }) { index ->
                        ToolRow(tool = tools[index], onClick = { onToolClick(tools[index].route) })
                    }
                }
            }
            item { DeltaFooter() }
        }
    }
}

@Composable
private fun ToolRow(tool: ToolItem, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clickableNoRipple(onClick)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            ) {
                Icon(
                    tool.icon,
                    contentDescription = null,
                    modifier = Modifier
                        .padding(8.dp)
                        .size(24.dp)
                )
            }
            Column(modifier = Modifier
                .weight(1f)
                .padding(horizontal = 12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(tool.title, fontWeight = FontWeight.SemiBold)
                    if (!tool.implemented) {
                        Text(
                            "  ",
                            style = MaterialTheme.typography.labelMedium
                        )
                        StatusPill("SOON", StatusWarn)
                    }
                }
                Text(
                    tool.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
