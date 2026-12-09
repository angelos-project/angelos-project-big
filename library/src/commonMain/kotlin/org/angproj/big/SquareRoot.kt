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
 *      Kristoffer Paulsson - Port to Kotlin and adaption to Angelos Project
 */
package org.angproj.big

/**
 * Computes the integer square root of this BigInt.
 *
 * This function uses a binary search algorithm to find the largest integer whose
 * square is less than or equal to this BigInt.
 *
 * @return The integer square root of this BigInt.
 * @throws ArithmeticException if this BigInt is negative.
 */
public fun BigInt.sqrt(): BigInt = sqrtAndRemainder().first

/**
 * Computes the integer square root of this BigInt and the remainder.
 *
 * This function uses a binary search algorithm to find the square root and then
 * calculates the remainder as (this - (sqrt * sqrt)).
 *
 * @return A Pair where the first element is the integer square root of this BigInt,
 *         and the second element is the remainder (this - (sqrt * sqrt)).
 * @throws ArithmeticException if this BigInt is negative.
 */
public fun BigInt.sqrtAndRemainder(): Pair<BigInt, BigInt> {
    ensure<ArithmeticException>(this >= BigInt.zero) { ArithmeticException("Square root of negative BigInt is not supported.") }
    if (this == BigInt.zero || this == BigInt.one) return Pair(this, BigInt.zero)

    var x = BigInt.one shl ((this.bitLength + 1) shr 1)
    while (true) {
        val y = (x + this / x) shr 1
        if (y >= x) return Pair(x, this - (x * x))
        x = y
    }
}

