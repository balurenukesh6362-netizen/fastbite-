package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.model.CanteenSettingsEntity
import com.example.data.model.DishImageKey
import com.example.data.model.FeedbackEntity
import com.example.data.model.MealCategory
import com.example.data.model.MenuItemEntity
import com.example.data.model.NotificationEntity
import com.example.data.model.OrderEntity
import com.example.data.model.StaffAccountEntity
import com.example.data.model.WastageLogEntity

@Database(
    entities = [
        MenuItemEntity::class,
        OrderEntity::class,
        StaffAccountEntity::class,
        CanteenSettingsEntity::class,
        WastageLogEntity::class,
        FeedbackEntity::class,
        NotificationEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class FastBiteDatabase : RoomDatabase() {
    abstract fun fastBiteDao(): FastBiteDao

    companion object {
        @Volatile
        private var INSTANCE: FastBiteDatabase? = null

        fun getInstance(context: Context): FastBiteDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    FastBiteDatabase::class.java,
                    "fastbite_canteen.db"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

object DatabaseSeeder {
    suspend fun seedIfEmpty(dao: FastBiteDao) {
        if (dao.getSettings() == null) {
            dao.upsertSettings(
                CanteenSettingsEntity(
                    id = 1,
                    penaltyPercent = 10,
                    audioMuted = false
                )
            )
        }

        if (dao.getMenuCount() == 0) {
            dao.insertMenuItems(defaultMenu())
        }
    }

    private fun defaultMenu(): List<MenuItemEntity> = listOf(
        // Breakfast
        MenuItemEntity(
            name = "Crispy Masala Dosa & Coffee",
            description = "Golden fermented crepe stuffed with spiced potato masala, coconut chutney, sambar, and hot filter coffee.",
            category = MealCategory.BREAKFAST.name,
            price = 75.0,
            imageKey = DishImageKey.BREAKFAST.key,
            isAvailable = true,
            isVeg = true,
            prepTimeMinutes = 8,
            avgRating = 4.8,
            ratingCount = 64,
            scheduledDaysCsv = "MON,TUE,WED,THU,FRI,SAT,SUN",
            isComboDeal = true
        ),
        MenuItemEntity(
            name = "Idli Vada Breakfast Plate",
            description = "Three steamed fluffy idlis paired with crispy medu vada, tangy sambar, and twin chutneys.",
            category = MealCategory.BREAKFAST.name,
            price = 55.0,
            imageKey = DishImageKey.BREAKFAST.key,
            isAvailable = true,
            isVeg = true,
            prepTimeMinutes = 5,
            avgRating = 4.6,
            ratingCount = 41,
            scheduledDaysCsv = "MON,WED,FRI,SAT,SUN",
            isComboDeal = false
        ),
        MenuItemEntity(
            name = "Kanda Poha & Chai Combo",
            description = "Light flattened rice tempered with mustard seeds, curry leaves, roasted peanuts, and masala chai.",
            category = MealCategory.BREAKFAST.name,
            price = 45.0,
            imageKey = DishImageKey.SNACKS.key,
            isAvailable = true,
            isVeg = true,
            prepTimeMinutes = 6,
            avgRating = 4.5,
            ratingCount = 29,
            scheduledDaysCsv = "MON,TUE,THU,SAT",
            isComboDeal = true
        ),

        // Lunch
        MenuItemEntity(
            name = "Royal Veg Dum Biryani & Paneer Bowl",
            description = "Fragrant saffron basmati dum biryani served alongside creamy paneer butter masala, raita, and garlic naan.",
            category = MealCategory.LUNCH.name,
            price = 140.0,
            imageKey = DishImageKey.LUNCH.key,
            isAvailable = true,
            isVeg = true,
            prepTimeMinutes = 12,
            avgRating = 4.9,
            ratingCount = 88,
            scheduledDaysCsv = "MON,TUE,WED,THU,FRI,SAT,SUN",
            isComboDeal = true
        ),
        MenuItemEntity(
            name = "Homestyle North Indian Thali",
            description = "Dal tadka, seasonal sabzi, paneer curry, jeera rice, two butter rotis, pickle, and gulab jamun.",
            category = MealCategory.LUNCH.name,
            price = 120.0,
            imageKey = DishImageKey.LUNCH.key,
            isAvailable = true,
            isVeg = true,
            prepTimeMinutes = 10,
            avgRating = 4.7,
            ratingCount = 57,
            scheduledDaysCsv = "MON,TUE,WED,THU,FRI,SAT",
            isComboDeal = false
        ),
        MenuItemEntity(
            name = "Grilled Paneer Burger Lunch Box",
            description = "Char-grilled spiced paneer patty in toasted brioche bun with masala fries and mint lime cooler.",
            category = MealCategory.LUNCH.name,
            price = 135.0,
            imageKey = DishImageKey.COMBO.key,
            isAvailable = true,
            isVeg = true,
            prepTimeMinutes = 11,
            avgRating = 4.7,
            ratingCount = 34,
            scheduledDaysCsv = "TUE,THU,FRI,SUN",
            isComboDeal = true
        ),

        // Snacks
        MenuItemEntity(
            name = "Punjabi Samosa & Masala Chai",
            description = "Two flaky golden potato-pea samosas served hot with mint-coriander & tamarind chutneys plus spiced chai.",
            category = MealCategory.SNACKS.name,
            price = 40.0,
            imageKey = DishImageKey.SNACKS.key,
            isAvailable = true,
            isVeg = true,
            prepTimeMinutes = 5,
            avgRating = 4.9,
            ratingCount = 112,
            scheduledDaysCsv = "MON,TUE,WED,THU,FRI,SAT,SUN",
            isComboDeal = true
        ),
        MenuItemEntity(
            name = "Crispy Paneer Burger & Fries",
            description = "Crunchy herb-crusted paneer burger with house garlic dip, seasoned fries, and chilled mojito.",
            category = MealCategory.SNACKS.name,
            price = 99.0,
            imageKey = DishImageKey.COMBO.key,
            isAvailable = true,
            isVeg = true,
            prepTimeMinutes = 9,
            avgRating = 4.8,
            ratingCount = 46,
            scheduledDaysCsv = "MON,WED,FRI,SAT,SUN",
            isComboDeal = true
        ),
        MenuItemEntity(
            name = "Spiced Masala Chai & Bun Maska",
            description = "Cardamom-ginger brewed kettle chai paired with warm buttered sweet bun.",
            category = MealCategory.SNACKS.name,
            price = 35.0,
            imageKey = DishImageKey.SNACKS.key,
            isAvailable = true,
            isVeg = true,
            prepTimeMinutes = 4,
            avgRating = 4.6,
            ratingCount = 52,
            scheduledDaysCsv = "MON,TUE,WED,THU,FRI,SAT,SUN",
            isComboDeal = false
        )
    )
}
