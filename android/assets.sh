set -eu
mkdir -p dist/media
cp index.html app.js core.js demo.js youtube.js mix.js mobile.js style.css wave.css dist/
cp media/[012].jpg media/*.woff2 media/OFL.txt dist/media/
