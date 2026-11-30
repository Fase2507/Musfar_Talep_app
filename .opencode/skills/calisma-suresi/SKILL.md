---
name: calisma-suresi
description: Bugün kaç saat çalışıldığını, ilk git commit'inden şimdiye kadar geçen süreyi hesaplar. Use ONLY when the user says "kaç saat çalıştık", "bugün kaç saat", "ne kadar çalıştık", "çalışma süresi", "work hours today" veya benzeri bir süre sorgusu.
---

# Çalışma Süresi

Bu skill'in tek görevi bugün çalışılan süreyi hesaplayıp kısaca raporlamaktır.

## Kaynak

- Kullanıcı mesajda açık başlangıç saati verirse o saati kullan (ör. `09:30`'dan beri).
- Açık saat yoksa başlangıç, bugün atılan **ilk git commit** zamanıdır.
- Bitiş daima komutun çalıştığı andaki yerel saatidir.
- Bugün commit yoksa ve kullanıcı başlangıç saati vermediyse tahmin yapma; `Bugün commit bulunamadı; başlangıç saatini verirsen hesaplarım.` de.

## Hesaplama

Aşağıdaki komut repo kökünde çalıştırılır:

```powershell
$gun = (Get-Date).ToString("yyyy-MM-dd")
$simdi = [DateTimeOffset]::Now
$commitler = @(git log --since="$gun 00:00:00" --until="$gun 23:59:59" --format="%cI")
if ($commitler.Count -eq 0) {
  "Bugün commit bulunamadı; başlangıç saatini verirsen hesaplarım."
} else {
  $baslangic = [DateTimeOffset]::Parse(($commitler | Sort-Object | Select-Object -First 1))
  $sure = $simdi - $baslangic
  $dakika = [int][math]::Floor($sure.TotalMinutes)
  "Başlangıç: $($baslangic.ToString('HH:mm:ss zzz'))"
  "Şimdi: $($simdi.ToString('HH:mm:ss zzz'))"
  "Toplam: $([int][math]::Floor($dakika / 60)) sa $($dakika % 60) dk"
}
```

Kullanıcı `09:30` gibi bir başlangıç verdiyse `$baslangic` değerini o saate göre ayarla; commit aramasını atla.

## Sınırlar

- Dosya değiştirme, commit/push, test, build veya başka görev yapma.
- Secret/değişken değerlerini okuma veya gösterme.
- UTC ve yerel saati karıştırma; çıktıda saat dilimini göster.
- Tahmin yerine kaynak belirsizliğini açıkça söyle.
