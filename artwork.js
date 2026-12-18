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
