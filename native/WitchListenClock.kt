// WitchMusic · Powered By The Covenant · GPL-3.0
package com.mochyy.mochymusic

import java.time.LocalDateTime
import kotlin.math.min

/**
 * Counts only real advancing playback. One row per listening session, checkpointed
 * during playback so the annual recap never has to wait for a song to finish.
 * The row id is used only by the serialized database transaction executor.
 */
internal class WitchListenClock<T> {
    class Session<T>(val track:T, val id:String, val timestamp:LocalDateTime) {
        var total=0L
        var submitted=0L
        var rowId=0L
    }
    data class Checkpoint<T>(val session:Session<T>, val delta:Long)
    private data class Sample(val id:String, val position:Long, val elapsed:Long, val speed:Float, val active:Boolean)
    private var session:Session<T>?=null
    private var previous:Sample?=null
    fun sample(track:T?,id:String?,position:Long,elapsed:Long,wall:LocalDateTime,speed:Float,active:Boolean,
               privateMode:Boolean,boundary:Boolean=false,discontinuity:Boolean=false,finish:Boolean=false):List<Checkpoint<T>> {
        val output=mutableListOf<Checkpoint<T>>()
        fun flush(s:Session<T>?,force:Boolean) {
            if(s==null || s.total<3000L)return
            val delta=s.total-s.submitted
            if(delta>0 && (force||s.submitted==0L||delta>=5000L)){
                s.submitted=s.total
                output.add(Checkpoint(s,delta))
            }
        }
        val old=session
        val before=previous
        val same=old!=null && id==old.id && old.timestamp.toLocalDate()==wall.toLocalDate()
        if(!privateMode && !boundary && !discontinuity && same && before!=null && before.id==id && before.active){
            val dt=elapsed-before.elapsed
            val advance=position-before.position
            val rate=before.speed.coerceIn(.1f,5f)
            // Reject large gaps, backwards positions and seeks. Count wall-time, not skipped media.
            if(dt in 1L..2500L && advance>0 && advance <= dt*rate+250){
                old!!.total+=min(dt,(advance/rate).toLong())
            }
        }
        if(!same || privateMode || boundary || track==null || id==null || finish){
            flush(old,true)
            session=null
            previous=null
        }else flush(old,!active||discontinuity)
        if(!privateMode && !finish && track!=null && id!=null){
            if(session==null && active)session=Session(track,id,wall)
            previous=Sample(id,position,elapsed,speed,active)
        }
        return output
    }
}
