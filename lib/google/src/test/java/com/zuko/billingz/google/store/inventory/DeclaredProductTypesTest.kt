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
package com.zuko.billingz.google.store.inventory

import com.zuko.billingz.core.store.model.Productz
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DeclaredProductTypesTest {

    @Test
    fun `declared type is known right away`() {
        val declared = DeclaredProductTypes()
        declared.declare(mapOf("credits_100" to Productz.Type.CONSUMABLE))
        assertEquals(Productz.Type.CONSUMABLE, declared.typeOf("credits_100"))
    }

    @Test
    fun `a later, smaller declaration does not erase earlier types`() {
        val declared = DeclaredProductTypes()
        declared.declare(mapOf("credits_100" to Productz.Type.CONSUMABLE, "weekly" to Productz.Type.SUBSCRIPTION))
        declared.declare(mapOf("weekly" to Productz.Type.SUBSCRIPTION))
        assertEquals(Productz.Type.CONSUMABLE, declared.typeOf("credits_100"))
    }

    @Test
    fun `UNKNOWN is ignored`() {
        val declared = DeclaredProductTypes()
        declared.declare(mapOf("weekly" to Productz.Type.UNKNOWN))
        assertNull(declared.typeOf("weekly"))
        declared.declare(mapOf("weekly" to Productz.Type.SUBSCRIPTION))
        assertEquals(Productz.Type.SUBSCRIPTION, declared.typeOf("weekly"))
    }

    @Test
    fun `product declared with two different types is not trusted`() {
        val declared = DeclaredProductTypes()
        declared.declare(mapOf("lifetime" to Productz.Type.NON_CONSUMABLE))
        val conflicts = declared.declare(mapOf("lifetime" to Productz.Type.CONSUMABLE))
        assertEquals(setOf("lifetime"), conflicts)
        assertNull(declared.typeOf("lifetime"))
    }

    @Test
    fun `a conflict is reported once`() {
        val declared = DeclaredProductTypes()
        declared.declare(mapOf("lifetime" to Productz.Type.NON_CONSUMABLE))
        declared.declare(mapOf("lifetime" to Productz.Type.CONSUMABLE))
        assertEquals(emptySet<String>(), declared.declare(mapOf("lifetime" to Productz.Type.CONSUMABLE)))
    }

    @Test
    fun `product never declared has no type`() {
        assertNull(DeclaredProductTypes().typeOf("weekly"))
    }

    @Test
    fun `declared type wins over the cached type`() {
        assertEquals(
            Productz.Type.NON_CONSUMABLE,
            resolveProductType(declaredType = Productz.Type.NON_CONSUMABLE, cachedType = Productz.Type.CONSUMABLE)
        )
    }

    @Test
    fun `without a declaration, a cached subscription is trusted`() {
        assertEquals(Productz.Type.SUBSCRIPTION, resolveProductType(declaredType = null, cachedType = Productz.Type.SUBSCRIPTION))
    }

    @Test
    fun `without a declaration, a guessed in-app type is not trusted`() {
        assertNull(resolveProductType(declaredType = null, cachedType = Productz.Type.CONSUMABLE))
        assertNull(resolveProductType(declaredType = null, cachedType = Productz.Type.NON_CONSUMABLE))
    }

    @Test
    fun `conflicting declaration does not fall back to a guessed in-app type`() {
        val declared = DeclaredProductTypes()
        declared.declare(mapOf("lifetime" to Productz.Type.NON_CONSUMABLE))
        declared.declare(mapOf("lifetime" to Productz.Type.CONSUMABLE))
        assertNull(resolveProductType(declared.typeOf("lifetime"), cachedType = Productz.Type.CONSUMABLE))
    }

    @Test
    fun `UNKNOWN declaration and no cache gives no type`() {
        assertNull(resolveProductType(declaredType = Productz.Type.UNKNOWN, cachedType = null))
    }
}
