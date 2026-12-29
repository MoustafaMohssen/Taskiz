package com.moustafa.taskiz.domain

/**
 * The Arabic plural categories, applied by the app rather than by the resource
 * system.
 *
 * Android picks a plural form from the *device* locale, so on a phone set to
 * English "4 days" would come out as "4 يوم" instead of "4 أيام". The app is
 * Arabic whatever the phone is set to, so the rule belongs here, where it can
 * also be tested.
 *
 * Arabic counts: 0 zero, 1 one, 2 two, 3 to 10 few, 11 to 99 many, 100 and up
 * other (which takes the singular again).
 */
enum class ArabicPlural {
    ZERO,
    ONE,
    TWO,
    FEW,
    MANY,
    OTHER,
}

object ArabicPlurals {

    fun of(count: Int): ArabicPlural = when {
        count == 0 -> ArabicPlural.ZERO
        count == 1 -> ArabicPlural.ONE
        count == 2 -> ArabicPlural.TWO
        count in 3..10 -> ArabicPlural.FEW
        count in 11..99 -> ArabicPlural.MANY
        else -> ArabicPlural.OTHER
    }
}
