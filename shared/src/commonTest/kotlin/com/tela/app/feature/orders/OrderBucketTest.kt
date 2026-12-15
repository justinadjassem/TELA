package com.tela.app.feature.orders

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class OrderBucketTest {
    // Jeudi 8 octobre 2026, comme dans la maquette.
    private val today = LocalDate(2026, 10, 8)

    @Test
    fun groupsByDeliveryDate() {
        assertEquals(OrderBucket.Today, bucketOf(today, today))
        assertEquals(OrderBucket.Today, bucketOf(LocalDate(2026, 10, 5), today)) // en retard
        assertEquals(OrderBucket.ThisWeek, bucketOf(LocalDate(2026, 10, 9), today)) // vendredi
        assertEquals(OrderBucket.ThisWeek, bucketOf(LocalDate(2026, 10, 11), today)) // dimanche
        assertEquals(OrderBucket.Later, bucketOf(LocalDate(2026, 10, 12), today)) // lundi suivant
        assertEquals(OrderBucket.NoDate, bucketOf(null, today))
    }
}
