package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.ai.PlaceholderAiRepository
import com.example.data.local.FastBiteDatabase
import com.example.data.model.CustomerSession
import com.example.data.model.LoginMethod
import com.example.data.model.PaymentMethod
import com.example.data.model.StaffRole
import com.example.data.model.TokenType
import com.example.data.repository.FastBiteRepository
import com.example.security.InputValidators
import com.example.security.MaskingUtils
import com.example.security.PasswordHasher
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FastBiteSecurityAndBusinessTest {

    private lateinit var db: FastBiteDatabase
    private lateinit var repository: FastBiteRepository

    @Before
    fun setUp() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, FastBiteDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = FastBiteRepository(db.fastBiteDao(), context)
        repository.initializeDatabase()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun passwordHasher_and_validators_work_securely() {
        val hashed = PasswordHasher.hashPassword("FastBite@2026")
        assertTrue(PasswordHasher.verifyPassword("FastBite@2026", hashed.hashBase64, hashed.saltBase64))
        assertFalse(PasswordHasher.verifyPassword("WrongPass@2026", hashed.hashBase64, hashed.saltBase64))

        assertNotNull(InputValidators.passwordStrengthError("weak"))
        assertEquals(null, InputValidators.passwordStrengthError("Strong#Pass9"))
        assertTrue(InputValidators.isValidGmail("owner@gmail.com"))
        assertFalse(InputValidators.isValidGmail("owner@yahoo.com"))
        assertEquals("**** **** 7890", MaskingUtils.maskBankAccount("12345678907890"))
    }

    @Test
    fun staff_login_requires_valid_password_and_owner_only_bank_access() = runTest {
        // Register Owner & Staff
        val ownerRes = repository.registerStaffOrOwner("Asha Owner", "asha.owner@gmail.com", "Owner@1234", StaffRole.OWNER)
        val staffRes = repository.registerStaffOrOwner("Ravi Staff", "ravi.staff@gmail.com", "Staff@1234", StaffRole.STAFF)
        assertTrue(ownerRes.isSuccess)
        assertTrue(staffRes.isSuccess)

        // Blank or wrong password must fail
        assertTrue(repository.authenticateStaff("ravi.staff@gmail.com", "").isFailure)
        assertTrue(repository.authenticateStaff("ravi.staff@gmail.com", "Wrong@1234").isFailure)
        assertTrue(repository.authenticateStaff("ravi.staff@gmail.com", "Staff@1234").isSuccess)

        // Staff cannot add bank account
        val staffBankAttempt = repository.updateOwnerBankAccount(
            ownerEmail = "ravi.staff@gmail.com",
            ownerPassword = "Staff@1234",
            accountHolder = "Ravi",
            bankName = "SBI",
            accountNumber = "123456789012",
            ifscCode = "SBIN0001234",
            upiId = "ravi@sbi"
        )
        assertTrue(staffBankAttempt.isFailure)

        // Owner with valid password can link bank account
        val ownerBankAttempt = repository.updateOwnerBankAccount(
            ownerEmail = "asha.owner@gmail.com",
            ownerPassword = "Owner@1234",
            accountHolder = "Asha Canteen",
            bankName = "HDFC Bank",
            accountNumber = "50100998877665",
            ifscCode = "HDFC0001234",
            upiId = "fastbite@hdfcbank"
        )
        assertTrue(ownerBankAttempt.isSuccess)

        val settings = repository.observeSettings().first()!!
        assertEquals("**** **** 7665", settings.maskedAccountNumber)
    }

    @Test
    fun online_and_cod_tokens_and_cancellation_penalty_refund() = runTest {
        repository.registerStaffOrOwner("Owner", "owner@gmail.com", "Owner@1234", StaffRole.OWNER)
        repository.updateOwnerBankAccount(
            ownerEmail = "owner@gmail.com",
            ownerPassword = "Owner@1234",
            accountHolder = "Owner",
            bankName = "ICICI Bank",
            accountNumber = "987654321012",
            ifscCode = "ICIC0000456",
            upiId = "owner@icici"
        )
        repository.updatePenaltyPercent(20)

        val menu = repository.observeMenu().first()
        val dish = menu.first()
        val customer = CustomerSession("Kiran", "kiran@gmail.com", LoginMethod.GOOGLE)

        // Online order -> Permanent Token + Settlement to Owner Bank
        val onlineOrder = repository.placeOrder(
            customer = customer,
            items = listOf(dish to 2),
            paymentMethod = PaymentMethod.GOOGLE_PAY,
            scheduledPickupTime = "1:00 PM"
        ).getOrThrow()

        assertEquals(TokenType.PERMANENT, onlineOrder.tokenTypeEnum())
        assertTrue(onlineOrder.settlementAccountMask.contains("**** **** 1012"))

        // Cancel online order -> 20% penalty deducted, 80% refunded
        val cancelled = repository.cancelOrder(onlineOrder).getOrThrow()
        assertEquals(20, cancelled.penaltyPercentApplied)
        assertEquals(onlineOrder.totalAmount * 0.20, cancelled.penaltyAmount, 0.01)
        assertEquals(onlineOrder.totalAmount * 0.80, cancelled.refundAmount, 0.01)

        // COD order -> Temporary Token
        val codOrder = repository.placeOrder(
            customer = customer,
            items = listOf(dish to 1),
            paymentMethod = PaymentMethod.COD,
            scheduledPickupTime = "ASAP"
        ).getOrThrow()
        assertEquals(TokenType.TEMPORARY, codOrder.tokenTypeEnum())

        // AI Placeholder returns labeled sample picks
        val aiBundle = PlaceholderAiRepository().getRecommendations(menu, listOf(codOrder))
        assertTrue(aiBundle.isPlaceholderMode)
        assertTrue(aiBundle.recommendations.isNotEmpty())
    }
}
