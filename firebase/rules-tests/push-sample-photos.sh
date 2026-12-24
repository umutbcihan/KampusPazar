#!/usr/bin/env bash
# Emülatörün galerisine örnek ürün fotoğrafları yükler; "Sat" ekranında
# fotoğraf seçerken kullanılmak üzere. Fotoğraflar Unsplash'tandır (ücretsiz lisans).
# Kullanım: npm run photos   (emülatör açık olmalı)
set -euo pipefail

ADB="${ADB:-$HOME/Library/Android/sdk/platform-tools/adb}"
command -v "$ADB" >/dev/null 2>&1 || ADB=adb
DEST=/sdcard/Pictures/KampusPazar
TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT

PHOTOS=(
  macbook:1517336714731-489689fd1ca8
  laptop:1496181133206-80ce9b88a853
  kulaklik:1505740420928-5e560c06d30e
  ayakkabi:1542291026-7eec264c27ff
  kitaplar:1512820790803-83ca734da794
  polaroid:1526170375885-4d8ecf77b99f
  ipad:1544244015-0df4b3ffc6b0
  lamba:1507473885765-e6ed057f782c
  klavye:1587829741301-dc798b83add3
  deri_ceket:1551028719-00167b16eac5
  gozluk:1572635196237-14b3f281503f
  canta:1553062407-98eeb64c6a62
  gitar:1510915361894-db8b60106cb1
  bisiklet:1485965120184-e220f721d03e
  hoparlor:1608043152269-423dbba4e7e1
  fotograf_makinesi:1516035069371-29a1b244cc32
  saat:1546868871-7041f2a55e12
  kupa:1514228742587-6b1558fcca3d
  iphone:1511707171634-5f897ff02aa9
  bitki:1485955900006-10f4d324d411
)

"$ADB" shell mkdir -p "$DEST"
for pair in "${PHOTOS[@]}"; do
  name="${pair%%:*}"; id="${pair#*:}"
  curl -sfL -o "$TMP/$name.jpg" "https://images.unsplash.com/photo-$id?w=1080&q=80&fm=jpg"
  "$ADB" push -q "$TMP/$name.jpg" "$DEST/$name.jpg" >/dev/null
  # Galeri uygulamaları ve fotoğraf seçici yeni dosyayı hemen görsün.
  "$ADB" shell am broadcast -a android.intent.action.MEDIA_SCANNER_SCAN_FILE \
    -d "file://$DEST/$name.jpg" >/dev/null
  echo "✓ $name"
done
echo "${#PHOTOS[@]} fotoğraf galeriye eklendi ($DEST)."
