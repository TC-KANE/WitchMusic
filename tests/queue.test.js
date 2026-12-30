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
