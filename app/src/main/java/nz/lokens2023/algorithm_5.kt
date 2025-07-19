package nz.lokens2023.algorithm_5

import nz.lokens2023.algorithm_1.Account;
import nz.lokens2023.algorithm_2.balance
import nz.lokens2023.algorithm_3.merge
import nz.lokens2023.algorithm_3.lessOrEqual

class Ledger(
    val idToAccounts: MutableMap<String, Account> = mutableMapOf()
)

fun initialize(): Ledger {
    return Ledger()
}


fun add(l: Ledger, a: Account): Ledger {
    val lNew = copy(l);


    if (!l.idToAccounts.containsKey(a.id) ) {
        lNew.idToAccounts[a.id] = a;
    } else {
        lNew.idToAccounts[a.id] = merge(l.idToAccounts[a.id], a);
    }
    return lNew;
}

fun lessOrEqual(l1: Ledger, l2: Ledger) {
    return doesLedgerContainKeys(l1, l2) && lessOrEqual(l1.idToAccounts.values, l2.idToAccounts.values)
}


fun merge(l1: Ledger, l2: Ledger): Ledger {
    val l3 = initialize();

    val I = l1.idToAccounts.keys.union(l2.idToAccounts.keys)

    for (id in I) {

    }


    return l3
}

fun balances(l: Account): MutableSet {

}

/*
*   Helper functions
*/

fun copy(l: Ledger): Ledger {
    return Ledger(
        idToAccounts = l.idToAccounts.toMutableMap()
    );
}


fun doesLedgerContainKeys(l: Ledger, lPrime: Ledger) : Boolean {
    for (key in l.idToAccounts.keys) {
        if (!lPrime.idToAccounts.containsKey(key)) {
            return false
        }
    }
    return true
}

