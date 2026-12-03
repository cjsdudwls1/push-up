#!/usr/bin/env bash
# Draws the Play listing's feature graphic and six phone screenshots into docs/store-assets from
# tools/store/index.html. Fetches the two fonts it needs from npm (Galmuri, OFL; Noto Sans KR, OFL)
# into tools/store/fonts, which is not committed. Needs node and the pre-installed Playwright.
set -euo pipefail
here="$(cd "$(dirname "$0")" && pwd)"
repo="$(cd "$here/../.." && pwd)"
fonts="$here/fonts"
if [ ! -f "$fonts/Galmuri11-Bold.woff2" ] || [ ! -f "$fonts/noto/700.css" ]; then
  tmp="$(mktemp -d)"
  (cd "$tmp" && npm pack --silent galmuri@2.40.3 @fontsource/noto-sans-kr@5.3.1 >/dev/null)
  mkdir -p "$fonts/noto"
  tar xzf "$tmp"/galmuri-*.tgz -C "$tmp" package/dist/Galmuri11-Bold.woff2
  cp "$tmp/package/dist/Galmuri11-Bold.woff2" "$fonts/"
  rm -rf "$tmp/package"
  tar xzf "$tmp"/fontsource-noto-sans-kr-*.tgz -C "$tmp"
  cp -r "$tmp/package/"{400.css,700.css,900.css,files} "$fonts/noto/"
  rm -rf "$tmp"
fi
mkdir -p "$repo/docs/store-assets/screenshots"
node "$here/render.js" "$repo/docs/store-assets"
