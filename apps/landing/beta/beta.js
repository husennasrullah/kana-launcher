const form = document.querySelector('form');
const notice = document.querySelector('#notice');
const version = document.querySelector('#version');
const buttons = [...form.querySelectorAll('button')];
const busy = value => buttons.forEach(button => { button.disabled = value; });
let release;
const hash = async blob => Array.from(new Uint8Array(await crypto.subtle.digest('SHA-256', await blob.arrayBuffer())),
  byte => byte.toString(16).padStart(2,'0')).join('');
async function load() {
  try {
    const response = await fetch('/download/version', {cache:'no-store'});
    release = (await response.json()).data;
    const date = new Date(release.date).toLocaleDateString('id-ID', {dateStyle:'long',timeZone:'Asia/Jakarta'});
    version.textContent = release.version + ' · ' + date + ' · Android 8 atau lebih baru';
    for (const button of buttons) {
      const file = release.files.find(f => f.id === button.value);
      button.textContent = 'Unduh APK ↓  ·  ' + (file.bytes / 1e6).toFixed(1) + ' MB';
      document.querySelector('#hashes').textContent += 'kana-' + file.id + '.apk\n' + file.sha256 + '\n';
    }
    busy(false);
  } catch {
    version.textContent = 'Versi beta belum tersedia. Muat ulang halaman sebentar lagi.';
  }
}
form.addEventListener('submit', async event => {
  event.preventDefault();
  if (!release || !event.submitter || event.submitter.disabled) return;
  const id = event.submitter.value;
  const name = 'kana-' + id + '.apk';
  busy(true);
  notice.textContent = 'Mengunduh ' + name + '…';
  try {
    const response = await fetch('/download/' + name, {
      method:'POST', cache:'no-store', headers:{'Content-Type':'application/json'},
      body:JSON.stringify({code:form.querySelector('input').value.trim()})
    });
    if ([400,401].includes(response.status)) throw Error('Kode akses beta tidak cocok.');
    if (response.status === 429) throw Error('Terlalu banyak percobaan. Coba lagi dalam 10 menit.');
    if (!response.ok) throw Error('Unduhan gagal. Coba lagi sebentar.');
    const blob = await response.blob();
    const file = release.files.find(f => f.id === id);
    if (blob.size !== file.bytes || await hash(blob) !== file.sha256) throw Error('Berkas berubah. Muat ulang halaman dan coba lagi.');
    const link = document.createElement('a');
    link.download = name;
    link.href = URL.createObjectURL(blob);
    link.click();
    setTimeout(() => URL.revokeObjectURL(link.href), 60000);
    notice.textContent = 'Berkas terverifikasi. Buka ' + name + ' di folder Unduhan.';
  } catch (err) {
    notice.textContent = err instanceof TypeError ? 'Periksa koneksi internet lalu coba lagi.' : err.message;
  } finally { busy(false); }
});
load();
