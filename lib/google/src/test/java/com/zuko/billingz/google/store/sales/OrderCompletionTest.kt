/*
 *
 *  * Copyright 2021 rjsuzuki
 *  *
 *  * Licensed under the Apache License, Version 2.0 (the "License");
 *  * you may not use this file except in compliance with the License.
 *  * You may obtain a copy of the License at
 *  *
 *  * http://www.apache.org/licenses/LICENSE-2.0
 *  *
 *  * Unless required by applicable law or agreed to in writing, software
 *  * distributed under the License is distributed on an "AS IS" BASIS,
 *  * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *  * See the License for the specific language governing permissions and
 *  * limitations under the License.
 *  *
 *
 */
package com.zuko.billingz.google.store.sales

import com.zuko.billingz.core.store.model.Productz
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class OrderCompletionTest {

    private fun typesOf(vararg products: Pair<String, Productz.Type>): (String) -> Productz.Type? {
        val types = products.toMap()
        return { productId -> types[productId] }
    }

    @Test
    fun `unknown product type is not completed`() {
        assertNull(orderCompletionFor(listOf("weekly"), typesOf()))
    }

    @Test
    fun `UNKNOWN product type is not completed`() {
        assertNull(orderCompletionFor(listOf("weekly"), typesOf("weekly" to Productz.Type.UNKNOWN)))
    }

    @Test
    fun `purchase with no product id is not completed`() {
        assertNull(orderCompletionFor(emptyList(), typesOf()))
    }

    @Test
    fun `subscription is acknowledged`() {
        val completion = orderCompletionFor(listOf("weekly"), typesOf("weekly" to Productz.Type.SUBSCRIPTION))
        assertEquals(OrderCompletion.ACKNOWLEDGE_SUBSCRIPTION, completion)
    }

    @Test
    fun `consumable is consumed`() {
        val completion = orderCompletionFor(listOf("credits_100"), typesOf("credits_100" to Productz.Type.CONSUMABLE))
        assertEquals(OrderCompletion.CONSUME, completion)
    }

    @Test
    fun `non-consumable is acknowledged`() {
        val completion = orderCompletionFor(listOf("lifetime"), typesOf("lifetime" to Productz.Type.NON_CONSUMABLE))
        assertEquals(OrderCompletion.ACKNOWLEDGE_NON_CONSUMABLE, completion)
    }

    @Test
    fun `purchase with one unknown product is not completed`() {
        val completion = orderCompletionFor(
            productIds = listOf("credits_100", "credits_500"),
            productType = typesOf("credits_100" to Productz.Type.CONSUMABLE)
        )
        assertNull(completion)
    }

    @Test
    fun `purchase mixing consumable and non-consumable is acknowledged, not consumed`() {
        val completion = orderCompletionFor(
            productIds = listOf("credits_100", "lifetime"),
            productType = typesOf("credits_100" to Productz.Type.CONSUMABLE, "lifetime" to Productz.Type.NON_CONSUMABLE)
        )
        assertEquals(OrderCompletion.ACKNOWLEDGE_NON_CONSUMABLE, completion)
    }
}
