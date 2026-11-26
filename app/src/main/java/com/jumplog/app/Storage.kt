package com.jumplog.app
import androidx.room.*
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.LocalTime
@Entity(primaryKeys=["week","day"])
data class CheckIn(val week:Int,val day:Int,val status:String="",val comment:String="",val jumpCm:Double?=null,val weightKg:Double?=null,val updatedAt:Long=0)
@Entity data class ExerciseGuide(@PrimaryKey val name:String,val description:String="",val link:String="",val imagePath:String?=null,val videoPath:String?=null) { @get:Ignore val hasGuide:Boolean get()=description.isNotBlank()||link.isNotBlank()||imagePath!=null||videoPath!=null }
@Entity data class Settings(@PrimaryKey val id:Int=1,val startDate:LocalDate=Plan.monday(LocalDate.now()),val baseJumpCm:Double?=null,val reminderTime:LocalTime?=null)
class Dates {
 @TypeConverter fun date(v:String?):LocalDate?=v?.let(LocalDate::parse)
 @TypeConverter fun dateString(v:LocalDate?):String?=v?.toString()
 @TypeConverter fun time(v:String?):LocalTime?=v?.let(LocalTime::parse)
 @TypeConverter fun timeString(v:LocalTime?):String?=v?.toString()
}
@Dao interface Store {
 @Query("SELECT * FROM CheckIn ORDER BY week, day") fun checks():Flow<List<CheckIn>>
 @Query("SELECT * FROM ExerciseGuide") fun guides():Flow<List<ExerciseGuide>>
 @Query("SELECT * FROM Settings WHERE id=1") fun settings():Flow<Settings?>
 @Insert(onConflict=OnConflictStrategy.REPLACE) suspend fun save(v:CheckIn)
 @Insert(onConflict=OnConflictStrategy.REPLACE) suspend fun save(v:ExerciseGuide)
 @Insert(onConflict=OnConflictStrategy.REPLACE) suspend fun save(v:Settings)
 @Insert(onConflict=OnConflictStrategy.IGNORE) suspend fun initialize(v:Settings)
}
@Database(entities=[CheckIn::class,ExerciseGuide::class,Settings::class],version=1,exportSchema=false)
@TypeConverters(Dates::class)
abstract class JumpDatabase:RoomDatabase(){abstract fun store():Store}
