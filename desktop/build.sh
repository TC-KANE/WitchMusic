#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
rm -rf web
mkdir -p web/media
for item in index.html spotify.html style.css wave.css player.css app.js artwork.js player.js demo.js mobile.js core.js mix.js youtube.js spotify.js; do
  cp "../$item" web/
done
for item in 0.jpg 1.jpg 2.jpg montserrat-latin-500-normal.woff2 montserrat-latin-700-normal.woff2; do
  cp "../media/$item" web/media/
done
cp desktop.css desktop-auth.js web/
cp icon.png web/media/witchmusic.png
python3 - <<'PY'
from pathlib import Path
import re, base64, zlib
Path('web/media/lora400.ttf').write_bytes(zlib.decompress(base64.b64decode(Path('../native/fonts/lora400.txt').read_text())))
p=Path('web/index.html')
s=p.read_text().replace('WitchWave · The Covenant','WitchMusic · The Covenant').replace('Witch<span>Wave</span>','WitchMusic').replace('WitchWave 0.5.0','WitchMusic para PC 0.3.5')
s=s.replace('<script src="youtube.js"></script>','<script src="desktop-auth.js"></script><script src="youtube.js"></script>')
s=s.replace('</head>','<link rel="stylesheet" href="desktop.css"><link rel="icon" href="media/witchmusic.png"></head>')
s=re.sub(r'<h1>.*?</h1>','<h1><img src="media/witchmusic.png" alt="">WitchMusic</h1>',s,count=1,flags=re.S)
s=s.replace('Powered By The Covenant · WitchUI 4</small>','Powered By The Covenant · WitchUI 4 · Windows 0.3.5</small>')
s=s.replace('<button id="downloadOpen" aria-label="Descargas y archivos"><i data-i="download"></i><span id="downloadBadge" hidden></span></button><button id="profileOpen" aria-label="Mi perfil"><i data-i="people"></i></button><button id="menu" aria-label="Abrir menú"><i data-i="menu"></i></button></header>','<div class="header-actions"><button id="desktopGoogle">Cuenta de Google</button><button id="downloadOpen" aria-label="Descargas y archivos"><i data-i="download"></i><span id="downloadBadge" hidden></span></button><button id="profileOpen" aria-label="Mi perfil"><i data-i="people"></i></button><button id="menu" aria-label="Abrir menú"><i data-i="menu"></i></button></div></header>')
s=s.replace('<aside>','<aside><div class="desktop-brand"><img src="media/witchmusic.png" alt=""><strong>WitchMusic</strong></div>',1)
p.write_text(s)
for p in Path('web').glob('*.js'):
 s=p.read_text();s=s.replace('WitchWave','WitchMusic').replace('Witchwave','WitchMusic')
 p.write_text(s)
PY
go mod download
printf 'WitchMusic for Windows — third-party notices\n' > web/licenses.txt
for dep in github.com/jchv/go-webview2 github.com/jchv/go-winloader golang.org/x/sys; do
  dir="$(go list -m -f '{{.Dir}}' "$dep")"
  printf '\n%s\n' "$dep" >> web/licenses.txt
  if [[ -f "$dir/LICENSE" ]]; then cat "$dir/LICENSE" >> web/licenses.txt; elif [[ -f "$dir/LICENSE.md" ]]; then cat "$dir/LICENSE.md" >> web/licenses.txt; fi
done
cat "$(go env GOROOT)/LICENSE" >> web/licenses.txt
if [[ -f ../media/OFL.txt ]]; then cat ../media/OFL.txt >> web/licenses.txt; fi
cat ../native/fonts/Lora-OFL.txt >> web/licenses.txt
go run ./icons
GOOS=windows GOARCH=amd64 CGO_ENABLED=0 go build -trimpath -ldflags="-H windowsgui -s -w" -o ../WitchMusic.exe .
