package com.example.mclauncher.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun HomeScreen(vm: MainViewModel) {
    val account by vm.account.collectAsState()
    val selected by vm.selected.collectAsState()
    val status by vm.status.collectAsState()
    val progress by vm.progress.collectAsState()
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("MC Launcher", style = MaterialTheme.typography.headlineMedium)
        Text("Account: ${account?.name ?: "not signed in"}")
        Text("Version: ${selected?.id ?: "none"}")
        Button(onClick = { vm.play() }, modifier = Modifier.fillMaxWidth()) { Text("Play") }
        progress?.let { LinearProgressIndicator(progress = { it }, modifier = Modifier.fillMaxWidth()) }
        Text(status, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
fun VersionsScreen(vm: MainViewModel) {
    val versions by vm.versions.collectAsState()
    val selected by vm.selected.collectAsState()
    var showSnapshots by remember { mutableStateOf(false) }
    val shown = if (showSnapshots) versions else versions.filter { it.type == "release" }
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Row {
            Text("Show snapshots & old versions", Modifier.weight(1f))
            Switch(checked = showSnapshots, onCheckedChange = { showSnapshots = it })
        }
        LazyColumn {
            items(shown, key = { it.id }) { v ->
                ListItem(
                    headlineContent = { Text(v.id) },
                    supportingContent = { Text(v.type) },
                    trailingContent = { if (v.id == selected?.id) Text("Selected") },
                    modifier = Modifier.clickable { vm.select(v) }
                )
            }
        }
    }
}

@Composable
fun AccountsScreen(vm: MainViewModel) {
    val account by vm.account.collectAsState()
    val dc by vm.deviceCode.collectAsState()
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Accounts", style = MaterialTheme.typography.headlineSmall)
        if (account != null) {
            Text("Signed in as ${account!!.name}")
            OutlinedButton(onClick = { vm.signOut() }) { Text("Sign out") }
        } else {
            Button(onClick = { vm.signIn() }) { Text("Sign in with Microsoft") }
        }
        dc?.let {
            Text("Go to ${it.verificationUri}")
            Text("Enter code: ${it.userCode}", style = MaterialTheme.typography.titleLarge)
        }
    }
}

@Composable
fun SettingsScreen(vm: MainViewModel) {
    val ram by vm.ramMb.collectAsState()
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Settings", style = MaterialTheme.typography.headlineSmall)
        Text("RAM for the game: $ram MB")
        Slider(
            value = ram.toFloat(), onValueChange = { vm.ramMb.value = (it / 256).toInt() * 256 },
            valueRange = 1024f..4096f
        )
        // TODO: renderer choice, storage path, JVM args, theme
    }
}

@Composable
fun LogsScreen(vm: MainViewModel) {
    val log by vm.log.collectAsState()
    LazyColumn(Modifier.fillMaxSize().padding(16.dp)) {
        items(log) { Text(it, style = MaterialTheme.typography.bodySmall) }
    }
}
