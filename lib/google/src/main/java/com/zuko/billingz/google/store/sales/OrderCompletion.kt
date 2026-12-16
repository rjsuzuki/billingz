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

/**
 * How to finish a validated Google Play purchase.
 *
 * Google Play only needs the purchase token to finish a purchase: consuming and acknowledging
 * don't use the product details. The one choice is consume or acknowledge, which depends on the
 * product type.
 */
internal enum class OrderCompletion {
    /** Consume a consumable, so the user can buy it again. */
    CONSUME,

    /** Acknowledge a subscription. */
    ACKNOWLEDGE_SUBSCRIPTION,

    /** Acknowledge a non-consumable in-app product. */
    ACKNOWLEDGE_NON_CONSUMABLE,
}

/**
 * Decides how to finish a purchase of [productIds].
 *
 * - A subscription is acknowledged, never consumed.
 * - The purchase is consumed only when every product is consumable.
 * - It is acknowledged as a non-consumable when every product is a non-consumable, or a mix of
 *   consumables and non-consumables.
 * - It returns null if a product's type isn't known: the purchase must not be finished by
 *   guessing. Acknowledging a consumable stops the user from buying it again.
 *
 * @param productIds the products of the purchase. Google Play purchases usually have one.
 * @param productType returns the product's type, or null if it isn't known yet.
 */
internal fun orderCompletionFor(
    productIds: List<String>,
    productType: (productId: String) -> Productz.Type?
): OrderCompletion? {
    if (productIds.isEmpty()) {
        return null
    }
    val types = productIds.map { productId -> productType(productId) }
    return when {
        types.any { type -> type == null || type == Productz.Type.UNKNOWN } -> null
        types.any { type -> type == Productz.Type.SUBSCRIPTION } -> OrderCompletion.ACKNOWLEDGE_SUBSCRIPTION
        types.all { type -> type == Productz.Type.CONSUMABLE } -> OrderCompletion.CONSUME
        else -> OrderCompletion.ACKNOWLEDGE_NON_CONSUMABLE
    }
}
