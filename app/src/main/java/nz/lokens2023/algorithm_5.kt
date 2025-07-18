package nz.lokens2023.algorithm_5

import nz.lokens2023.algorithm_1.Account;
import nz.lokens2023.algorithm_1.copy
import nz.lokens2023.algorithm_3.merge
import nz.lokens2023.algorithm_3.lessOrEqual

class Ledger(
    val idToAccounts: MutableMap<String, Account> = mutableMapOf()
)

fun initialize(): Ledger {
    return Ledger()
}

fun add(l: Ledger, a: Account) {
    var lPrime = copy(l)
    if (!l.idToAccounts.containsKey(a.id)) {
        lPrime[a.id] = a
    }
    else {
        lPrime[a.id] = merge(l[a.id], a)
    }
    return lPrime
}

fun lessOrEqual(l: Ledger, lPrime: Ledger) {
    return doesLedgerContainKeys(l, lPrime) && lessOrEqual(l.idToAccounts.values, lPrime.idToAccounts.values)
}

fun doesLedgerContainKeys(l: Ledger, lPrime: Ledger) : Boolean {
    for (key in l.idToAccounts.keys) {
        if (!lPrime.idToAccounts.containsKey(key)) {
            return false
        }
    }
    return true
}
