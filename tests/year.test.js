const {test}=require('node:test')
const assert=require('node:assert/strict')
const {createYearTracker,yearTotals}=require('../core.js')
const a={id:'a',name:'A',artist:'X'},b={id:'b',name:'B',artist:'Y'}
const day='2026-12-30'
test('annual data accrues while playing, checkpoints one play and real elapsed time',()=>{
 const events=[],t=createYearTracker(e=>events.push(e))
 const sample=(n,options={})=>t.observe({track:a,day,position:n/1000,now:n,active:true,enabled:true,...options})
 for(let n=0;n<=9000;n+=1000)sample(n)
 assert.deepEqual(events.map(e=>[e.ms,e.plays]),[[3000,1],[5000,0]])
 t.finish()
 assert.deepEqual(events.map(e=>[e.ms,e.plays]),[[3000,1],[5000,0],[1000,0]])
})
test('private listening, seek, buffering and midnight do not inflate totals',()=>{
 const events=[],t=createYearTracker(e=>events.push(e))
 const s=(now,position,options={})=>t.observe({track:a,day,now,position,active:true,enabled:true,...options})
 s(0,0);s(1000,1);t.interrupt();s(2000,60);s(3000,61);s(4000,62);s(5000,62,{active:false})
 assert.equal(events.reduce((n,e)=>n+e.ms,0),3000)
 s(6000,63,{enabled:false});s(7000,64,{enabled:false});s(8000,65);s(9000,66);s(10000,67);s(11000,68,{day:'2027-01-01',track:b});t.finish()
 assert.equal(events.reduce((n,e)=>n+e.ms,0),3000)
})
test('year totals include only dated measurements in the selected year',()=>{
 const stats=yearTotals({'2026-12-30':[{id:'a',title:'A',artist:'X',ms:3000,plays:1},{id:'a',title:'A',artist:'X',ms:5000,plays:0}], '2027-01-01':[{id:'b',ms:9000,plays:1}]},2026)
 assert.equal(stats.ms,8000);assert.equal(stats.plays,1);assert.equal(stats.days,1);assert.equal(stats.songs,1);assert.equal(stats.months[11],8000)
})
