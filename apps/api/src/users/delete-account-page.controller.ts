import { Controller, Get, Header, Res } from '@nestjs/common';
import { ApiExcludeController } from '@nestjs/swagger';
import { Response } from 'express';

/** Memakai endpoint yang sama dengan aplikasi (login lalu hapus), jadi rate limit-nya ikut berlaku. */
const PAGE = `<!doctype html>
<html lang="id">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>Hapus akun Kana Parent</title>
<style>
body{font-family:system-ui,sans-serif;max-width:30rem;margin:2rem auto;padding:0 1.25rem;line-height:1.5;color:#17263b}
label{display:block;margin-top:1rem;font-weight:600}
input[type=email],input[type=password]{width:100%;box-sizing:border-box;padding:.7rem;font-size:1rem;border:1px solid #8895a7;border-radius:.5rem}
button{margin-top:1.25rem;width:100%;padding:.8rem;font-size:1rem;font-weight:600;color:#fff;background:#b3261e;border:0;border-radius:.5rem}
button:disabled{opacity:.6}
#status{margin-top:1rem;font-weight:600}
</style>
</head>
<body>
<h1>Hapus akun Kana Parent</h1>
<p>Yang dihapus permanen: profil orang tua, semua HP anak yang terhubung, daftar aplikasi, jadwal, riwayat pemakaian, dan langganan. Sisa masa langganan hangus.</p>
<p>Setelah dihapus, perlindungan di HP anak ikut lepas saat HP itu terhubung ke internet.</p>
<form id="form">
<label for="email">Email</label>
<input id="email" type="email" autocomplete="username" required>
<label for="password">Password</label>
<input id="password" type="password" autocomplete="current-password" required>
<label><input id="agree" type="checkbox" required> Saya mengerti data tidak bisa dikembalikan</label>
<button id="submit">Hapus akun permanen</button>
</form>
<p id="status" role="status"></p>
<script>
const $ = (id) => document.getElementById(id);
async function post(path, body, token) {
  const res = await fetch(path, {
    method: 'POST',
    headers: Object.assign({ 'content-type': 'application/json' }, token ? { authorization: 'Bearer ' + token } : {}),
    body: JSON.stringify(body),
  });
  const json = await res.json().catch(() => null);
  if (!res.ok) throw new Error((json && json.message) || 'Terjadi kesalahan. Coba lagi.');
  return json.data;
}
$('form').addEventListener('submit', async (event) => {
  event.preventDefault();
  $('submit').disabled = true;
  $('status').textContent = 'Menghapus…';
  try {
    const password = $('password').value;
    const session = await post('/auth/login', { email: $('email').value.trim(), password });
    await post('/users/me/delete', { password }, session.accessToken);
    $('form').remove();
    $('status').textContent = 'Akun dan datanya sudah dihapus.';
  } catch (error) {
    $('status').textContent = error instanceof TypeError ? 'Tidak bisa terhubung ke server.' : error.message;
    $('submit').disabled = false;
  }
});
</script>
</body>
</html>`;

/** Halaman publik yang diminta Google Play: hapus akun tanpa harus memasang aplikasi. */
@ApiExcludeController()
@Controller('hapus-akun')
export class DeleteAccountPageController {
  @Get()
  @Header('Cache-Control', 'no-store')
  page(@Res() response: Response) {
    response.type('html').send(PAGE);
  }
}
