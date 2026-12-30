const {test}=require('node:test')
const assert=require('node:assert/strict')
const {moveQueueEntry}=require('../core')
test('moving a queue occurrence keeps all other entries in order',()=>{
 const a={id:'duplicate'},b={id:'other'},c={id:'duplicate'},list=[a,b,c]
 assert.deepEqual(moveQueueEntry(list,2,0),[c,a,b])
 assert.deepEqual(moveQueueEntry(list,0,2),[b,c,a])
 assert.deepEqual(list,[a,b,c])
})
test('stale or invalid queue moves never change the list',()=>{
 const list=['a','b'];for(const [f,t] of [[-1,0],[1,2],[0,0],[.5,0]])assert.equal(moveQueueEntry(list,f,t),list)
})
test('queue controls use the rendered occurrence, not the first same-title track',()=>{
 const src=require('node:fs').readFileSync('app.js','utf8')
 assert.match(src,/const live=\(\)=>upcoming\[i\]===t\?i:-1/)
 assert.match(src,/queueDrag=\{track:t,index:i\}/)
 assert.match(src,/setRepeat\('off'\);paintQueue\(\);controls\(\)/)
})
