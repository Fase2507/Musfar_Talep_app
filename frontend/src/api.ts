import i18n from './i18n';
import { talepDegisimiBildir } from './talepDegisimleri';
import type {
  AmirFormKararIstegi,
  CopKutusuTalebi,
  DashboardDonem,
  FkfSofBelgeDurumu,
  Kullanici,
  PazarArastirmaIstegi,
  SatinAlmaDashboard,
  SatinAlmaKuyruguFiltresi,
  SatinAlmaOzet,
  Talep,
  TalepFiltresi,
  TalepGuncellemeIstegi,
  TalepTedarikciFormu,
  TopluCopeTasimaSonucu,
  TopluGeriYuklemeSonucu,
  Tedarikci,
  TedarikciFiltresi,
  TedarikciFormGonderimSonucu,
  TedarikciFormYazisma,
  TedarikciIstek,
  TedarikciSecim,
  TeklifIstegi,
} from './types';

export class ApiHatasi extends Error {
  readonly kod: string;
  readonly mesaj?: string;
  readonly durumKodu?: number;

  constructor(kod: string, mesaj?: string, durumKodu?: number) {
    super(mesaj ?? kod);
    this.name = 'ApiHatasi';
    this.kod = kod;
    this.mesaj = mesaj;
    this.durumKodu = durumKodu;
  }
}

const GECICI_SUNUCU_HATALARI = [500, 502, 503, 504];

interface SunucuHatasi {
  hata?: string;
  hataKodu?: string;
}

function seciliDil(): string {
  return i18n.resolvedLanguage ?? i18n.language ?? 'tr';
}

async function hataBilgisi(yanit: Response): Promise<ApiHatasi> {
  let govde: SunucuHatasi | null = null;
  const tip = (yanit.headers.get('content-type') ?? '').toLowerCase();
  if (tip.includes('application/json') || tip.includes('+json') || tip.includes('text/json')) {
    try {
      govde = (await yanit.clone().json()) as SunucuHatasi;
    } catch {
      govde = null;
    }
  }
  if (!govde) {
    try {
      const metin = await yanit.clone().text();
      const temiz = metin.trim();
      if (temiz.startsWith('{')) {
        govde = JSON.parse(temiz) as SunucuHatasi;
      }
    } catch {
      govde = null;
    }
  }
  const kod =
    govde?.hataKodu ??
    (GECICI_SUNUCU_HATALARI.includes(yanit.status)
      ? 'hata.sunucuyaUlasilamadi'
      : 'hata.istekBasarisiz');
  return new ApiHatasi(kod, govde?.hata, yanit.status);
}

async function istek<T>(yol: string, secenekler: RequestInit = {}): Promise<T> {
  const basliklar = new Headers(secenekler.headers);
  basliklar.set('Accept-Language', seciliDil());
  const token = localStorage.getItem('musfar.token');
  if (token) {
    basliklar.set('Authorization', `Bearer ${token}`);
  }
  let yanit: Response;
  try {
    yanit = await fetch(`/api${yol}`, { ...secenekler, headers: basliklar });
  } catch {
    throw new ApiHatasi('hata.sunucuyaUlasilamadi');
  }
  if (yanit.status === 401) {
    localStorage.removeItem('musfar.kullanici');
    localStorage.removeItem('musfar.token');
    window.dispatchEvent(new Event('musfar:oturum-suresi-doldu'));
  }
  if (!yanit.ok) {
    throw await hataBilgisi(yanit);
  }
  if (yanit.status === 204 || yanit.status === 202 || yanit.status === 201) {
    const govde = await yanit.text();
    if (!govde) {
      return undefined as T;
    }
    return JSON.parse(govde) as T;
  }
  return (await yanit.json()) as T;
}

function dosyaAdiAl(yanit: Response, varsayilan: string): string {
  const baslik = yanit.headers.get('Content-Disposition') ?? '';
  const utf8Eslesme = /filename\*=UTF-8''([^;\s]+)/i.exec(baslik);
  if (utf8Eslesme?.[1]) {
    try {
      return decodeURIComponent(utf8Eslesme[1]);
    } catch {
      return varsayilan;
    }
  }
  const eslesme = /filename="([^"]+)"/i.exec(baslik);
  return eslesme?.[1] ?? varsayilan;
}

export interface GirisYaniti {
  token: string;
  sonKullanma: string;
  kullanici: Kullanici;
}

