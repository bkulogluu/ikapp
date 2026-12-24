# ikapp — Cloudflare Workers + D1 Üretim Kurulumu

Hiç e-posta, şifre veya Auth servisi kurmadan iki cihazı 6 haneli kodla bağlayan eksiksiz API.

## Kurulum (3 Komut)

```bash
cd cloudflare

# 1) D1 veritabanını oluştur (çıktıdaki database_id'yi wrangler.toml'a yapıştır)
npx wrangler d1 create ikapp-db

# 2) Şemayı uzak D1'e uygula
npx wrangler d1 execute ikapp-db --remote --file=./schema.sql

# 3) Worker'ı yayınla
npx wrangler deploy
```

## Android Uygulamasına Bağlama

Yayınlandıktan sonra aldığın `https://ikapp-api.<alt-alan-adin>.workers.dev` adresini iki yoldan biriyle girebilirsin:

1. **Uygulama içinden (derleme gerekmez):** `Kod ile Bağlan` ekranındaki veya `Ayarlar → Cloudflare D1` kartındaki **Sunucu URL** alanına yapıştırıp **Test Et & Kaydet** butonuna bas.
2. **Sabit varsayılan olarak:** `app/src/main/java/com/example/ikapp/core/data/BackendConfig.kt` içindeki `DEFAULT_API_BASE_URL` sabitine yaz.

## Güvenlik Özeti
- `UNIQUE (couple_id, role)` kısıtı ile veritabanı seviyesinde her odaya en fazla **2 kişi** girebilir.
- Her cihaza kriptografik olarak rastgele `Bearer device_token` verilir.
- `daily_answers` eş cevabı **yalnızca iki taraf da cevapladığında** Worker tarafından JSON'a eklenir.
- `join_attempts` tablosu 6 haneli kod denemelerine IP başına hız sınırı uygular.
