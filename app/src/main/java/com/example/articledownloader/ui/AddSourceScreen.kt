package com.example.articledownloader.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddSourceScreen(vm: DownloadViewModel) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("添加试卷源") },
                navigationIcon = { TextButton(onClick = { vm.backHome() }) { Text("返回") } },
            )
        },
    ) { padding ->
        Column(modifier = Modifier.padding(padding).padding(16.dp).fillMaxWidth()) {
            OutlinedTextField(
                value = vm.addSourceName,
                onValueChange = vm::updateAddSourceName,
                label = { Text("名称") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = vm.addSourceUrl,
                onValueChange = vm::updateAddSourceUrl,
                label = { Text("链接") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = { vm.saveExamSource() },
                enabled = vm.addSourceName.isNotBlank() && vm.addSourceUrl.isNotBlank(),
                modifier = Modifier.fillMaxWidth(),
            ) { Text("保存") }
        }
    }
}