export function girisYap(email: string, sifre: string): Promise<GirisYaniti> {
  return istek<GirisYaniti>('/auth/login', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ email, sifre }),
  });
}

export function kayitOl(adSoyad: string, email: string, sifre: string, birim: string): Promise<void> {
  return istek<void>('/auth/kayit', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ adSoyad, email, sifre, birim }),
  });
}

export function kayitDogrula(email: string, kod: string): Promise<GirisYaniti> {
  return istek<GirisYaniti>('/auth/kayit/dogrula', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ email, kod }),
  });
}

export function kayitKodYenile(email: string): Promise<void> {
  return istek<void>('/auth/kayit/kod-yenile', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ email }),
  });
}

export function sifreSifirlaIstek(email: string): Promise<void> {
  return istek<void>('/auth/sifre-sifirla', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ email }),
  });
}

export function sifreSifirlaDogrula(email: string, kod: string, yeniSifre: string): Promise<void> {
  return istek<void>('/auth/sifre-sifirla/dogrula', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ email, kod, yeniSifre }),
  });
}

export function cikisYap(token: string | null): Promise<void> {
  return istek<void>('/auth/logout', {
    method: 'POST',
    headers: token ? { Authorization: `Bearer ${token}` } : {},
  });
}

export function talepleriGetir(filtre: TalepFiltresi = {}): Promise<Talep[]> {
  const parametreler = new URLSearchParams();
  if (filtre.durum) parametreler.set('durum', filtre.durum);
  if (filtre.kategori) parametreler.set('kategori', filtre.kategori);
  if (filtre.arama?.trim()) parametreler.set('arama', filtre.arama.trim());
  if (filtre.birim) parametreler.set('birim', filtre.birim);
  if (filtre.talepEdenId !== undefined) parametreler.set('talepEdenId', String(filtre.talepEdenId));
  const sorgu = parametreler.toString();
  return istek<Talep[]>(`/talepler${sorgu ? `?${sorgu}` : ''}`);
}

export function rozetSayisiGetir(): Promise<{ sayi: number }> {
  return istek<{ sayi: number }>('/talepler/rozet');
}

export async function talebiOnayla(
  id: number | string,
  not: string,
): Promise<Talep> {
  const sonuc = await istek<Talep>(`/talepler/${id}/onayla`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ not }),
  });
  talepDegisimiBildir('onay', [Number(id)]);
  return sonuc;
}

export async function talebiReddet(
  id: number | string,
  gerekce: string,
): Promise<Talep> {
  const sonuc = await istek<Talep>(`/talepler/${id}/reddet`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ gerekce }),
  });
  talepDegisimiBildir('red', [Number(id)]);
  return sonuc;
}

export function talepGetir(id: number | string): Promise<Talep> {
  return istek<Talep>(`/talepler/${id}`);
}

export function talepPdfIndir(talepId: number | string): Promise<void> {
  return belgeIndir(
    `/api/talepler/${talepId}/pdf`,
    `musfar-talep-${talepId}.pdf`,
  );
}

export async function talebiSil(id: number | string): Promise<void> {
  await istek<void>(`/talepler/${id}`, { method: 'DELETE' });
  talepDegisimiBildir('silme', [Number(id)]);
}

export async function talepleriCopeTasima(ids: number[]): Promise<TopluCopeTasimaSonucu> {
  const sonuc = await istek<TopluCopeTasimaSonucu>('/talepler/toplu-cope-tasima', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(ids),
  });
  if (sonuc.tasinan > 0) {
    talepDegisimiBildir('silme', ids);
  }
  return sonuc;
}

export function silinenTalepleriGetir(arama = ''): Promise<CopKutusuTalebi[]> {
  const parametreler = new URLSearchParams();
  if (arama.trim()) parametreler.set('arama', arama.trim());
  const sorgu = parametreler.toString();
  return istek<CopKutusuTalebi[]>(`/talepler/cop-kutusu${sorgu ? `?${sorgu}` : ''}`);
}

export async function talebiGeriYukle(id: number | string): Promise<Talep> {
  const sonuc = await istek<Talep>(`/talepler/${id}/geri-yukle`, { method: 'POST' });
  talepDegisimiBildir('geriYukleme', [Number(id)]);
  return sonuc;
}

export async function talepleriTopluGeriYukle(ids: number[]): Promise<TopluGeriYuklemeSonucu> {
  const sonuc = await istek<TopluGeriYuklemeSonucu>('/talepler/cop-kutusu/toplu-geri-yukle', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(ids),
  });
  if (sonuc.geriYuklenen > 0) {
    talepDegisimiBildir('geriYukleme', ids);
  }
  return sonuc;
}

