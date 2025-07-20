package nz.lokens2023.algorithm_5

import nz.lokens2023.algorithm_1.Account
import nz.lokens2023.algorithm_2.balance
import nz.lokens2023.algorithm_3.merge
import nz.lokens2023.algorithm_3.lessOrEqual

class Ledger(
    val idToAccounts: MutableMap<String, Account> = mutableMapOf()
) {
    override fun equals(other: Any?): Boolean {
        if (other == null || other !is Ledger) return false
        if (other.idToAccounts == idToAccounts) {
            return true
        }
        return false
    }

    override fun hashCode(): Int {
        return idToAccounts.hashCode()
    }
}

fun initialize(): Ledger {
    return Ledger()
}

fun add(l: Ledger, a: Account): Ledger {
    val lNew = copy(l)

    if (!l.idToAccounts.containsKey(a.id)) {
        lNew.idToAccounts[a.id] = a
    } else {
        val accountOldA = l.idToAccounts[a.id]

        if (accountOldA != null) {
            lNew.idToAccounts[a.id] = merge(accountOldA, a)
        } else {
            error("The id=${a.id} is present " +
                    "in the ledger but missing a value")
        }
    }
    return lNew
}

fun lessOrEqual(l1: Ledger, l2: Ledger): Boolean {
    if (!l2.idToAccounts.keys.containsAll(
            l1.idToAccounts.keys)) {
        return false
    }

    for (id in l1.idToAccounts.keys) {
        val account1 = l1.idToAccounts[id]
        val account2 = l2.idToAccounts[id]

        if (account1 == null || account2 == null) {
            error("The id=${id} is present " +
                    "in the ledger but missing a value")
        }

        if (!lessOrEqual(account1, account2)) {
            return false
        }
    }
    return true
}

fun mergeLedgers(l1: Ledger, l2: Ledger): Ledger {
    val l3 = initialize()
    val allIDs = l1.idToAccounts.keys.union(l2.idToAccounts.keys)

    for (id in allIDs) {

        val account1 = l1.idToAccounts[id]
        val account2 = l2.idToAccounts[id]

        if (account1 != null && account2 != null) {
            l3.idToAccounts[id] = merge(account1, account2)
        } else if(account1 != null) {
            l3.idToAccounts[id] = account1
        } else if (account2 != null){
            l3.idToAccounts[id] = account2
        } else {
            error("The id=$id is missing from both ledgers")
        }
    }
    return l3
}

fun balances(l: Ledger): Set<Pair<String, Long>> {
    return l.idToAccounts.map { (id, account) ->
        Pair(id, balance(account)) }.toSet()
}

/*
*   Helper functions
*/

fun copy(l: Ledger): Ledger {
    return Ledger(
        idToAccounts = l.idToAccounts.toMutableMap()
    )
}

/*

fun doesLedgerContainKeys(l1: Ledger, l2: Ledger) : Boolean {
    for (key in l1.idToAccounts.keys) {
        if (!l2.idToAccounts.containsKey(key)) {
            return false
        }
    }
    return true
}

*/
