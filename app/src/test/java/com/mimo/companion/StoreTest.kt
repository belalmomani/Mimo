package com.mimo.companion

import com.mimo.companion.store.MimoShape
import com.mimo.companion.store.ShapeCatalog
import com.mimo.companion.store.ShapeRarity
import com.mimo.companion.store.UnlockType
import org.junit.Assert.*
import org.junit.Test

class StoreTest {

    // In-memory fake that mirrors StoreRepository logic (no Android Context)
    private class FakeStore {
        private val owned = mutableSetOf<String>()
        private val adProgress = mutableMapOf<String, Int>() // shapeId -> ads watched
        private var balance = 1000 // generous balance for tests

        fun isOwned(shapeId: String): Boolean {
            val shape = ShapeCatalog.byId(shapeId) ?: return false
            return shape.isFree || owned.contains(shapeId)
        }

        fun unlockWithPoints(shapeId: String): String {
            val shape = ShapeCatalog.byId(shapeId) ?: return "INVALID"
            if (isOwned(shapeId)) return "ALREADY_OWNED"
            if (!shape.canUsePoints) return "INVALID"
            if (balance < shape.pointsCost) return "INSUFFICIENT"
            balance -= shape.pointsCost
            owned.add(shapeId)
            return "UNLOCKED"
        }

        fun recordAd(shapeId: String): String {
            val shape = ShapeCatalog.byId(shapeId) ?: return "INVALID"
            if (isOwned(shapeId)) return "ALREADY_OWNED"
            if (!shape.needsAds) return "INVALID"
            val newCount = (adProgress[shapeId] ?: 0) + 1
            adProgress[shapeId] = newCount
            return if (newCount >= shape.adCount) {
                owned.add(shapeId)
                "UNLOCKED"
            } else {
                "AD_PROGRESS"
            }
        }

        fun adsWatched(shapeId: String) = adProgress[shapeId] ?: 0
        fun getBalance() = balance
    }

    @Test
    fun `free shape is immediately owned`() {
        val store = FakeStore()
        val freeShape = ShapeCatalog.all.first { it.isFree }
        assertTrue(store.isOwned(freeShape.id))
    }

    @Test
    fun `non-free shape starts unowned`() {
        val store = FakeStore()
        val paid = ShapeCatalog.all.first { !it.isFree }
        assertFalse(store.isOwned(paid.id))
    }

    @Test
    fun `unlock with points succeeds`() {
        val store = FakeStore()
        val shape = ShapeCatalog.all.first { it.unlockType == UnlockType.POINTS }
        val result = store.unlockWithPoints(shape.id)
        assertEquals("UNLOCKED", result)
        assertTrue(store.isOwned(shape.id))
    }

    @Test
    fun `unlock with points deducts balance`() {
        val store = FakeStore()
        val shape = ShapeCatalog.all.first { it.unlockType == UnlockType.POINTS }
        val before = store.getBalance()
        store.unlockWithPoints(shape.id)
        assertEquals(before - shape.pointsCost, store.getBalance())
    }

    @Test
    fun `unlock already owned returns ALREADY_OWNED`() {
        val store = FakeStore()
        val shape = ShapeCatalog.all.first { it.unlockType == UnlockType.POINTS }
        store.unlockWithPoints(shape.id)
        assertEquals("ALREADY_OWNED", store.unlockWithPoints(shape.id))
    }

    @Test
    fun `ad unlock single ad`() {
        val store = FakeStore()
        val shape = ShapeCatalog.all.first { it.unlockType == UnlockType.AD_1 }
        assertEquals("UNLOCKED", store.recordAd(shape.id))
        assertTrue(store.isOwned(shape.id))
    }

    @Test
    fun `ad unlock multi-ad tracks progress`() {
        val store = FakeStore()
        val shape = ShapeCatalog.all.first { it.unlockType == UnlockType.AD_3 }
        assertEquals("AD_PROGRESS", store.recordAd(shape.id))
        assertEquals(1, store.adsWatched(shape.id))
        assertEquals("AD_PROGRESS", store.recordAd(shape.id))
        assertEquals(2, store.adsWatched(shape.id))
        assertEquals("UNLOCKED", store.recordAd(shape.id))
        assertTrue(store.isOwned(shape.id))
    }

    @Test
    fun `invalid shape id returns INVALID`() {
        val store = FakeStore()
        assertEquals("INVALID", store.unlockWithPoints("not_a_real_id"))
        assertEquals("INVALID", store.recordAd("not_a_real_id"))
    }

    @Test
    fun `catalog contains at least one of each type`() {
        val types = ShapeCatalog.all.map { it.unlockType }.toSet()
        assertTrue(types.contains(UnlockType.FREE))
        assertTrue(types.contains(UnlockType.POINTS))
    }

    @Test
    fun `catalog shapes have non-empty names and ids`() {
        ShapeCatalog.all.forEach { shape ->
            assertTrue("id empty: ${shape.id}", shape.id.isNotBlank())
            assertTrue("name empty: ${shape.nameAr}", shape.nameAr.isNotBlank())
        }
    }

    @Test
    fun `byId returns correct shape`() {
        val shape = ShapeCatalog.all.first()
        val found = ShapeCatalog.byId(shape.id)
        assertNotNull(found)
        assertEquals(shape.nameAr, found?.nameAr)
    }

    @Test
    fun `byId returns null for unknown id`() {
        assertNull(ShapeCatalog.byId("zzz_unknown"))
    }
}
