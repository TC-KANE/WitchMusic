'use strict'
const test=require('node:test'),assert=require('node:assert/strict')
const {youtubeApiError}=require('../core')
test('diagnostics distinguish cloud configuration, quota and authorization',()=>{
 assert.match(youtubeApiError(403,{error:{details:[{reason:'SERVICE_DISABLED'}]}}),/no está habilitada/)
 assert.match(youtubeApiError(403,{error:{errors:[{reason:'quotaExceeded'}]}}),/límite/)
 assert.match(youtubeApiError(429,{}),/límite/)
 assert.match(youtubeApiError(401,{}),/venció/)
 assert.match(youtubeApiError(403,{error:{message:'private response details'}}),/consentimiento/)
 assert.doesNotMatch(youtubeApiError(403,{error:{message:'private response details'}}),/private/)
 assert.match(youtubeApiError(503,null),/no está disponible/)
})
const fs=require('node:fs'),vm=require('node:vm')
const source=fs.readFileSync('youtube.js','utf8')
function desktopFixture({channelsStatus=200,channelsBody={items:[]},initiallyConnected=false}={}){
 const callbacks={},nodes={},queries=[]
 let connected=initiallyConnected
 const node=()=>({hidden:false,disabled:false,value:'',checked:false,textContent:'',replaceChildren(){},append(){},before(){},focus(){},click(){this.onclick?.()},close(){},showModal(){},parentElement:{replaceWith(){}}})
 const $=id=>nodes[id]??=(node())
 $('origin').nextElementSibling=node()
 const desktop={auth:async(action)=>{if(action==='start')connected=true;return {configured:true,connected,pending:false}},query:async(resource,params)=>{
  queries.push([resource,params.get('q')])
  return {status:resource==='channels'?channelsStatus:200,ok:resource!=='channels'||channelsStatus===200,json:async()=>resource==='channels'?channelsBody:{items:[]}}
 }}
 const window={WitchDesktop:desktop,addEventListener:(name,fn)=>callbacks[name]=fn}
 const context={window,document:{},location:{protocol:'http:',origin:'http://127.0.0.1:47863'},URLSearchParams,$,youtubeApiError,
  load:(_key,fallback)=>fallback,save(){},identity(){},el:node,btn:node,go(){},setTimeout(){},clearTimeout(){},searchArgs:q=>({q})}
 vm.runInNewContext(source,context)
 return {window,nodes,queries,callbacks}
}
test('a desktop search waits for OAuth and resumes after the API is verified',async()=>{
 const f=desktopFixture()
 await f.callbacks.DOMContentLoaded()
 f.window.witchDesktopSearch('example artist')
 assert.equal(f.queries.length,0)
 assert.match(f.nodes.authMsg.textContent,/Iniciá sesión/)
 await f.window.witchNativeGoogleConnect()
 await new Promise(resolve=>setImmediate(resolve))
 assert.deepEqual(f.queries,[['channels',null],['search','example artist']])
 assert.match(f.nodes.authMsg.textContent,/API conectada/)
})
test('OAuth authorization is not reported as working API access when Google disables the API',async()=>{
 const f=desktopFixture({initiallyConnected:true,channelsStatus:403,channelsBody:{error:{errors:[{reason:'accessNotConfigured'}]}}})
 await f.callbacks.DOMContentLoaded()
 assert.deepEqual(f.queries,[['channels',null]])
 assert.match(f.nodes.authMsg.textContent,/no está habilitada/)
})
