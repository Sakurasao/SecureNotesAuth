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

[index.1.php](https://github.com/user-attachments/files/36631932/index.1.php)
<?php
header('Content-Type: application/json'); header('Cache-Control: no-store');
$db = new PDO('sqlite:' . __DIR__ . '/data.db');
$db->setAttribute(PDO::ATTR_ERRMODE, PDO::ERRMODE_EXCEPTION);
$db->exec('CREATE TABLE IF NOT EXISTS users(id INTEGER PRIMARY KEY, nama TEXT, email TEXT UNIQUE, pass TEXT, gagal INTEGER DEFAULT 0, kunci INTEGER DEFAULT 0);
CREATE TABLE IF NOT EXISTS tokens(hash TEXT PRIMARY KEY, uid INTEGER, jenis TEXT, exp INTEGER);
CREATE TABLE IF NOT EXISTS notes(id INTEGER PRIMARY KEY, uid INTEGER, judul TEXT, isi TEXT, waktu INTEGER)');

function q($sql, $p = []) { global $db; $s = $db->prepare($sql); $s->execute($p); return $s; }
function out($d, $c = 200) { http_response_code($c); echo json_encode($d); exit; }
function err($m, $c) { out(['message' => $m], $c); }
function h($t) { return hash('sha256', $t); }
function b64($s) { return rtrim(strtr(base64_encode($s), '+/', '-_'), '='); }
function jwt($uid) {
    $f = __DIR__ . '/secret.key';
    if (!file_exists($f)) file_put_contents($f, bin2hex(random_bytes(32)));
    $d = b64(json_encode(['alg' => 'HS256', 'typ' => 'JWT'])) . '.' . b64(json_encode(['sub' => $uid, 'exp' => time() + 900, 'jti' => bin2hex(random_bytes(8))]));
    return $d . '.' . b64(hash_hmac('sha256', $d, file_get_contents($f), true));
}
function sesi($uid, $nama) {
    $a = jwt($uid); $r = bin2hex(random_bytes(32));
    q('INSERT INTO tokens VALUES(?,?,?,?)', [h($a), $uid, 'a', time() + 900]);
    q('INSERT INTO tokens VALUES(?,?,?,?)', [h($r), $uid, 'r', time() + 604800]);
    out(['access' => $a, 'refresh' => $r, 'nama' => $nama]);
}
$path = explode('server_auth_php/', parse_url($_SERVER['REQUEST_URI'], PHP_URL_PATH))[1] ?? '';
[$route, $id] = array_pad(explode('/', $path), 2, null);
$m = $_SERVER['REQUEST_METHOD'];
$in = json_decode(file_get_contents('php://input'), true) ?: [];
$email = strtolower(trim($in['email'] ?? '')); $pw = $in['password'] ?? '';

if ($route === 'register' && $m === 'POST') {
    $nama = trim($in['nama'] ?? '');
    if ($nama === '' || !filter_var($email, FILTER_VALIDATE_EMAIL)) err('Nama atau email tidak valid', 422);
    if (strlen($pw) < 8 || !preg_match('/[A-Za-z]/', $pw) || !preg_match('/\d/', $pw)) err('Password minimal 8 karakter, ada huruf dan angka', 422);
    if (q('SELECT 1 FROM users WHERE email=?', [$email])->fetch()) err('Email sudah terdaftar', 409);
    q('INSERT INTO users(nama,email,pass) VALUES(?,?,?)', [$nama, $email, password_hash($pw, PASSWORD_BCRYPT)]);
    sesi($db->lastInsertId(), $nama);
}
if ($route === 'login' && $m === 'POST') {
    $u = q('SELECT * FROM users WHERE email=?', [$email])->fetch();
    if ($u && $u['kunci'] > time()) err('Terlalu banyak percobaan. Coba lagi 5 menit.', 429);
    if (!$u || !password_verify($pw, $u['pass'])) {
        if ($u) { $g = $u['gagal'] + 1; q('UPDATE users SET gagal=?, kunci=? WHERE id=?', [$g % 5, $g >= 5 ? time() + 300 : 0, $u['id']]); }
        err('Email atau password salah', 401);
    }
    q('UPDATE users SET gagal=0 WHERE id=?', [$u['id']]);
    sesi($u['id'], $u['nama']);
}
if ($route === 'refresh' && $m === 'POST') {
    $k = h($in['refresh'] ?? '');
    $t = q("SELECT u.id, u.nama FROM tokens t JOIN users u ON u.id=t.uid WHERE hash=? AND jenis='r' AND exp>?", [$k, time()])->fetch();
    if (!$t) err('Sesi habis', 401);
    q('DELETE FROM tokens WHERE hash=?', [$k]);
    sesi($t['id'], $t['nama']);
}

$bearer = preg_replace('/^Bearer\s+/i', '', $_SERVER['HTTP_AUTHORIZATION'] ?? '');
$t = q("SELECT uid FROM tokens WHERE hash=? AND jenis='a' AND exp>?", [h($bearer), time()])->fetch();
if (!$t) err('Token tidak valid', 401);
$uid = $t['uid'];

if ($route === 'logout') { q('DELETE FROM tokens WHERE uid=?', [$uid]); out(['message' => 'ok']); }
$u = q('SELECT * FROM users WHERE id=?', [$uid])->fetch();
if ($route === 'profile') {
    if ($m === 'PUT') {
        $nama = trim($in['nama'] ?? '');
        if ($nama === '' || !filter_var($email, FILTER_VALIDATE_EMAIL)) err('Nama atau email tidak valid', 422);
        if ($email !== $u['email'] && !password_verify($pw, $u['pass'])) err('Isi password saat ini untuk ganti email', 403);
        if (q('SELECT 1 FROM users WHERE email=? AND id<>?', [$email, $uid])->fetch()) err('Email sudah dipakai', 409);
        q('UPDATE users SET nama=?, email=? WHERE id=?', [$nama, $email, $uid]);
        out(['nama' => $nama, 'email' => $email]);
    }
    out(['nama' => $u['nama'], 'email' => $u['email']]);
}
if ($route === 'password' && $m === 'PUT') {
    $baru = $in['baru'] ?? '';
    if (!password_verify($pw, $u['pass'])) err('Password lama salah', 403);
    if (strlen($baru) < 8 || !preg_match('/[A-Za-z]/', $baru) || !preg_match('/\d/', $baru)) err('Password baru minimal 8, ada huruf dan angka', 422);
    q('UPDATE users SET pass=? WHERE id=?', [password_hash($baru, PASSWORD_BCRYPT), $uid]);
    q('DELETE FROM tokens WHERE uid=?', [$uid]);
    sesi($uid, $u['nama']);
}
if ($route === 'notes') {
    if ($m === 'GET') out(q('SELECT id,judul,isi,waktu FROM notes WHERE uid=? ORDER BY waktu DESC', [$uid])->fetchAll(PDO::FETCH_ASSOC));
    if ($m === 'DELETE') q('DELETE FROM notes WHERE id=? AND uid=?', [$id, $uid]);
    else {
        $j = trim($in['judul'] ?? ''); $isi = $in['isi'] ?? '';
        if ($j === '' || strlen($j) > 200 || strlen($isi) > 10000) err('Judul wajib diisi atau teks terlalu panjang', 422);
        if ($m === 'POST') q('INSERT INTO notes(uid,judul,isi,waktu) VALUES(?,?,?,?)', [$uid, $j, $isi, time()]);
        else q('UPDATE notes SET judul=?,isi=?,waktu=? WHERE id=? AND uid=?', [$j, $isi, time(), $id, $uid]);
    }
    out(['message' => 'ok']);
}
err('Endpoint tidak ditemukan', 404);
