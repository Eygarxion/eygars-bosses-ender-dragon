<p align="center"><img src="docs/logo.png" width="256" alt="Eygar's Bosses - Ender Dragon logosu"></p>

# Eygar's Bosses - Ender Dragon

Minecraft 1.21.1 için vanilla Ender Ejderhası'nı oyun sonu boss savaşına dönüştüren bir NeoForge modu.
Üç bağımsız Eygar's Bosses modundan biridir; diğerlerine ihtiyaç duymaz.

[English](README.md) · [Değişiklikler](CHANGELOG.md)

## Oyun İçi Görüntü

<p align="center"><img src="docs/screenshot.png" width="800" alt="Arkasında pençe kuleleriyle End adasının üstünde uçan Ender Ejderhası"></p>
<p align="center"><em>Yeniden tasarlanan End adasının üstünde süzülen Ender Ejderhası.<br>Görüntü bir gölgelendirici paketiyle çekildi; paket moda dahil değildir.</em></p>

## Özellikler

- 640 can, savaşa katılan her oyuncuyla zırhına göre artar (ayarlanabilir). Kendi hareketli modeli ve hitboxları olan dört bacaklı, iki kanatlı bir ejderha.
- Yeniden tasarlanmış ana End adası: arena, yuva, 16 pençe kulesi, yıkık bir kapı ve eski bir ejderhanın kemikleri (yalnızca yeni End boyutları). End kristalleri çok daha uzaktan ve oyuncu sayısı arttıkça daha hızlı iyileştirir.
- Kristal muhafızları: End kristali kıran oyuncunun peşine, ejderhanın dörtte biri büyüklüğünde ve onu adadan kaçırmaya çalışan bir wyvern takılır.
- Bir oyuncu yaklaşana kadar çıkış portalının yanında uyur, sonra uyanıp kükrer.
- End göğünün önünde seçilen parlak gözler ve kanat damarları.
- Hava saldırıları: hedefli nefes, alçak geçişler, ateş topları (atış başına 1–8, ayarlanabilir). Kara evreleri: pençe, ısırık, kapma, ezme, kuyruk darbesi, pençe altında tutma. Pençe ve kuyruğun erişimi ayarlanabilir.
- Her hayatta bir kez kullanılan ve yalnızca obsidyen kulelerin durdurduğu ulti nefesi.
- End kristalleriyle yeniden çağırma vanilla gibi çalışır; ceset kendine özgü bir efektle yanarak yok olur.
- Kendi boss barı (düşük canda uyarı işaretleriyle); isim etiketiyle adlandırılan ejderhada da çalışır. Kamera sarsıntısı ve parçacıklar.

Yalnızca Ender Ejderhası değişir. Diğer Eygar's Bosses modları kurulu değilse diğer bosslar ve yapıları vanilla kalır.

## Gereksinimler

| | Sürüm |
|---|---|
| Minecraft | 1.21.1 |
| NeoForge | 21.1.150 veya üstü (21.1.268 ile derlendi) |
| GeckoLib | 1.21.1 için 4.9 veya üstü (4.9.6 ile derlendi) |
| Java | 21 |

Mod hem sunucuda hem istemcilerde kurulu olmalıdır.

## Kurulum

1. Minecraft 1.21.1 için NeoForge 21.1.x kurun.
2. GeckoLib'i ve `eygars_ender_dragon-neoforge-1.21.1-<sürüm>.jar` dosyasını `mods` klasörüne koyun.

## Uyumluluk

- Tek başına veya diğer Eygar's Bosses modlarıyla (Ender Dragon, Wither, Elder Guardian) her birleşimde çalışır.
- Eski birleşik *Return to New Bosses* moduyla **birlikte kurmayın**: ikisi de aynı bossu değiştirir. 1.0.1 sürümünden beri NeoForge çökmek yerine açılışta durur ve çakışmayı gösterir.
- Ender Ejderhası'nın yapay zekâsını veya çizimini değiştiren başka modlar büyük olasılıkla çakışır.
- *Dead Meridian* kuruluyken ejderhaya normal oynanışta ulaşılamaz, o mod End'i kapatır. Komutla yine çağrılabilir.
- *PlayerRevive*: yere düşmüş oyuncular hedef alınmaz.

## Return to New Bosses'tan geçiş

Önce dünyanın ve `config` klasörünün yedeğini alın.

1. `returntonewbosses-neoforge-1.21.1-*.jar` dosyasını `mods` klasöründen kaldırın.
2. İstediğiniz Eygar's Bosses modlarını ekleyin.
3. Eski moddaki `ender_fire` bloğu ve `ender_fireball` varlığı bu moda otomatik eşlenir. Eski modla kaydedilmiş bir ejderha durumunu korur (`Rted*` kayıt anahtarları aynen okunur).
4. Ayarlar artık `config/eygars_ender_dragon-common.toml` ve `config/eygars_ender_dragon-client.toml` dosyasından okunur. Değiştirdiğiniz değerleri korumak için `config/returntonewbosses-common.toml` dosyasındaki `general`, `movement`, `fire`, `melee` ve `ultimate` bölümlerini yeni dosyaya kopyalayın; anahtar adları değişmedi. Değiştirilmemiş değerler için bir şey yapmanız gerekmez. `fireballCount` değerini kopyalamayın: eski modda etkisizdi, burada çalışıyor.
5. Test komutları `/rted` ve `/rtnb` yerine artık `/eygarsbosses dragon info | state <name> | action <name>` altındadır.

Dünya ilk açıldığında NeoForge `returntonewbosses` modunun eksik olduğunu bildirir; bu beklenen bir durumdur.
Önceden oluşturulmuş yapılar olduğu gibi kalır; yeni arazi bu modla oluşturulur.

## Ayarlar

Tüm oynanış değerleri (can, oyuncu sayısına göre güçlenme, muhafızlar, hasar, menziller, ulti) `config/eygars_ender_dragon-common.toml` dosyasındadır. Oyun içinde: *Modlar* → *Eygar's Bosses - Ender Dragon* → *Yapılandırma* (Türkçe ve İngilizce).

## Komutlar

Operatörler (yetki seviyesi 2): `/eygarsbosses dragon info | state <name> | action <name>`

## Derleme

```
./gradlew build
```

ModDevGradle Minecraft, NeoForge ve GeckoLib'i indirir; jar `build/libs/` klasörüne yazılır. Java 21 gerekir.

Kurulu bir oyuna karşı, çevrimdışı (NeoForge yamalı istemci jar'ı, NeoForge universal jar'ı, GeckoLib ve oyun kütüphaneleri):

```
./gradlew build -Plocal_mc_dir=<oyun jar'larının klasörü> -Plocal_libs_dir=<kütüphanelerin klasörü>
```

## Yapay zekâ desteği

Bu mod bir yapay zekâ asistanının (Anthropic'in Claude'u) yoğun desteğiyle yazıldı: kodun, modellerin ve animasyonların
büyük kısmı yazarın yönlendirmesiyle asistan tarafından üretildi; savaşları geliştirme sırasında yazar oyunda denedi.
Bu sürümdeki üç moda ayırma ve kod incelemesi de asistanla yapıldı.

## Lisans

`META-INF/neoforge.mods.toml` dosyasında belirtildiği gibi tüm hakları saklıdır. GeckoLib kendi lisansı olan ayrı bir moddur
ve pakete dahil değildir. Kod, Mojang'ın resmî eşlemeleriyle Minecraft'a karşı derlenir; bu eşlemeler Mojang'ın lisansına tabidir.
