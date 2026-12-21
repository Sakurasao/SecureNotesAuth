package com.example.securenotesauth.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.securenotesauth.data.Note

@Composable
fun NotesScreen(vm: NotesViewModel) {
    var editing by remember { mutableStateOf<Note?>(null) }
    var tab by remember { mutableStateOf(0) }
    Column(Modifier.fillMaxSize().safeDrawingPadding().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (vm.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
        vm.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        vm.info?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
        if (!vm.loggedIn) { editing = null; tab = 0; Login(vm) } else Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          if (tab == 1) Akun(vm) else {
            var cari by remember { mutableStateOf("") }
            Text("Catatanku", style = MaterialTheme.typography.headlineMedium)
            Text("Halo, ${vm.profile?.nama.orEmpty()}", style = MaterialTheme.typography.titleMedium)
            OutlinedTextField(cari, { cari = it }, Modifier.fillMaxWidth(), label = { Text("Cari catatan") }, singleLine = true)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { editing = Note(judul = "", isi = "") }) { Text("+ Catatan baru") }
                OutlinedButton(onClick = { vm.load() }) { Text("Muat ulang") }
            }
            val list = vm.notes.filter { it.judul.contains(cari, true) || it.isi.contains(cari, true) }
            if (list.isEmpty()) Text("Belum ada catatan")
            LazyColumn(Modifier.weight(1f),verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(list, key = { it.id }) { n ->
                    Card(Modifier.fillMaxWidth().clickable { editing = n }) {
                        Column(Modifier.padding(12.dp)) {
                            Text(n.judul, style = MaterialTheme.typography.titleMedium)
                            Text(n.isi, maxLines = 2)
                        }
                    }
                }
            }
          }
        }
        if (vm.loggedIn) NavigationBar(windowInsets = WindowInsets(0)) {
            listOf("Catatan", "Akun").forEachIndexed { i, label ->
                NavigationBarItem(selected = tab == i, onClick = { tab = i }, icon = { Text(if (i == 0) "📝" else "👤") }, label = { Text(label) })
            }
        }
    }
    editing?.let { n ->
        var judul by remember(n) { mutableStateOf(n.judul) }
        var isi by remember(n) { mutableStateOf(n.isi) }
        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text(if (n.id == 0) "Catatan baru" else "Edit catatan") },
            text = {
                Column {
                    OutlinedTextField(judul, { judul = it }, label = { Text("Judul") })
                    OutlinedTextField(isi, { isi = it }, label = { Text("Isi") }, minLines = 4)
                }
            },
            confirmButton = {
                TextButton(enabled = judul.isNotBlank(), onClick = { vm.save(n.copy(judul = judul, isi = isi)); editing = null }) { Text("Simpan") }
            },
            dismissButton = {
                if (n.id != 0) TextButton(onClick = { vm.delete(n.id); editing = null }) { Text("Hapus") }
                else TextButton(onClick = { editing = null }) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun Login(vm: NotesViewModel) {
    var daftar by remember { mutableStateOf(false) }
    var nama by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var pass by remember { mutableStateOf("") }
    Text(if (daftar) "Buat akun" else "Masuk ke Catatanku", style = MaterialTheme.typography.headlineMedium)
    if (daftar) OutlinedTextField(nama, { nama = it }, Modifier.fillMaxWidth(), label = { Text("Nama") }, singleLine = true)
    OutlinedTextField(email, { email = it }, Modifier.fillMaxWidth(), label = { Text("Email") }, singleLine = true)
    OutlinedTextField(pass, { pass = it }, Modifier.fillMaxWidth(), label = { Text("Password (8+, huruf dan angka)") },
        singleLine = true, visualTransformation = PasswordVisualTransformation())
    Button(onClick = { vm.auth(daftar, nama, email, pass) }, Modifier.fillMaxWidth(),
        enabled = !vm.busy && email.contains("@") && pass.length >= 8) { Text(if (daftar) "Daftar" else "Masuk") }
    TextButton(onClick = { daftar = !daftar }) { Text(if (daftar) "Sudah punya akun? Masuk" else "Belum punya akun? Daftar") }
}

@Composable
private fun Akun(vm: NotesViewModel) {
    var nama by remember(vm.profile) { mutableStateOf(vm.profile?.nama.orEmpty()) }
    var email by remember(vm.profile) { mutableStateOf(vm.profile?.email.orEmpty()) }
    var passEmail by remember(vm.profile) { mutableStateOf("") }
    var lama by remember(vm.token) { mutableStateOf("") }
    var baru by remember(vm.token) { mutableStateOf("") }
    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Pengaturan Akun", style = MaterialTheme.typography.headlineSmall)
        Field(nama, "Nama") { nama = it }
        Field(email, "Email") { email = it }
        Field(passEmail, "Password saat ini (jika ganti email)", true) { passEmail = it }
        Button(onClick = { vm.updateProfile(nama, email, passEmail) }, enabled = !vm.busy) { Text("Simpan profil") }
        HorizontalDivider()
        Field(lama, "Password lama", true) { lama = it }
        Field(baru, "Password baru", true) { baru = it }
        Button(onClick = { vm.changePassword(lama, baru) }, enabled = !vm.busy && baru.length >= 8) { Text("Ganti password") }
        HorizontalDivider()
        Text("Bearer Token (JWT, disamarkan)", style = MaterialTheme.typography.titleMedium)
        Text(vm.token.take(16) + "..." + vm.token.takeLast(6))
        OutlinedButton(onClick = { vm.refreshToken() }, enabled = !vm.busy) { Text("Refresh token") }
        OutlinedButton(onClick = { vm.load() }, enabled = !vm.busy) { Text("Refresh profil (uji Bearer Token)") }
        Button(onClick = { vm.logout() }, colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)) {
            Text("Logout & hapus token")
        }
    }
}

@Composable
private fun Field(value: String, label: String, secret: Boolean = false, onChange: (String) -> Unit) {
    OutlinedTextField(value, onChange, Modifier.fillMaxWidth(), label = { Text(label) }, singleLine = true,
        visualTransformation = if (secret) PasswordVisualTransformation() else VisualTransformation.None)
}
