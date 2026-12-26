# TidySort (Fabric, Minecraft 26.2)

Yalnızca istemciye kurulan envanter sıralama modu. ClientSort'tan esinlenildi, kodu baştan yazıldı.

## Butonlar
Sandık açıkken hem sandık hem envanter satırının sağ üstünde dört buton çıkar: sırala, hepsini aktar,
aynı eşyaları aktar, yığınları tamamla. Envanterin "hepsini aktar" butonu hotbar'a dokunmaz.
Hotbar'ın sıralama butonu pencerenin sağındadır. Sırala'ya Shift (miktar), Ctrl (isim) veya Alt (kimlik) ile basılabilir.
"Hepsini aktar" ve "yığınları tamamla" için tuş Kontroller menüsünden atanabilir.

Buton ikonları [ClientSort](https://github.com/TerminalMC/ClientSort)'tan alınmıştır (Apache-2.0, bkz. NOTICE).

## Tuşlar (envanter veya sandık açıkken, imleç bir yuvanın üstünde)
| Tuş | İş |
|---|---|
| Orta tık / R | İmlecin olduğu bölümü sırala (sandık, envanter veya hotbar) |
| T | Karşı tarafta da bulunan eşyaları oraya aktar |
| K | Sıralama türü: İsim → Eşya kimliği → Miktar |

Tuşlar Seçenekler > Kontroller menüsünden değiştirilebilir.
Yaratıcı modda dolu yuvaya orta tık eşyayı kopyalar (oyunun kendi davranışı); R kullan.

## Ayarlar: config/tidysort.json
- `clicksPerTick` (1-100, varsayılan 8): sunucu tıklamaları geri alıyorsa 1-2 yap.
- `debug`: her tıklamayı loga yazar.

## Jar'ı derlemek
**GitHub ile:** yeni bir depo aç, bu klasörün içindekilerin tamamını (`.github` dahil) yükle.
Actions sekmesinde `build` bitince `tidysort-jar` dosyasını indir.

**Bilgisayarda:** JDK 25 kur, klasörde `gradlew build` (Windows) veya `./gradlew build` çalıştır.
Jar `build/libs/` içinde oluşur.

## Kurulum
Fabric Loader + Fabric API (26.2) kurulu olmalı. Jar'ı `.minecraft/mods` içine at.

Sunucuda kullanmadan önce kurallarını kontrol et; bazıları envanter modlarını yasaklar.
