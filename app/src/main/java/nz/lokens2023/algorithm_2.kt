package nz.lokens2023.algorithm_2

// Account: Query Operations

import nz.lokens2023.algorithm_1.Account

fun balance(a: Account) : Long {
    var debits: Long = a.createdAmount + a.ackFrom.values.sum()
    var credits: Long = a.burnedAmount + a.givenTo.values.sum()
    return debits - credits
}

fun unackedFrom(a: Account, b: Account) : Long {
    if (b.givenTo.containsKey(a.id) && a.ackFrom.containsKey(b.id)) {
        return b.givenTo[a.id]!! - a.ackFrom[b.id]!!
    }
    else if (b.givenTo.containsKey(a.id)) {
        return b.givenTo[a.id]!!
    }
    else {
        return 0L
    }
}