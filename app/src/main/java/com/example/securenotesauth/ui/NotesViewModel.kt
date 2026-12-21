package com.example.securenotesauth.ui

import android.app.Application
import androidx.compose.runtime.*
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.securenotesauth.data.*
import com.example.securenotesauth.security.TokenManager
import kotlinx.coroutines.launch
import retrofit2.HttpException

class NotesViewModel(app: Application) : AndroidViewModel(app) {
    private val tm = TokenManager(app)
    private val api = RetrofitClient.createApi(tm)
    var loggedIn by mutableStateOf(tm.getToken() != null); private set
    var notes by mutableStateOf(listOf<Note>()); private set
    var error by mutableStateOf<String?>(null); private set
    var busy by mutableStateOf(false); private set

    var profile by mutableStateOf<Profile?>(null); private set
    var info by mutableStateOf<String?>(null); private set
    var token by mutableStateOf(tm.getToken().orEmpty()); private set

    init { if (loggedIn) load() }

    private fun run(block: suspend () -> Unit) = viewModelScope.launch {
        busy = true; error = null; info = null
        try { block() } catch (e: HttpException) {
            if (e.code() == 401 && loggedIn) clear()
            val body = e.response()?.errorBody()?.string().orEmpty()
            error = Regex("\"message\":\"(.*?)\"").find(body)?.groupValues?.get(1) ?: "Error ${e.code()}"
        } catch (e: Exception) { error = "Tidak dapat terhubung ke server" }
        token = tm.getToken().orEmpty()
        busy = false
    }

    private fun clear() { tm.clearToken(); notes = emptyList(); profile = null; loggedIn = false }

    fun auth(register: Boolean, nama: String, email: String, pass: String) = run {
        val b = AuthBody(email.trim(), pass, nama.trim())
        val s = if (register) api.register(b) else api.login(b)
        tm.saveToken(s.access); tm.saveRefresh(s.refresh); loggedIn = true
        profile = api.profile(); notes = api.notes()
    }
    fun load() = run { profile = api.profile(); notes = api.notes() }
    private fun keep(s: Session) { tm.saveToken(s.access); tm.saveRefresh(s.refresh) }
    fun updateProfile(nama: String, email: String, pass: String) = run {
        profile = api.updateProfile(Profile(nama.trim(), email.trim(), pass)); info = "Profil disimpan"
    }
    fun changePassword(old: String, new: String) = run { keep(api.password(PassBody(old, new))); info = "Password diganti" }
    fun refreshToken() = run { keep(api.refresh(RefreshBody(tm.getRefresh().orEmpty()))); info = "Token diperbarui" }
    fun save(n: Note) = run { if (n.id == 0) api.add(n) else api.edit(n.id, n); notes = api.notes() }
    fun delete(id: Int) = run { api.delete(id); notes = api.notes() }
    fun logout() = run { try { api.logout() } finally { clear() } }
}
