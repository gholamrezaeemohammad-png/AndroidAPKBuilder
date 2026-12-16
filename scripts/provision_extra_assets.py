#!/usr/bin/env python3
"""Download Persian offline ASR and 1,000 OpenMoji images for the APK."""
import json, os, pathlib, urllib.request

ROOT = pathlib.Path("app/src/main/assets")
ASR = ROOT / "asr"
STICKERS = ROOT / "stickers"
ASR.mkdir(parents=True, exist_ok=True)
STICKERS.mkdir(parents=True, exist_ok=True)

def download(url, target):
    if target.exists() and target.stat().st_size > 100:
        print("cached", target)
        return
    print("download", url)
    req = urllib.request.Request(url, headers={"User-Agent": "HushKeyboard-build/1.0"})
    with urllib.request.urlopen(req, timeout=180) as response, open(target, "wb") as out:
        while True:
            chunk = response.read(1024 * 1024)
            if not chunk: break
            out.write(chunk)

# Shenava Rizeh v1.5 sherpa-onnx int8 Persian/English model (GPL-3.0-or-later).
base = "https://huggingface.co/Reza2kn/Shenava-Rizeh-v1.5-sherpa-onnx/resolve/main/"
for name in ("encoder.int8.onnx", "decoder.int8.onnx", "joiner.int8.onnx", "tokens.txt"):
    download(base + name + "?download=true", ASR / name)

# OpenMoji CC BY-SA 4.0; use 1,000 entries without skin-tone variants.
catalog_url = "https://raw.githubusercontent.com/hfg-gmuend/openmoji/master/data/openmoji.json"
req = urllib.request.Request(catalog_url, headers={"User-Agent": "HushKeyboard-build/1.0"})
with urllib.request.urlopen(req, timeout=60) as response:
    catalog = json.load(response)
chosen = [item for item in catalog if not item.get("skintone")][:1000]
if len(chosen) < 1000:
    raise RuntimeError(f"OpenMoji catalog only yielded {len(chosen)} eligible images")
index = []
for number, item in enumerate(chosen, 1):
    code = item["hexcode"]
    filename = code + ".png"
    url = f"https://raw.githubusercontent.com/hfg-gmuend/openmoji/master/color/72x72/{filename}"
    download(url, STICKERS / filename)
    index.append("|".join((filename, item.get("emoji", ""), item.get("annotation", ""))))
(STICKERS / "index.tsv").write_text("\n".join(index) + "\n", encoding="utf-8")
print("Provisioned", len(index), "OpenMoji images")
