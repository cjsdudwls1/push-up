#!/usr/bin/env bash
# Draws the Play listing's feature graphic and six phone screenshots into docs/store-assets from
# tools/store/index.html. Fetches the two fonts it needs from npm (Galmuri, OFL; Noto Sans KR, OFL)
# into tools/store/fonts and the photo into tools/store/cache, neither of which is committed. Needs node and the pre-installed Playwright.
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
# The photo the first three screenshots and the feature graphic are built on: "Girl doing push-ups
# from the side" by PTPioneer, CC BY 2.0, Wikimedia Commons. side-pose.js holds the landmarks the
# app's model finds on it. Commons answers 429 to a burst; wait a minute and run this again.
if [ ! -s "$here/cache/side.jpg" ] || ! file "$here/cache/side.jpg" | grep -q JPEG; then
  mkdir -p "$here/cache"
  curl -sfL -A "image-fetch/1.0" -o "$here/cache/side.jpg" \
    "https://commons.wikimedia.org/w/thumb.php?width=1200&f=Girl_doing_push-ups_from_the_side.jpg"
  file "$here/cache/side.jpg" | grep -q JPEG || { echo "Commons did not send the photo; try again in a minute." >&2; exit 1; }
fi
mkdir -p "$repo/docs/store-assets/screenshots"
node "$here/render.js" "$repo/docs/store-assets"
