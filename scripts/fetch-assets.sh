#!/usr/bin/env bash
# Fetches the open-licence fonts and the on-device sentence model that the app expects but the repository does not carry.
# Run once from the repository root after cloning, then build as usual:  ./scripts/fetch-assets.sh && gradle :app:assembleDebug
# (The release workflow runs the same downloads.) Playlist Script / Ornament are licensed fonts: add your own copies to
# app/src/main/res/font and app/src/main/assets/fonts if you have the licence; the app runs without them.
set -e
d=app/src/main/res/font
mkdir -p $d
B=https://raw.githubusercontent.com/google/fonts/main/ofl
curl -fsSL "$B/instrumentserif/InstrumentSerif-Regular.ttf" -o $d/instrumentserif_regular.ttf
curl -fsSL "$B/instrumentserif/InstrumentSerif-Italic.ttf" -o $d/instrumentserif_italic.ttf
# Noto Emoji, the one-colour variable font (weight axis), for the swipe stickers; the app falls back to the system emoji without it
curl -fsSL "$B/notoemoji/NotoEmoji%5Bwght%5D.ttf" -o $d/notoemoji.ttf || echo "Noto Emoji not fetched"
curl -fsSL "$B/googlesansflex/GoogleSansFlex%5BROND%2Copsz%2Cslnt%2Cwdth%2Cwght%5D.ttf" -o $d/googlesansflex.ttf
curl -fsSL "$B/robotoflex/RobotoFlex%5BGRAD%2CXOPQ%2CXTRA%2CYOPQ%2CYTAS%2CYTDE%2CYTFI%2CYTLC%2CYTUC%2Copsz%2Cslnt%2Cwdth%2Cwght%5D.ttf" -o $d/robotoflex.ttf || rm -f $d/robotoflex.ttf

mkdir -p app/src/main/assets
curl -fsSL "https://storage.googleapis.com/mediapipe-models/text_embedder/universal_sentence_encoder/float32/latest/universal_sentence_encoder.tflite" -o app/src/main/assets/sentence_encoder.tflite || echo "model not fetched; Related notes will be off"
echo "done"
