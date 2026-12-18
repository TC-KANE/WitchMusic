set -eu
mkdir -p dist/media
cp index.html app.js core.js demo.js artwork.js youtube.js mix.js mobile.js player.js player.css style.css wave.css dist/
cp media/[012].jpg media/*.woff2 media/OFL.txt dist/media/
