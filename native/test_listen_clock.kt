package com.mochyy.mochymusic
import java.time.LocalDateTime
fun main(){
    val clock=WitchListenClock<String>()
    val wall=LocalDateTime.of(2026,12,30,10,0)
    val events=mutableListOf<WitchListenClock.Checkpoint<String>>()
    fun sample(t:Long,pos:Long=t,active:Boolean=true,privateMode:Boolean=false,boundary:Boolean=false,discontinuity:Boolean=false,finish:Boolean=false){
        events+=clock.sample("a","a",pos,t,wall,1f,active,privateMode,boundary,discontinuity,finish)
    }
    for(i in 0L..9L)sample(i*1000)
    check(events.map{it.delta}==listOf(3000L,5000L))
    sample(9000,finish=true)
    check(events.map{it.delta}==listOf(3000L,5000L,1000L))
    sample(10000,0,privateMode=true);sample(11000,1000,privateMode=true)
    sample(12000,2000);sample(13000,3000);sample(14000,90000,discontinuity=true);sample(15000,91000);sample(16000,92000)
    check(events.last().delta==3000L)
    sample(17000,92000,active=false);sample(18000,92000,active=false);sample(19000,92000,finish=true)
    check(events.sumOf{it.delta}==12000L)
    println("WitchListenClock: checkpoint, seek, privacy, pause and finish verified")
}
