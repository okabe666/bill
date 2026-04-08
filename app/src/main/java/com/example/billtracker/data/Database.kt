package com.example.billtracker.data

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

// ======== 实体: 标签 ========
@Entity(tableName = "tags")
data class Tag(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val iconName: String = "Label" // 默认图标
)

// ======== 实体: 账单 ========
@Entity(tableName = "bills")
data class Bill(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val amount: Double,
    val tagId: Int, // 关连标签
    val date: Long = System.currentTimeMillis(),
    val remark: String = "",
    val isIncome: Boolean = false, // false为支出，true为收入
    val imagePath: String? = null // 本地图片路径
)

// ======== 实体: 每月预算/初始余额 ========
@Entity(tableName = "monthly_budgets")
data class MonthlyBudget(
    @PrimaryKey val yearMonth: String, // 格式: "yyyy-MM"
    val budget: Double
)

// ======== 数据传输对象 (带标签信息的账单) ========
data class BillWithTag(
    @Embedded val bill: Bill,
    @Relation(
        parentColumn = "tagId",
        entityColumn = "id"
    )
    val tag: Tag
)

// ======== 数据访问对象 (DAO) ========
@Dao
interface BillDao {
    @Transaction
    @Query("SELECT * FROM bills ORDER BY date DESC")
    fun getAllBillsWithTags(): Flow<List<BillWithTag>>

    @Query("SELECT * FROM tags")
    fun getAllTags(): Flow<List<Tag>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTag(tag: Tag)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBill(bill: Bill)

    @Update
    suspend fun updateBill(bill: Bill)

    @Delete
    suspend fun deleteBill(bill: Bill)

    @Query("SELECT * FROM monthly_budgets WHERE yearMonth = :yearMonth")
    suspend fun getBudget(yearMonth: String): MonthlyBudget?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun setBudget(budget: MonthlyBudget)
}

// ======== 数据库实例 ========
@Database(entities = [Bill::class, Tag::class, MonthlyBudget::class], version = 2, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun billDao(): BillDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "bill_database"
                )
                .fallbackToDestructiveMigration() // 因为增加新表和新列导致版本号升级，在测试期我们使用破坏性升级(清空老数据)以防止引发崩溃
                // 初始化默认标签
                .addCallback(object : RoomDatabase.Callback() {
                    override fun onCreate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                        super.onCreate(db)
                        // 预插入一些常见标签
                        db.execSQL("INSERT INTO tags (name, iconName) VALUES ('餐饮', 'Restaurant')")
                        db.execSQL("INSERT INTO tags (name, iconName) VALUES ('交通', 'DirectionsCar')")
                        db.execSQL("INSERT INTO tags (name, iconName) VALUES ('购物', 'ShoppingCart')")
                    }
                })
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
