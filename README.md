# Catatan - Tugas Pertemuan13 (SecureNotesAuth)

Aplikasi catatan pribadi Android (Kotlin, Jetpack Compose) dengan authentication, authorization, dan Bearer Token.

**Nama:** Fadhlullah Hanif  
**NIM:** 241080200112  
**Tugas:** Pertemuan 13, Authentication, Token, Permission, Privacy & Data Protection

> Backend memakai REST API PHP + SQLite di home server pribadi, bukan Supabase.

## Fitur
- Daftar, login, dan logout
- Catatan per akun: tambah, edit, hapus, cari
- Pengaturan akun: ubah nama, email, password, refresh token

## Keamanan
- Password di-hash dengan BCrypt; login dikunci 5 menit setelah 5 kali salah
- Access token JWT (15 menit) dan refresh token (7 hari), bisa dicabut saat logout
- `AuthInterceptor` menambahkan `Authorization: Bearer <token>` ke request
- Authorization: server hanya memberi catatan milik pemilik token
- Token disimpan di `EncryptedSharedPreferences`
- `FLAG_SECURE` dan kunci layar perangkat (jika diaktifkan)
- Koneksi lewat Tailscale (terenkripsi WireGuard); API-nya sendiri HTTP, bukan HTTPS

## Endpoint
| Method | Path | Token |
|---|---|---|
| POST | `register`, `login`, `refresh` | tidak |
| GET, PUT | `profile` | ya |
| PUT | `password` | ya |
| GET, POST, PUT, DELETE | `notes` | ya |
| POST | `logout` | ya |

## Dokumentasi

### 1. Home server (CasaOS)
API berjalan sebagai container `auth-api`.
<img width="1823" height="992" alt="Screenshot 2026-12-21 113537" src="https://github.com/user-attachments/assets/5653e936-6705-46b2-a43e-678a869facec" />


### 2. File API dan database
`index.php` dan `data.db` di `/DATA/AppData/auth_api`.
<img width="1823" height="992" alt="Screenshot 2026-12-21 113532" src="https://github.com/user-attachments/assets/f6137e41-7e00-4f77-b691-0094b40c5b50" />


### 3. Koneksi Tailscale
PC dan server terhubung dalam satu jaringan.
<img width="1010" height="793" alt="Screenshot 2026-12-21 113546" src="https://github.com/user-attachments/assets/c480b2c4-1484-4c33-b6f2-39f85af604ed" />


### 4. Login
<img width="1920" height="1038" alt="Screenshot 2026-12-21 113131" src="https://github.com/user-attachments/assets/f47a473c-bbb3-4935-b238-c12e50635a47" />


### 5. Halaman catatan
<img width="1920" height="1038" alt="Screenshot 2026-12-21 113210" src="https://github.com/user-attachments/assets/180be886-79fb-48ce-86fd-2c8491d4dfbd" />


### 6. Pengaturan akun dan token
<img width="1920" height="1038" alt="Screenshot 2026-12-21 113215" src="https://github.com/user-attachments/assets/011ddf5f-0bf5-4d6e-a471-45ca07485ce6" />


## Menjalankan
1. Salin `server_auth_php/index.php` ke `/DATA/AppData/auth_api`, lalu jalankan:
```bash
sudo docker run -d --name auth-api --restart unless-stopped -p 8088:8000 \
  -v /DATA/AppData/auth_api:/app php:8.3-cli php -S 0.0.0.0:8000 /app/index.php
```
2. Sesuaikan IP server di `RetrofitClient.kt` dan `network_security_config.xml`.
3. Buka project di Android Studio, Run, lalu daftar akun.

Php Index
Lihat [server_auth_php/index.php](server_auth_php/index.php).