export async function talebiKaliciSil(id: number | string): Promise<void> {
  await istek<void>(`/talepler/${id}/kalici`, { method: 'DELETE' });
  talepDegisimiBildir('silme', [Number(id)]);
}

export async function talepleriKaliciSil(ids: number[]): Promise<void> {
  await istek<void>(`/talepler/cop-kutusu/toplu-silme`, {
    method: 'DELETE',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(ids),
  });
  talepDegisimiBildir('silme', ids);
}

export async function talepleriHepsiniKaliciSil(): Promise<void> {
  await istek<void>(`/talepler/cop-kutusu/toplu-silme`, { method: 'DELETE' });
  talepDegisimiBildir('silme');
}

export function satinAl(id: number | string): Promise<Talep> {
  return istek<Talep>(`/talepler/${id}/satin-al`, { method: 'POST' });
}

export function teslimEt(id: number | string): Promise<Talep> {
  return istek<Talep>(`/talepler/${id}/teslim-et`, { method: 'POST' });
}

export function pazarArastirmaBaslat(
  talepId: number | string,
  veri: PazarArastirmaIstegi,
): Promise<Talep> {
  return istek<Talep>(`/talepler/${talepId}/pazar-arastirma-baslat`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(veri),
  });
}

export function tedarikcileriGetir(filtre: TedarikciFiltresi = {}): Promise<Tedarikci[]> {
  const p = new URLSearchParams();
  if (filtre.sektor?.trim()) p.set('sektor', filtre.sektor.trim());
  if (filtre.arama?.trim()) p.set('arama', filtre.arama.trim());
  if (filtre.aktif !== undefined) p.set('aktif', String(filtre.aktif));
  const s = p.toString();
  return istek<Tedarikci[]>(`/tedarikciler${s ? `?${s}` : ''}`);
}

export function tedarikciGetir(id: number | string): Promise<Tedarikci> {
  return istek<Tedarikci>(`/tedarikciler/${id}`);
}

export function tedarikciOlustur(veri: TedarikciIstek): Promise<Tedarikci> {
  return istek<Tedarikci>('/tedarikciler', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(veri),
  });
}

export function tedarikciGuncelle(id: number | string, veri: TedarikciIstek): Promise<Tedarikci> {
  return istek<Tedarikci>(`/tedarikciler/${id}`, {
    method: 'PUT',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(veri),
  });
}

export function tedarikciPasiflestir(id: number | string): Promise<void> {
  return istek<void>(`/tedarikciler/${id}`, { method: 'DELETE' });
}

export function talepTedarikcileri(talepId: number | string): Promise<TedarikciSecim[]> {
  return istek<TedarikciSecim[]>(`/tedarikciler/talep/${talepId}`);
}

export function teklifKaydet(
  talepId: number | string,
  veri: TeklifIstegi,
): Promise<Talep> {
  return istek<Talep>(`/talepler/${talepId}/teklif-kaydet`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(veri),
  });
}

export function satinalmaFormuOlustur(talepId: number | string): Promise<Talep> {
  return istek<Talep>(`/talepler/${talepId}/satinalma-formu-olustur`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({}),
  });
}

export async function fkfSofIndir(talepId: number | string): Promise<void> {
  const url = `/api/talepler/${talepId}/fkf-sof-indir`;
  const yanit = await fetch(url, {
    headers: {
      Authorization: `Bearer ${localStorage.getItem('musfar.token') ?? ''}`,
      'Accept-Language': seciliDil(),
    },
  });
  if (!yanit.ok) {
    throw await hataBilgisi(yanit);
  }
  const blob = await yanit.blob();
  const dosyaAdi = dosyaAdiAl(yanit, `musfar-${talepId}-fkf-sof.xlsx`);
  const nesneUrl = URL.createObjectURL(blob);
  const baglanti = document.createElement('a');
  baglanti.href = nesneUrl;
  baglanti.download = dosyaAdi;
  document.body.appendChild(baglanti);
  baglanti.click();
  baglanti.remove();
  URL.revokeObjectURL(nesneUrl);
}

export function fkfSofDurumuGetir(talepId: number | string): Promise<FkfSofBelgeDurumu> {
  return istek<FkfSofBelgeDurumu>(`/talepler/${talepId}/fkf-sof`);
}

