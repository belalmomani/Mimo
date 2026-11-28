package com.mimo.companion

import com.mimo.companion.points.PointsConfig
import com.mimo.companion.points.PointsTransaction
import com.mimo.companion.points.TransactionType
import org.junit.Assert.*
import org.junit.Test

class PointsTest {

    // Pure in-memory simulation of PointsRepository logic (no Android Context)
    private class FakePoints(initial: Int = 0) {
        var balance = initial
            private set
        val transactions = mutableListOf<PointsTransaction>()
        private val usedAds = mutableSetOf<String>()
        private var welcomeGiven = false

        fun credit(amount: Int, type: TransactionType, note: String = ""): Boolean {
            if (amount <= 0) return false
            balance += amount
            transactions += PointsTransaction(type, amount, balance, note)
            return true
        }

        fun debit(amount: Int, type: TransactionType, note: String = ""): Boolean {
            if (amount <= 0 || balance < amount) return false
            balance -= amount
            transactions += PointsTransaction(type, -amount, balance, note)
            return true
        }

        fun creditAdReward(adId: String): Boolean {
            if (!PointsConfig.adsEnabled) return false
            if (usedAds.contains(adId)) return false
            usedAds.add(adId)
            return credit(PointsConfig.POINTS_PER_AD, TransactionType.AD_REWARD, "ad:$adId")
        }

        fun giveWelcomeBonus(): Boolean {
            if (welcomeGiven) return false
            welcomeGiven = true
            return credit(PointsConfig.WELCOME_BONUS, TransactionType.WELCOME_BONUS)
        }

        fun hasEnough(amount: Int) = balance >= amount
    }

    @Test
    fun `initial balance is zero`() {
        val p = FakePoints()
        assertEquals(0, p.balance)
    }

    @Test
    fun `credit increases balance`() {
        val p = FakePoints()
        p.credit(10, TransactionType.MANUAL_CREDIT)
        assertEquals(10, p.balance)
    }

    @Test
    fun `debit decreases balance`() {
        val p = FakePoints(100)
        val ok = p.debit(30, TransactionType.SHAPE_UNLOCK)
        assertTrue(ok)
        assertEquals(70, p.balance)
    }

    @Test
    fun `debit fails when insufficient`() {
        val p = FakePoints(10)
        val ok = p.debit(50, TransactionType.SHAPE_UNLOCK)
        assertFalse(ok)
        assertEquals(10, p.balance)
    }

    @Test
    fun `debit zero returns false`() {
        val p = FakePoints(100)
        assertFalse(p.debit(0, TransactionType.SHAPE_UNLOCK))
    }

    @Test
    fun `credit zero returns false`() {
        val p = FakePoints()
        assertFalse(p.credit(0, TransactionType.MANUAL_CREDIT))
    }

    @Test
    fun `welcome bonus given once`() {
        val p = FakePoints()
        assertTrue(p.giveWelcomeBonus())
        assertFalse(p.giveWelcomeBonus())
        assertEquals(PointsConfig.WELCOME_BONUS, p.balance)
    }

    @Test
    fun `ad reward deduplication`() {
        val p = FakePoints()
        assertTrue(p.creditAdReward("ad_001"))
        assertFalse(p.creditAdReward("ad_001"))  // duplicate
        assertTrue(p.creditAdReward("ad_002"))    // new ad
        assertEquals(PointsConfig.POINTS_PER_AD * 2, p.balance)
    }

    @Test
    fun `transaction history is recorded`() {
        val p = FakePoints()
        p.credit(50, TransactionType.MANUAL_CREDIT, "test")
        p.debit(20, TransactionType.SHAPE_UNLOCK, "shape")
        assertEquals(2, p.transactions.size)
        assertEquals(50, p.transactions[0].amount)
        assertEquals(-20, p.transactions[1].amount)
    }

    @Test
    fun `balanceAfter in transaction matches actual balance`() {
        val p = FakePoints()
        p.credit(100, TransactionType.MANUAL_CREDIT)
        p.debit(40, TransactionType.SHAPE_UNLOCK)
        assertEquals(60, p.transactions.last().balanceAfter)
        assertEquals(60, p.balance)
    }

    @Test
    fun `hasEnough returns correct result`() {
        val p = FakePoints(50)
        assertTrue(p.hasEnough(50))
        assertFalse(p.hasEnough(51))
    }
}
