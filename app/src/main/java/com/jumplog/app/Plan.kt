package com.jumplog.app
import java.time.LocalDate
import java.time.DayOfWeek
import java.time.temporal.TemporalAdjusters
import java.time.temporal.ChronoUnit
data class Exercise(val name:String,val sets:String,val note:String)
data class Session(val title:String,val exercises:List<Exercise>,val note:String="",val rest:Boolean=false)
object Plan {
val m1A = listOf(Exercise("Box jumps","3 × 5","step down"),Exercise("Back squat","4 × 6",""),Exercise("Romanian deadlift","3 × 8",""),Exercise("Calf raises","4 × 15",""),Exercise("Plank","3 × 45 s",""))
val m1B = listOf(Exercise("Pogo jumps","3 × 20",""),Exercise("Trap bar deadlift","4 × 6",""),Exercise("Hip thrust","3 × 10",""),Exercise("Walking lunges","3 × 10","per leg"),Exercise("Hanging knee raises","3 × 12",""))
val m1C = listOf(Exercise("Approach jumps","4 × 2","max height"),Exercise("Broad jumps","3 × 4",""),Exercise("Goblet squat","4 × 8",""),Exercise("Bulgarian split squat","3 × 8","per leg"),Exercise("Nordic curls","3 × 6","or leg curl machine"),Exercise("Single-leg calf raises","3 × 12","per leg"))
val m2A = listOf(Exercise("Approach jumps","5 × 2","max height"),Exercise("Back squat","5 × 4","heavy, push up fast"),Exercise("Jump squats","4 × 5","bodyweight or 10–20 kg"),Exercise("Romanian deadlift","3 × 6",""),Exercise("Calf raises","4 × 12","with weight"))
val m2B = listOf(Exercise("Box jumps","4 × 4","higher box"),Exercise("Trap bar deadlift","5 × 4","heavy"),Exercise("Hip thrust","3 × 8",""),Exercise("Kettlebell swings","3 × 12",""),Exercise("Pogo jumps","3 × 20",""))
val m2C = listOf(Exercise("Approach jumps","4 × 2",""),Exercise("Broad jumps","4 × 4",""),Exercise("Single-leg box jumps","3 × 4","per leg, low box"),Exercise("Front squat","4 × 5",""),Exercise("Bulgarian split squat","3 × 6","per leg, heavier"),Exercise("Nordic curls","3 × 6",""))
val m3A = listOf(Exercise("Depth jumps","4 × 4","30–40 cm box, jump up instantly"),Exercise("Approach jumps","6 × 2",""),Exercise("Back squat","4 × 3","heavy, fast"),Exercise("Jump squats","3 × 4",""),Exercise("Calf raises","3 × 12",""))
val m3B = listOf(Exercise("Box jumps","4 × 3","max height"),Exercise("Trap bar jumps","4 × 4","light"),Exercise("Trap bar deadlift","3 × 3",""),Exercise("Hip thrust","3 × 6",""))
val m3C = listOf(Exercise("Single-leg bounds","3 × 6","per leg"),Exercise("Approach jumps","5 × 2","film them"),Exercise("Bulgarian split squat","3 × 5","per leg"),Exercise("Nordic curls","2 × 6",""))
val dayD = listOf(Exercise("Band pull-aparts","2 × 15","warm-up"),Exercise("Medicine ball slam","4 × 6",""),Exercise("Med ball side throw","3 × 6","per side, at a wall"),Exercise("Pull-ups or lat pulldown","4 × 6–8",""),Exercise("Push-ups or dumbbell bench press","3 × 8–10",""),Exercise("One-arm dumbbell shoulder press","3 × 8","per arm"),Exercise("Seated cable row","3 × 10",""),Exercise("Face pulls","3 × 15",""),Exercise("Band external rotation","3 × 15","per arm"),Exercise("Pallof press","3 × 10","per side"),Exercise("Dead bug","3 × 10",""),Exercise("Farmer's carry","3 × 30 m",""))
val technique = listOf(Exercise("Arm swing drill","2 × 10","no jump"),Exercise("Last two steps","3 × 5","long low penultimate step"),Exercise("Full approach at 50%","2 × 4","slow → fast"),Exercise("Full approach, max jump","3 × 2","touch high"))
val days = listOf("Monday","Tuesday","Wednesday","Thursday","Friday","Saturday","Sunday")
val targets = mapOf(4 to ("+5 to +7 cm" to "82 kg"),8 to ("+11 to +14 cm" to "80 kg"),12 to ("+18 to +20 cm" to "78 kg"))
val months = listOf("Month 1 · Get strong","Month 2 · Strong + fast","Month 3 · Jump high")
val library = linkedMapOf("Leg days" to (m1A+m1B+m1C+m2A+m2B+m2C+m3A+m3B+m3C).map{it.name}.distinct(),"Saturday (Day D)" to dayD.map{it.name},"Approach technique" to technique.map{it.name})
fun monday(d:LocalDate)=d.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
fun offset(start:LocalDate)=ChronoUnit.DAYS.between(start,LocalDate.now()).toInt()
fun session(w:Int,d:Int):Session {
val m=(w-1)/4
val easy=if(w==12) "Easy week: half the sets, lighter weights. Final test at the end of the week." else ""
return when(d){
0 -> Session("Day A · Legs",listOf(m1A,m2A,m3A)[m],easy)
1,3 -> Session("Volleyball + approach technique",technique,"15 min at the start of practice, after warm-up.")
2 -> Session("Day B · Legs + jumps",listOf(m1B,m2B,m3B)[m],easy)
4 -> Session("Day C · Legs + jumps",listOf(m1C,m2C,m3C)[m],easy)
5 -> if(w==12) Session("Rest",emptyList(),"Easy week: no Day D.",true) else Session("Day D · Shoulders, back, belly",dayD,"Match on Saturday? Do this on Tuesday instead.")
else -> Session("Rest + 30–45 min walk",emptyList(),rest=true)
}}
}