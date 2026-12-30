const test=require('node:test'),assert=require('node:assert/strict')
const {catalogRouteFor,catalogTracks,catalogAlbums,catalogSectionRoute}=require('../core')
const {readLocalTags}=require('../artwork')
test('catalog routes use album and artist metadata, never title guesses',()=>{
 const tracks=[{name:'First',artist:'A',album:'Night'},{name:'Second',artist:'a',album:'Night'},{name:'Third',artist:'B',album:'Night'},{name:'Standalone',artist:'A'},{name:'File',artist:'Archivo local'}]
 assert.equal(catalogRouteFor(tracks[3],'album'),null)
 assert.equal(catalogRouteFor(tracks[4],'artist'),null)
 assert.deepEqual(catalogTracks(tracks,catalogRouteFor(tracks[0],'album')).map(x=>x.name),['First','Second'])
 assert.equal(catalogTracks(tracks,catalogRouteFor(tracks[0],'artist')).length,3)
 assert.equal(catalogAlbums(tracks).length,2)
 assert.equal(catalogAlbums([{artist:'A',album:'X',albumArtist:'Various'},{artist:'B',album:'X',albumArtist:'Various'}]).length,1)
})
test('reads valid ID3 metadata and ignores corrupt or absent tags',()=>{
 function frame(id,value){const b=Buffer.from('\x03'+value),head=Buffer.alloc(10);head.write(id);head.writeUInt32BE(b.length,4);return Buffer.concat([head,b])}
 const frames=Buffer.concat([frame('TIT2','A title'),frame('TPE1','An artist'),frame('TALB','An album'),frame('TPE2','Another artist')])
 const head=Buffer.from([73,68,51,3,0,0,0,0,frames.length>>7,frames.length&127])
 assert.deepEqual(readLocalTags(Buffer.concat([head,frames])),{name:'A title',artist:'An artist',album:'An album',albumArtist:'Another artist'})
 assert.deepEqual(readLocalTags(Buffer.alloc(20)),{})
 assert.doesNotThrow(()=>readLocalTags(Buffer.concat([head,frames.subarray(0,11)])))
})
test('FLAC comment metadata preserves album artist and avoids interpreting audio',()=>{
 const strings=['TITLE=One','ARTIST=Kane','ALBUM=Original','ALBUMARTIST=Kane','TRACKNUMBER=2']
 const len=n=>{const b=Buffer.alloc(4);b.writeUInt32LE(n);return b}
 const cs=Buffer.concat([len(0),len(strings.length),...strings.flatMap(s=>[len(Buffer.byteLength(s)),Buffer.from(s)])])
 const hdr=Buffer.alloc(4);hdr.writeUInt32BE(cs.length);hdr[0]=0x84
 assert.deepEqual(readLocalTags(Buffer.concat([Buffer.from('fLaC'),hdr,cs])),{name:'One',artist:'Kane',album:'Original',albumArtist:'Kane',trackNumber:'2'})
})

test('artist catalog sections have independent local routes and retain the exact parent identity',()=>{
 const parent=catalogRouteFor({artist:'A',art:'cover'},'artist')
 const albums=catalogSectionRoute(parent,'albums'),songs=catalogSectionRoute(parent,'songs')
 assert.equal(albums.parent,parent)
 assert.equal(songs.parent,parent)
 assert.notEqual(albums.key,songs.key)
 assert.equal(catalogSectionRoute(parent,'singles'),null)
 assert.equal(catalogSectionRoute(catalogRouteFor({album:'X',artist:'A'},'album'),'songs'),null)
 const tracks=[{artist:'A',album:'X'},{artist:'B',album:'Y'}]
 assert.deepEqual(catalogAlbums(catalogTracks(tracks,albums.parent)).map(a=>a.name),['X'])
})
