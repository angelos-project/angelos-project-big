/**
 * Copyright (c) 2023-2025 by Kristoffer Paulsson <kristoffer.paulsson@talenten.se>.
 *
 * This software is available under the terms of the MIT license. Parts are licensed
 * under different terms if stated. The legal terms are attached to the LICENSE file
 * and are made available on:
 *
 *      https://opensource.org/licenses/MIT
 *
 * SPDX-License-Identifier: MIT
 *
 * Contributors:
 *      Kristoffer Paulsson - initial implementation
 */
package org.angproj.big

/**
 * Raises this [BigInt] to the power of the given [exponent].
 *
 * This function uses exponentiation by squaring for efficient computation.
 * Special cases:
 * - Any number to the power of 0 equals 1 (except BigInt.zero^0 returns 0)
 * - Any number to the power of 1 equals itself
 * - 0 raised to any power equals 0
 *
 * @param exponent The non-negative exponent to raise this [BigInt] to.
 * @return A new [BigInt] representing the result of this [BigInt] raised to [exponent].
 * @throws ArithmeticException if the exponent is negative.
 * @throws ArithmeticException if the exponent is so large that the result would exceed available memory.
 */
public fun BigInt.pow(exponent: Int): BigInt = when {
    exponent < 0 -> ensure { ArithmeticException("Exponent can not be negative") }
    exponent == 0 -> BigInt.one
    exponent == 1 -> this
    sigNum.isZero() -> this
    else -> {
        val size = (bitCount * exponent shr 5) + 2 * mag.size
        ensure(size < Int.MAX_VALUE) { ArithmeticException("Exponent is so large so there is to little memory left.") }
        BigInt.innerPower(this, exponent)
    }
}

internal fun BigInt.Companion.innerPower(base: BigInt, exponent: Int): BigInt {
    var rest = exponent
    var total = BigInt.zero
    while (rest > 1) {
        var square = base
        val pow2 = LoadAndSaveBigInt.bitLengthForInt(rest)
        rest = (rest and (1 shl pow2 - 1).inv())
        (0 until pow2 - 1).forEach { _ -> square = square.multiply(square) }
        total = when (total.sigNum.isZero()) {
            false -> (total.multiply(square))
            else -> square
        }
    }
    if (rest == 1) total = (total * base)
    return total
}