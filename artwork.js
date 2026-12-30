// Inspect only the tag area. Keep pictures local and release the object URL on removal.
async function embeddedArt(file){
 const bytes=new Uint8Array(await file.slice(0,8388608).arrayBuffer())
 const view=new DataView(bytes.buffer)
 const word=at=>String.fromCharCode(...bytes.subarray(at,at+4))
 const sync=at=>bytes.slice(at,at+4).reduce((n,x)=>n*128+(x&127),0)
 const u32=at=>view.getUint32(at)
 function image(start,end){
  const b=bytes.subarray(start,end)
  const type=b[0]===255&&b[1]===216?'jpeg':b[0]===137&&b[1]===80?'png':word(start)==='RIFF'?'webp':''
  if(type&&end<=bytes.length)return URL.createObjectURL(new Blob([b],{type:'image/'+type}))
 }
 if(word(0)==='fLaC'){
  for(let p=4;p+4<=bytes.length;){
   const size=u32(p)&0xffffff
   if((bytes[p]&127)===6){
    let n=p+8;n+=4+u32(n);n+=4+u32(n)+16
    if(n+4+u32(n)<=p+4+size)return image(n+4,n+4+u32(n))
   }
   if(bytes[p]&128)break
   p+=size+4
  }
 }
 if(word(0).slice(0,3)!=='ID3'||![3,4].includes(bytes[3]))return
 const size=bytes[3]===4?sync:u32,end=Math.min(bytes.length,10+sync(6))
 let p=10
 if(bytes[5]&64)p+=size(p)+(bytes[3]===3?4:0)
 while(p+10<=end&&bytes[p]){
  const next=p+10+size(p+4)
  if(next>end)break
  if(word(p)==='APIC'){
   let n=p+11
   while(n<next&&bytes[n])n++
   n+=2
   const width=[1,2].includes(bytes[p+10])?2:1
   while(n<next&&(bytes[n]||(width===2&&bytes[n+1])))n+=width
   return image(n+width,next)
  }
  p=next
 }
}

// Read text tags from local files without exporting audio or guessing missing albums.
// ID3v2.3/v2.4 and FLAC Vorbis comments; malformed metadata leaves the original filename intact.
function decodeTag(encoding,bytes){
 const charset=['windows-1252','utf-16','utf-16be','utf-8'][encoding]
 if(!charset||!bytes.length)return ''
 try{
  const actual=encoding===1&&bytes[0]===0xfe&&bytes[1]===0xff?'utf-16be':charset
  return new TextDecoder(actual).decode(bytes).replace(/^\uFEFF/,'').split('\0')[0].trim().slice(0,500)
 }catch{return ''}
}
function readLocalTags(bytes){
 const out={},view=new DataView(bytes.buffer,bytes.byteOffset,bytes.byteLength),word=p=>String.fromCharCode(...bytes.subarray(p,p+4))
 const sync=p=>bytes.subarray(p,p+4).reduce((n,x)=>n*128+(x&127),0)
 const fields={TIT2:'name',TPE1:'artist',TALB:'album',TPE2:'albumArtist',TRCK:'trackNumber'}
 if(bytes.length<10)return out
 if(word(0).slice(0,3)==='ID3'&&[3,4].includes(bytes[3])&&!(bytes[5]&128)){
  const size=bytes[3]===4?sync:p=>view.getUint32(p),end=Math.min(bytes.length,10+sync(6))
  let p=10
  if(bytes[5]&64&&p+4<=end)p+=size(p)+(bytes[3]===3?4:0)
  while(p+10<=end&&bytes[p]){
   const n=size(p+4),next=p+10+n,field=fields[word(p)]
   if(n<1||next>end)break
   if(field&&bytes[p+9]===0){const value=decodeTag(bytes[p+10],bytes.subarray(p+11,next));if(value)out[field]=value}
   p=next
  }
 }else if(word(0)==='fLaC'){
  const tags={TITLE:'name',ARTIST:'artist',ALBUM:'album',ALBUMARTIST:'albumArtist',TRACKNUMBER:'trackNumber'}
  for(let p=4;p+4<=bytes.length;){
   const type=bytes[p]&127,size=view.getUint32(p)&0xffffff,end=p+4+size
   if(end>bytes.length)break
   if(type===4){
    try{
     let at=p+4;const take=()=>{if(at+4>end)throw Error();const n=view.getUint32(at,true);at+=4;return n}
     const vendor=take();at+=vendor;const count=take()
     for(let i=0;i<Math.min(count,200)&&at<end;i++){
      const n=take();if(n>end-at)break
      const comment=new TextDecoder().decode(bytes.subarray(at,at+n));at+=n
      const eq=comment.indexOf('='),field=tags[comment.slice(0,eq).toUpperCase()]
      if(eq>0&&field&&comment.slice(eq+1).trim())out[field]=comment.slice(eq+1).trim().slice(0,500)
     }
    }catch{}
   }
   if(bytes[p]&128)break
   p=end
  }
 }
 return out
}
async function embeddedTags(file){
 try{return readLocalTags(new Uint8Array(await file.slice(0,8388608).arrayBuffer()))}catch{return {}}
}
if(typeof module!=='undefined')module.exports={readLocalTags}
