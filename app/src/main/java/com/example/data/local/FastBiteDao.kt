package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.CanteenSettingsEntity
import com.example.data.model.FeedbackEntity
import com.example.data.model.MenuItemEntity
import com.example.data.model.NotificationEntity
import com.example.data.model.OrderEntity
import com.example.data.model.StaffAccountEntity
import com.example.data.model.WastageLogEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface FastBiteDao {

    // Menu Items
    @Query("SELECT * FROM menu_items ORDER BY id ASC")
    fun observeMenuItems(): Flow<List<MenuItemEntity>>

    @Query("SELECT COUNT(*) FROM menu_items")
    suspend fun getMenuCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMenuItems(items: List<MenuItemEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMenuItem(item: MenuItemEntity): Long

    @Update
    suspend fun updateMenuItem(item: MenuItemEntity)

    @Query("DELETE FROM menu_items WHERE id = :id")
    suspend fun deleteMenuItem(id: Long)

    @Query("UPDATE menu_items SET isAvailable = :available WHERE id = :id")
    suspend fun updateDishAvailability(id: Long, available: Boolean)

    @Query("SELECT * FROM menu_items WHERE id = :id LIMIT 1")
    suspend fun getMenuItemById(id: Long): MenuItemEntity?

    // Orders
    @Query("SELECT * FROM orders ORDER BY createdAtMillis DESC")
    fun observeAllOrders(): Flow<List<OrderEntity>>

    @Query("SELECT * FROM orders WHERE customerContact = :contact ORDER BY createdAtMillis DESC")
    fun observeOrdersForCustomer(contact: String): Flow<List<OrderEntity>>

    @Query("SELECT COUNT(*) FROM orders")
    suspend fun getOrderCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrder(order: OrderEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrders(orders: List<OrderEntity>)

    @Update
    suspend fun updateOrder(order: OrderEntity)

    @Query("SELECT * FROM orders WHERE id = :id LIMIT 1")
    suspend fun getOrderById(id: Long): OrderEntity?

    // Staff Accounts
    @Query("SELECT * FROM staff_accounts")
    fun observeStaffAccounts(): Flow<List<StaffAccountEntity>>

    @Query("SELECT * FROM staff_accounts WHERE email = :email LIMIT 1")
    suspend fun getStaffAccountByEmail(email: String): StaffAccountEntity?

    @Query("SELECT COUNT(*) FROM staff_accounts")
    suspend fun getStaffCount(): Int

    @Query("SELECT COUNT(*) FROM staff_accounts WHERE role = 'OWNER'")
    suspend fun getOwnerCount(): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertStaffAccount(account: StaffAccountEntity)

    // Settings
    @Query("SELECT * FROM canteen_settings WHERE id = 1")
    fun observeSettings(): Flow<CanteenSettingsEntity?>

    @Query("SELECT * FROM canteen_settings WHERE id = 1")
    suspend fun getSettings(): CanteenSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSettings(settings: CanteenSettingsEntity)

    // Wastage Logs
    @Query("SELECT * FROM wastage_logs ORDER BY createdAtMillis DESC")
    fun observeWastageLogs(): Flow<List<WastageLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWastageLog(log: WastageLogEntity)

    // Feedback
    @Query("SELECT * FROM feedback_reports ORDER BY createdAtMillis DESC")
    fun observeFeedback(): Flow<List<FeedbackEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFeedback(feedback: FeedbackEntity)

    @Query("UPDATE feedback_reports SET isResolved = :resolved WHERE id = :id")
    suspend fun updateFeedbackResolved(id: Long, resolved: Boolean)

    // Notifications
    @Query("SELECT * FROM app_notifications WHERE targetAudience = :audience ORDER BY createdAtMillis DESC")
    fun observeNotificationsForAudience(audience: String): Flow<List<NotificationEntity>>

    @Query("SELECT * FROM app_notifications WHERE targetAudience = 'CUSTOMER' AND targetContact = :contact ORDER BY createdAtMillis DESC")
    fun observeCustomerNotifications(contact: String): Flow<List<NotificationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotification(notification: NotificationEntity)

    @Query("UPDATE app_notifications SET isRead = 1 WHERE targetAudience = :audience AND targetContact = :contact")
    suspend fun markCustomerNotificationsRead(audience: String, contact: String)
}