export function fkfSofGonder(talepId: number | string, dosya: File): Promise<FkfSofBelgeDurumu> {
  const veri = new FormData();
  veri.append('dosya', dosya);
  return istek<FkfSofBelgeDurumu>(`/talepler/${talepId}/fkf-sof/gonder`, {
    method: 'POST',
    body: veri,
  });
}

export function fkfSofYoneticiYukle(talepId: number | string, dosya: File): Promise<FkfSofBelgeDurumu> {
  const veri = new FormData();
  veri.append('dosya', dosya);
  return istek<FkfSofBelgeDurumu>(`/talepler/${talepId}/fkf-sof/yonetici-yukle`, {
    method: 'POST',
    body: veri,
  });
}

async function belgeIndir(url: string, varsayilanAd: string): Promise<void> {
  const yanit = await fetch(url, {
    headers: {
      Authorization: `Bearer ${localStorage.getItem('musfar.token') ?? ''}`,
      'Accept-Language': seciliDil(),
    },
  });
  if (!yanit.ok) {
    throw await hataBilgisi(yanit);
  }
  const blob = await yanit.blob();
  const dosyaAdi = dosyaAdiAl(yanit, varsayilanAd);
  const nesneUrl = URL.createObjectURL(blob);
  const baglanti = document.createElement('a');
  baglanti.href = nesneUrl;
  baglanti.download = dosyaAdi;
  document.body.appendChild(baglanti);
  baglanti.click();
  baglanti.remove();
  URL.revokeObjectURL(nesneUrl);
}

export function fkfSofSatinAlmaDosyaIndir(
  talepId: number | string,
  dosyaAdi?: string | null,
): Promise<void> {
  return belgeIndir(
    `/api/talepler/${talepId}/fkf-sof/satin-alma-dosya`,
    dosyaAdi || `musfar-${talepId}-fkf-sof.xlsx`,
  );
}

export function fkfSofYoneticiDosyaIndir(
  talepId: number | string,
  dosyaAdi?: string | null,
): Promise<void> {
  return belgeIndir(
    `/api/talepler/${talepId}/fkf-sof/yonetici-dosya`,
    dosyaAdi || `musfar-${talepId}-fkf-sof-onayli.xlsx`,
  );
}

export function satinalmaFormuGonder(
  talepId: number | string,
  tedarikciId: number,
  disTanim: string,
  denemeKimligi: string,
  dosya?: File | null,
): Promise<TedarikciFormGonderimSonucu[]> {
  const veri = new FormData();
  veri.append('tedarikciId', String(tedarikciId));
  veri.append('disTanim', disTanim);
  veri.append('denemeKimligi', denemeKimligi);
  if (dosya) {
    veri.append('dosya', dosya);
  }
  return istek<TedarikciFormGonderimSonucu[]>(`/talepler/${talepId}/satinalma-formu-gonder`, {
    method: 'POST',
    body: veri,
  });
}

export function tedarikciFormlariGetir(talepId: number | string): Promise<TedarikciFormYazisma[]> {
  return istek<TedarikciFormYazisma[]>(`/talepler/${talepId}/tedarikci-formlari`);
}

export function tedarikciFormuYukle(
  talepId: number | string,
  tedarikciId: number,
  dosya: File,
  not: string,
): Promise<TalepTedarikciFormu> {
  const veri = new FormData();
  veri.append('tedarikciId', String(tedarikciId));
  veri.append('dosya', dosya);
  if (not.trim()) {
    veri.append('not', not.trim());
  }
  return istek<TalepTedarikciFormu>(`/talepler/${talepId}/tedarikci-formu-yukle`, {
    method: 'POST',
    body: veri,
  });
}

export function tedarikciFormuAmirKarar(
  talepId: number | string,
  kayitId: number,
  veri: AmirFormKararIstegi,
): Promise<TalepTedarikciFormu> {
  return istek<TalepTedarikciFormu>(`/talepler/${talepId}/tedarikci-formu/${kayitId}/amir-karar`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(veri),
  });
}

export function tedarikciFormuDosyaUrl(talepId: number | string, kayitId: number): string {
  return `/api/talepler/${talepId}/tedarikci-formu/${kayitId}/dosya`;
}

