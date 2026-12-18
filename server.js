const http=require('node:http'),fs=require('node:fs'),path=require('node:path')
const mime={'.html':'text/html; charset=utf-8','.css':'text/css','.js':'text/javascript','.jpg':'image/jpeg','.mp3':'audio/mpeg','.woff2':'font/woff2'}
http.createServer((req,res)=>{
 const p=req.url.split('?')[0].slice(1)||'index.html'
 if(!/^(index\.html|spotify\.html|(?:style|wave|player)\.css|(?:spotify|app|artwork|player|demo|mobile|core|mix|youtube)\.js|media\/montserrat-latin-(?:500|700)-normal\.woff2|media\/[012]\.jpg)$/.test(p)){res.writeHead(404);return res.end()}
 const file=path.join(__dirname,p),size=fs.statSync(file).size
 const range=req.headers.range?.match(/^bytes=(\d+)-(\d*)$/)
 const start=range?Number(range[1]):0,end=range?.[2]?Math.min(Number(range[2]),size-1):size-1
 if(start>end){res.writeHead(416,{'Content-Range':'bytes */'+size});return res.end()}
 res.writeHead(range?206:200,{'Content-Type':mime[path.extname(p)],'Accept-Ranges':'bytes','Content-Length':end-start+1,...(range?{'Content-Range':'bytes '+start+'-'+end+'/'+size}:{})})
 fs.createReadStream(file,{start,end}).pipe(res)
}).listen(8000,'127.0.0.1',()=>console.log('Witchwave http://127.0.0.1:8000/'))
