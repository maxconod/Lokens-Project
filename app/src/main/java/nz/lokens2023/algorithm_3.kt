// Account: Ordering and Merging
package nz.lokens2023.algorithm_3

import nz.lokens2023.algorithm_1.Account
import nz.lokens2023.algorithm_1.initialize

fun lessOrEqual(a: Account, b: Account) : Boolean {
    var created: Boolean = a.createdAmount <= b.createdAmount
    var burned: Boolean = a.burnedAmount <= b.burnedAmount
    var given: Boolean = doesAccountContainGivenToKeys(a,b) && hasAccountSmallerEqualGivenToAmounts(a,b)
    var acked: Boolean = doesAccountContainAckFromKeys(a,b) && hasAccountSmallerEqualAckFromAmounts(a,b)
    return (a.id == b.id) && created && burned && given && acked
}

fun doesAccountContainGivenToKeys(a: Account, b: Account) : Boolean {
    for (key in a.givenTo.keys) {
        if (!b.givenTo.containsKey(key)) {
            return false
        }
    }
    return true
}

fun doesAccountContainAckFromKeys(a: Account, b: Account) : Boolean {
    for (key in a.ackFrom.keys) {
        if (!b.ackFrom.containsKey(key)) {
            return false
        }
    }
    return true
}

fun hasAccountSmallerEqualGivenToAmounts(a: Account, b: Account) : Boolean {
    for (key in a.givenTo.keys) {
        if (a.givenTo[key]!! > b.givenTo[key]!!) {
            return false
        }
    }
    return true
}

fun hasAccountSmallerEqualAckFromAmounts(a: Account, b: Account) : Boolean {
    for (key in a.ackFrom.keys) {
        if (a.ackFrom[key]!! > b.ackFrom[key]!!) {
            return false
        }
    }
    return true
}

fun merge(a: Account, b: Account) : Account {
    if (a.id != b.id) {
        throw Exception("ERROR: IDs of both states must match.");
    }

    var aPrimePrime = initialize(a.id)
    aPrimePrime.createdAmount = maxOf(a.createdAmount, b.createdAmount)
    aPrimePrime.burnedAmount = maxOf(a.burnedAmount, b.burnedAmount)

    // Receiver ids
    var R = a.givenTo.keys.union(b.givenTo.keys)
    for (id in R) {
        if (a.givenTo.containsKey(id) && b.givenTo.containsKey(id)) {
            aPrimePrime.givenTo[id] = maxOf(a.givenTo[id]!!, b.givenTo[id]!!)
        }
        else if (a.givenTo.containsKey(id)) {
            aPrimePrime.givenTo[id] = a.givenTo[id]!!
        }
        else {
            aPrimePrime.givenTo[id] = b.givenTo[id]!!
        }
    }

    // Sender ids
    var S = a.ackFrom.keys.union(b.ackFrom.keys)
    for (id in S) {
        if (a.ackFrom.containsKey(id) && b.ackFrom.containsKey(id)) {
            aPrimePrime.ackFrom[id] = maxOf(a.ackFrom[id]!!, b.ackFrom[id]!!)
        }
        else if (a.ackFrom.containsKey(id)) {
            aPrimePrime.ackFrom[id] = a.ackFrom[id]!!
        }
        else {
            aPrimePrime.ackFrom[id] = b.ackFrom[id]!!
        }
    }

    return aPrimePrime
}