export async function tedarikciFormuDosyaIndir(
  talepId: number | string,
  kayitId: number,
  dosyaAdi: string,
): Promise<void> {
  const yanit = await fetch(tedarikciFormuDosyaUrl(talepId, kayitId), {
    headers: { Authorization: `Bearer ${localStorage.getItem('musfar.token') ?? ''}` },
  });
  if (!yanit.ok) {
    throw await hataBilgisi(yanit);
  }
  const blob = await yanit.blob();
  const url = URL.createObjectURL(blob);
  const baglanti = document.createElement('a');
  baglanti.href = url;
  baglanti.download = dosyaAdi || `tedarikci-formu-${kayitId}.pdf`;
  document.body.appendChild(baglanti);
  baglanti.click();
  baglanti.remove();
  URL.revokeObjectURL(url);
}

export function kuyrukListele(filtre: SatinAlmaKuyruguFiltresi = {}): Promise<Talep[]> {
  const p = new URLSearchParams();
  if (filtre.durum) p.set('durum', filtre.durum);
  if (filtre.birim) p.set('birim', filtre.birim);
  if (filtre.arama?.trim()) p.set('arama', filtre.arama.trim());
  const s = p.toString();
  return istek<Talep[]>(`/satin-alma/kuyruk${s ? `?${s}` : ''}`);
}

export function kuyrukSirala(siralar: Map<number, number>): Promise<void> {
  return istek<void>('/satin-alma/kuyruk/sirala', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(Object.fromEntries(siralar)),
  });
}

export function satinAlmaOzet(filtre: { durum?: string; birim?: string } = {}): Promise<SatinAlmaOzet> {
  const p = new URLSearchParams();
  if (filtre.durum) p.set('durum', filtre.durum);
  if (filtre.birim) p.set('birim', filtre.birim);
  const s = p.toString();
  return istek<SatinAlmaOzet>(`/satin-alma/ozet${s ? `?${s}` : ''}`);
}

export function satinAlmaDashboard(donem: DashboardDonem = 'tumu'): Promise<SatinAlmaDashboard> {
  return istek<SatinAlmaDashboard>(`/satin-alma/dashboard?donem=${encodeURIComponent(donem)}`);
}

export function talepOlustur(veri: FormData): Promise<Talep> {
  return istek<Talep>('/talepler', { method: 'POST', body: veri });
}

export async function talepGuncelle(
  id: number | string,
  veri: TalepGuncellemeIstegi | FormData,
): Promise<Talep> {
  if (veri instanceof FormData) {
    return istek<Talep>(`/talepler/${id}`, { method: 'PUT', body: veri });
  }
  return istek<Talep>(`/talepler/${id}`, {
    method: 'PUT',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(veri),
  });
}

export interface KullaniciYaniti2 {
  id: number;
  adSoyad: string;
  email: string;
  rol: string;
  rolEtiketi: string;
  birim: string;
  aktif?: boolean;
  olusturulmaTarihi?: string;
}

export function adminKullanicilariGetir(arama = '', rol = '', aktif?: boolean): Promise<KullaniciYaniti2[]> {
  const p = new URLSearchParams();
  if (arama.trim()) p.set('arama', arama.trim());
  if (rol) p.set('rol', rol);
  if (aktif !== undefined) p.set('aktif', String(aktif));
  const s = p.toString();
  return istek<KullaniciYaniti2[]>(`/admin/kullanicilar${s ? `?${s}` : ''}`);
}

export function adminKullaniciOlustur(veri: { adSoyad: string; email: string; rol: string; birim: string; sifre?: string }): Promise<KullaniciYaniti2> {
  return istek<KullaniciYaniti2>('/admin/kullanicilar', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(veri),
  });
}

export function adminKullaniciGuncelle(id: number, veri: { adSoyad: string; email: string; rol: string; birim: string }): Promise<KullaniciYaniti2> {
  return istek<KullaniciYaniti2>(`/admin/kullanicilar/${id}`, {
    method: 'PUT',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(veri),
  });
}

export function adminKullaniciAktiflestir(id: number): Promise<void> {
  return istek<void>(`/admin/kullanicilar/${id}/aktiflestir`, { method: 'POST' });
}

export function adminKullaniciPasiflestir(id: number): Promise<void> {
  return istek<void>(`/admin/kullanicilar/${id}/pasiflestir`, { method: 'POST' });
}

export function adminKullaniciSifreSifirla(id: number): Promise<void> {
  return istek<void>(`/admin/kullanicilar/${id}/sifre-sifirla`, { method: 'POST' });
}

export function adminKullaniciSil(id: number): Promise<void> {
  return istek<void>(`/admin/kullanicilar/${id}`, { method: 'DELETE' });
}
