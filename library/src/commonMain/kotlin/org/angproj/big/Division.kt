/**
 * Copyright (c) 2023-2026 by Kristoffer Paulsson <kristoffer.paulsson@talenten.se>.
 *
 * This software is available under the terms of the MIT license. Parts are licensed
 * under different terms if stated. The legal terms are attached to the LICENSE file
 * and are made available on:
 *
 *      https://opensource.org/licenses/MIT
 *
 * SPDX-License-Identifier: MIT
 *
 * Acknowledgement of algorithm:
 *      Michael McCloskey
 *      Timothy Buktu
 *
 * Contributors:
 *      Kristoffer Paulsson - Port to Kotlin and adaption to Angelos Project
 */
package org.angproj.big


/**
 * Returns the quotient when this [BigInt] is divided by the [other] [BigInt].
 *
 * The quotient is rounded towards zero (truncated).
 *
 * @param other The divisor [BigInt].
 * @return A new [BigInt] representing the quotient.
 * @throws ArithmeticException if the divisor is zero.
 * */
public operator fun BigInt.div(other: BigInt): BigInt = divide(other)

/**
 * Returns the remainder when this [BigInt] is divided by the [other] [BigInt].
 *
 * The sign of the remainder follows the sign of the dividend (this value).
 *
 * @param other The divisor [BigInt].
 * @return A new [BigInt] representing the remainder.
 * @throws ArithmeticException if the divisor is zero.
 * */
public operator fun BigInt.rem(other: BigInt): BigInt = remainder(other)

/**
 * Returns the quotient when this [BigInt] is divided by the [value] [BigInt].
 *
 * The quotient is rounded towards zero (truncated).
 *
 * @param value The divisor [BigInt].
 * @return A new [BigInt] representing the quotient.
 * @throws ArithmeticException if the divisor is zero.
 * */
public fun BigInt.divide(value: BigInt): BigInt = divideAndRemainder(value).first

/**
 * Returns the remainder when this [BigInt] is divided by the [value] [BigInt].
 *
 * @param value The divisor [BigInt].
 * @return A new [BigInt] representing the remainder.
 * @throws ArithmeticException if the divisor is zero.
 * */
public fun BigInt.remainder(value: BigInt): BigInt = divideAndRemainder(value).second

/**
 * Returns a pair of [BigInt] where the first value is the quotient and the second value is the remainder
 * when this [BigInt] is divided by the [value] [BigInt].
 *
 * @param value The divisor [BigInt].
 * @return A pair of [BigInt] representing the quotient and remainder.
 * @throws ArithmeticException if the divisor is zero.
 * */
public fun BigInt.divideAndRemainder(
    value: BigInt
): Pair<BigInt, BigInt> = when {
    value.sigNum.isZero() -> ensure { ArithmeticException("Divisor can not be zero.") }
    value.compareSpecial(BigInt.one) == BigCompare.EQUAL -> Pair(this, BigInt.zero)
    sigNum.isZero() -> Pair(BigInt.zero, BigInt.zero)
    else -> {
        val cmp = BigInt.innerCompareMagnitude(this.mag, value.mag)
        when {
            cmp.isLesser() -> Pair(BigInt.zero, this)
            cmp.isEqual() -> when {
                value.sigNum != this.sigNum -> Pair(BigInt.minusOne, BigInt.zero)
                else -> Pair(BigInt.one, BigInt.zero)
            }

            else -> {
                val qabs = this.abs()
                val vabs = value.abs()
                val result = when {
                    value.mag.size == 1 -> divideOneWord(
                        qabs.mag, qabs.sigNum,
                        vabs.mag, vabs.sigNum
                    )

                    else -> divideMagnitude(qabs.mag, vabs.mag)
                }
                Pair(
                    ExportImportBigInt.externalOf(
                        if (this.sigNum == value.sigNum) BigSigned.POSITIVE else BigSigned.NEGATIVE, result.first
                    ),
                    ExportImportBigInt.externalOf(this.sigNum, result.second)
                )
            }
        }
    }
}

internal fun divideOneWord(
    dividend: IntArray, dividendSig: BigSigned,
    divisor: IntArray, divisorSig: BigSigned
): Pair<IntArray, IntArray> {
    val dividendNz = dividend.firstNonzero()
    val divisorNz = divisor.firstNonzero()

    val sorLong = divisor.intGetComp(
        divisor.lastIndex, divisorSig, divisorNz
    ).longMask()
    val sorInt = sorLong.toInt()

    if (dividend.size == 1) {
        val dendValue: Long = dividend.intGetComp(
            dividend.lastIndex, dividendSig, dividendNz
        ).longMask()
        val q = (dendValue / sorLong)
        val r = (dendValue - q * sorLong)
        return Pair(
            intArrayOf(q.toInt()),
            intArrayOf(r.toInt()),
        )
    }
    val quotient = IntArray(dividend.size)

    val shift: Int = sorInt.countLeadingZeroBits()
    var rem: Int = dividend.intGetCompUnrev(
        0, dividendSig, dividendNz
    )
    var remLong = rem.longMask()
    if (remLong < sorLong) {
        quotient[0] = 0
    } else {
        quotient[0] = (remLong / sorLong).toInt()
        rem = (remLong - quotient[0] * sorLong).toInt()
        remLong = rem.longMask()
    }

    (dividend.lastIndex downTo 1).forEach { idx ->
        val dendEst = remLong shl Int.SIZE_BITS or dividend.intGetComp(
            idx - 1, dividendSig, dividendNz
        ).longMask()
        val tmp = divWord(dendEst, sorLong)
        rem = (tmp ushr Int.SIZE_BITS).toInt()
        quotient.intSet(idx - 1, (tmp and 0xffffffffL).toInt())
        remLong = rem.longMask()
    }

    return Pair(
        quotient,
        intArrayOf(if (shift > 0) rem % sorInt else rem)
    )
}

