#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
APP="$ROOT/app"
TTS="$APP/src/main/assets/tts"
ASR="$APP/src/main/assets/asr"
LIBS="$APP/libs"
mkdir -p "$TTS" "$ASR" "$LIBS"

download() {
  local url="$1" out="$2"
  if [ ! -s "$out" ]; then
    echo "Downloading $(basename "$out")"
    curl --retry 4 --retry-delay 2 -fL "$url" -o "$out"
  fi
}

# Sherpa-ONNX Android runtime: shared by offline Persian TTS and ASR.
download "https://huggingface.co/csukuangfj/sherpa-onnx-libs/resolve/main/android/aar/sherpa-onnx-1.10.41.aar" "$LIBS/sherpa-onnx.aar"

# Persian Piper voice used by the AvaCore TTS service.
VOICE_DIR="$TTS/voice-tmp"
if [ ! -s "$TTS/model_fa.onnx" ] || [ ! -s "$TTS/tokens_fa.txt" ]; then
  rm -rf "$VOICE_DIR"
  mkdir -p "$VOICE_DIR"
  curl --retry 4 -fL "https://github.com/k2-fsa/sherpa-onnx/releases/download/tts-models/vits-piper-fa_IR-gyro-medium.tar.bz2" -o "$VOICE_DIR/voice.tar.bz2"
  tar -xjf "$VOICE_DIR/voice.tar.bz2" -C "$VOICE_DIR"
  MODEL="$(find "$VOICE_DIR" -type f -name 'fa_IR-gyro-medium.onnx' -print -quit)"
  TOKENS="$(find "$VOICE_DIR" -type f -name 'tokens.txt' -print -quit)"
  test -n "$MODEL" && test -n "$TOKENS"
  cp "$MODEL" "$TTS/model_fa.onnx"
  cp "$TOKENS" "$TTS/tokens_fa.txt"
  rm -rf "$VOICE_DIR"
fi

# eSpeak-NG phoneme data required by Piper Persian.
if [ ! -d "$TTS/espeak-ng-data" ]; then
  curl --retry 4 -fL "https://github.com/k2-fsa/sherpa-onnx/releases/download/tts-models/espeak-ng-data.tar.bz2" -o "$TTS/espeak-ng-data.tar.bz2"
  tar -xjf "$TTS/espeak-ng-data.tar.bz2" -C "$TTS"
  rm -f "$TTS/espeak-ng-data.tar.bz2"
fi

# Offline Persian speech-to-text model (INT8; Persian + English).
for part in encoder decoder joiner; do
  download "https://huggingface.co/Reza2kn/Shenava-Rizeh-v1.5-sherpa-onnx/resolve/main/${part}.int8.onnx" "$ASR/${part}.int8.onnx"
done
download "https://huggingface.co/Reza2kn/Shenava-Rizeh-v1.5-sherpa-onnx/resolve/main/tokens.txt" "$ASR/tokens.txt"

# 104k-entry Persian Hunspell base dictionary; normalize Arabic Yeh/Kaf.
DICT_TMP="$ROOT/.fa-index.dic"
download "https://raw.githubusercontent.com/wooorm/dictionaries/8cfea406b505e4d7df52d5a19bce525df98c54ab/dictionaries/fa/index.dic" "$DICT_TMP"
python3 - "$DICT_TMP" "$APP/src/main/assets/fa_dictionary.txt" <<'PY'
import sys
src, dst = sys.argv[1:]
words = set()
with open(src, encoding="utf-8-sig") as f:
    next(f, None)
    for line in f:
        w = line.strip().split("/", 1)[0].strip()
        w = w.replace("ي", "ی").replace("ك", "ک")
        if w and all("\u0600" <= c <= "\u06ff" or c == "\u200c" for c in w):
            words.add(w)
with open(dst, "w", encoding="utf-8") as f:
    f.write("\n".join(sorted(words)) + "\n")
print("Persian dictionary entries:", len(words))
PY
rm -f "$DICT_TMP"

# OpenMoji CC BY-SA 4.0: package the first 1,000 PNG stickers and a Unicode map.
if [ ! -f "$APP/src/main/assets/stickers/index.tsv" ]; then
  TMP="$(mktemp -d)"
  git clone --depth 1 https://github.com/hfg-gmuend/openmoji.git "$TMP/openmoji"
  ICON_DIR="$(find "$TMP/openmoji" -type d -path '*/color/72x72' -print -quit)"
  test -n "$ICON_DIR"
  mkdir -p "$APP/src/main/assets/stickers"
  python3 - "$ICON_DIR" "$APP/src/main/assets/stickers" <<'PY'
import os, sys, shutil
src, dst = sys.argv[1:]
rows = []
for name in sorted(os.listdir(src)):
    if not name.lower().endswith(".png"):
        continue
    code = os.path.splitext(name)[0]
    try:
        emoji = "".join(chr(int(part, 16)) for part in code.split("-"))
    except Exception:
        continue
    target = os.path.join(dst, name)
    shutil.copy2(os.path.join(src, name), target)
    rows.append((name, emoji))
    if len(rows) == 1000:
        break
if len(rows) < 1000:
    raise SystemExit(f"Only {len(rows)} OpenMoji images found")
with open(os.path.join(dst, "index.tsv"), "w", encoding="utf-8") as f:
    for name, emoji in rows:
        f.write(name + "\t" + emoji + "\n")
print("OpenMoji stickers packaged:", len(rows))
PY
  cp "$TMP/openmoji/LICENSE.txt" "$ROOT/licenses/OPENMOJI-LICENSE.txt" 2>/dev/null || true
  rm -rf "$TMP"
fi

echo "All offline engines, dictionary and sticker assets are ready."
