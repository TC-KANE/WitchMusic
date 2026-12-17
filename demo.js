// Three small synthesizer scores rendered locally. No recorded samples.
function score(index){
 const rate=22050,step=[.48,.54,.425][index],frames=Math.round(128*step*rate)
 const bytes=new ArrayBuffer(44+frames*2),v=new DataView(bytes)
 function label(at,s){for(let i=0;i<s.length;i++)v.setUint8(at+i,s.charCodeAt(i))}
 label(0,'RIFF');v.setUint32(4,36+frames*2,true);label(8,'WAVEfmt ');v.setUint32(16,16,true)
 for(const at of [20,22])v.setUint16(at,1,true)
 v.setUint32(24,rate,true);v.setUint32(28,rate*2,true);v.setUint16(32,2,true);v.setUint16(34,16,true)
 label(36,'data');v.setUint32(40,frames*2,true)
 const buffer=new Float32Array(frames)
 function note(beat,key,length,gain){
  const freq=440*2**((key-69)/12),phase=2*Math.PI*freq/rate,start=Math.round(beat*rate*step)
  const count=Math.min(frames-start,Math.round(rate*length))
  for(let n=0;n<count;n++){
   const time=n/rate,x=phase*n
   buffer[start+n]+=gain*Math.min(1,time*36)*Math.exp(-3*time/length)*Math.min(1,(count-n)/1300)*(Math.sin(x)+.23*Math.sin(2.003*x)+.07*Math.sin(3*x))
  }
 }
 const roots=[[45,41,48,43],[38,43,41,45],[42,38,45,40]][index]
 for(let bar=0;bar<16;bar++){
  const root=roots[bar%4],third=bar%4===0||index===1&&bar%4!==2?3:4
  const tones=[0,7,12+third,19,14,12,7,12+third]
  note(bar*8,root,4,.26);note(bar*8+4,root+7,2.7,.17)
  tones.forEach((p,i)=>note(bar*8+i,root+12+p,2.5,.132))
  if(bar>1&&bar<15)for(const i of [0,3,6])note(bar*8+i,root+24+tones[(bar+i+index)%6],1.75,.075)
 }
 for(let n=0;n<frames;n++)v.setInt16(44+2*n,Math.round(28500*buffer[n]*Math.min(1,(frames-n)/rate)),true)
 return URL.createObjectURL(new Blob([bytes],{type:'audio/wav'}))
}