internal fun divideMagnitude(dividend: IntArray, divisor: IntArray): Pair<IntArray, IntArray> {
    val shift = divisor[0].countLeadingZeroBits()

    val sorLen = divisor.size
    val sorArr: IntArray = when {
        shift > 0 -> IntArray(divisor.size).also {
            copyAndShift(divisor, 0, divisor.size, it, 0, shift)
        }

        else -> divisor.copyOfRange(0, divisor.size)
    }
    val remArr: IntArray = when {
        shift <= 0 -> IntArray(dividend.size + 1).also { arr ->
            dividend.copyInto(arr, 1, 0, dividend.size)
        }

        dividend[0].countLeadingZeroBits() >= shift -> IntArray(dividend.size + 1).also { arr ->
            copyAndShift(dividend, 0, arr.lastIndex, arr, 1, shift)
        }

        else -> IntArray(dividend.size + 2).also { arr ->
            var c = 0
            val n2 = Int.SIZE_BITS - shift
            (1 until dividend.size + 1).forEach { idx ->
                val b = c
                c = dividend[idx - 1]
                arr[idx] = b shl shift or (c ushr n2)
            }
            arr[dividend.size + 1] = c shl shift
        }
    }

    val remLen = remArr.lastIndex
    val quotLen = remLen - sorLen + 1
    val quotArr = IntArray(quotLen)

    val sorHigh = sorArr[0]
    val sorHighLong = sorHigh.longMask()
    val sorLow = sorArr[1]

    quotArr.indices.forEach { idx ->
        var qhat: Int
        var qrem: Int
        var skipCorrection = false
        val nh = remArr[idx]
        val nh2 = nh + -0x80000000
        val nm = remArr[idx + 1]
        if (nh == sorHigh) {
            qhat = 0.inv()
            qrem = nh + nm
            skipCorrection = qrem + -0x80000000 < nh2
        } else {
            val nChunk = nh.toLong() shl Int.SIZE_BITS or nm.longMask()
            val tmp = divWord(nChunk, sorHighLong)
            qhat = (tmp and 0xffffffffL).toInt()
            qrem = (tmp ushr Int.SIZE_BITS).toInt()
        }
        if (qhat == 0) return@forEach
        if (!skipCorrection) {
            val nl = remArr[idx + 2].longMask()
            var rs = qrem.longMask() shl Int.SIZE_BITS or nl
            var estProd = sorLow.longMask() * qhat.longMask()
            if (estProd + Long.MIN_VALUE > rs + Long.MIN_VALUE) {
                qhat--
                qrem = (qrem.longMask() + sorHighLong).toInt()
                if (qrem.longMask() >= sorHighLong) {
                    estProd -= sorLow.longMask()
                    rs = qrem.longMask() shl Int.SIZE_BITS or nl
                    if (estProd + Long.MIN_VALUE > rs + Long.MIN_VALUE) qhat--
                }
            }
        }

        remArr[idx] = 0
        var carry: Long = 0
        (sorLen - 1 downTo 0).forEach { idx2 ->
            val prod: Long = sorArr[idx2].longMask() * qhat.longMask() + carry
            val diff = remArr[idx + idx2 + 1] - prod
            remArr[idx + idx2 + 1] = diff.toInt()
            carry = (prod ushr Int.SIZE_BITS) + (if ((diff and 0xffffffffL) > (prod.inv() and 0xffffffffL)) 1 else 0)
        }
        val borrow = carry.toInt()

        if (borrow + -0x80000000 > nh2) {
            carry = 0
            (sorArr.lastIndex downTo 0).forEach { idx2 ->
                val sum: Long = sorArr[idx2].longMask() + remArr[idx2 + idx + 1].longMask() + carry
                remArr[idx2 + idx + 1] = sum.toInt()
                carry = sum ushr Int.SIZE_BITS
            }
            qhat--
        }

        quotArr[idx] = qhat
    }

    return Pair(
        quotArr,
        if (shift > 0) primitiveShift(remArr, shift) else remArr
    )
}

internal fun divWord(dividend: Long, divisor: Long): Long = when {
    dividend >= 0 -> {
        val q = (dividend / divisor).toInt()
        val r = (dividend - q * divisor).toInt()
        r.toLong() shl Int.SIZE_BITS or q.longMask()
    }

    else -> {
        var q: Long = (dividend ushr 1) / (divisor ushr 1)
        var r: Long = dividend - q * divisor

        while (r < 0) {
            r += divisor
            q--
        }

        r shl Int.SIZE_BITS or (q and 0xffffffffL)
    }
}

internal fun primitiveShift(input: IntArray, n: Int): IntArray {
    val n2 = Int.SIZE_BITS - (n and 0x1F)
    val n3 = Int.SIZE_BITS - n2
    val value = input.copyOf(input.size - (n2 ushr 5))
    var c = value[0]
    (0 until value.lastIndex).forEach { idx ->
        val b = c
        c = value[idx + 1]
        value[idx] = b shl n2 or (c ushr n3)
    }
    value[value.lastIndex] = value[value.lastIndex] shl n2
    return value.copyOf(input.lastIndex)
}

internal fun copyAndShift(
    src: IntArray, srcFrom_: Int, srcLen: Int,
    dst: IntArray, dstFrom: Int, shift: Int
) {
    var srcFrom = srcFrom_
    val n2 = Int.SIZE_BITS - shift
    var c = src[srcFrom]
    for (i in 0 until srcLen - 1) {
        val b = c
        c = src[++srcFrom]
        dst[dstFrom + i] = b shl shift or (c ushr n2)
    }
    dst[dstFrom + srcLen - 1] = c shl shift
}