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
import java.util.concurrent.ConcurrentHashMap

/**
 * The product types the app declared with `Agentz.queryInventory`, kept for the whole store
 * session. They are known as soon as the app declares them, before Google Play returns the
 * product details, so a purchase can be finished without waiting for the inventory.
 *
 * Each declaration adds to the types already known; a later, smaller declaration doesn't erase
 * them. A product declared with two different types is not trusted: [typeOf] returns null for it.
 * That keeps a wrong declaration from consuming a non-consumable purchase.
 */
internal class DeclaredProductTypes {
    private val types = ConcurrentHashMap<String, Productz.Type>()
    private val conflictingProductIds: MutableSet<String> = ConcurrentHashMap.newKeySet()

    /**
     * Adds the types in [products]. [Productz.Type.UNKNOWN] is ignored.
     * @return the product ids now declared with two different types.
     */
    fun declare(products: Map<String, Productz.Type>): Set<String> {
        val newConflicts = mutableSetOf<String>()
        products.forEach { (productId, type) ->
            if (type != Productz.Type.UNKNOWN) {
                val previous = types.putIfAbsent(productId, type)
                if (previous != null && previous != type && conflictingProductIds.add(productId)) {
                    newConflicts.add(productId)
                }
            }
        }
        return newConflicts
    }

    /** The declared type of [productId], or null if it wasn't declared or was declared twice differently. */
    fun typeOf(productId: String): Productz.Type? {
        if (productId in conflictingProductIds) {
            return null
        }
        return types[productId]
    }
}

/**
 * The product type to finish a purchase with, or null if it isn't known.
 *
 * - The app's declared type comes first: only the app knows if an in-app product is consumable.
 * - Without one (never declared, or declared twice differently), only a cached subscription is
 *   trusted. Google Play returns subscription details only for a subscription. A cached in-app
 *   type is not trusted: billingz guesses it from the query (`queryProduct(sku, UNKNOWN)` caches
 *   the product as both consumable and non-consumable), and a wrong guess could consume a
 *   non-consumable.
 *
 * @param declaredType the type the app declared, or null.
 * @param cachedType the type of the product cached from Google Play, or null.
 */
internal fun resolveProductType(declaredType: Productz.Type?, cachedType: Productz.Type?): Productz.Type? {
    if (declaredType != null && declaredType != Productz.Type.UNKNOWN) {
        return declaredType
    }
    return cachedType?.takeIf { type -> type == Productz.Type.SUBSCRIPTION }
}
