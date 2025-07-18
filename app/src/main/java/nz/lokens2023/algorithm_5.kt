package nz.lokens2023.algorithm_5

import nz.lokens2023.algorithm_1.Account;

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
        // TO-DO: import from algorithm 3
    }

    return lNew;
}



fun merge(l1: Ledger, l2: Ledger): Ledger {
    val l3 = initialize();

    val I = l1.idToAccounts.keys.union(l2.idToAccounts.keys)

    for (id in I) {

    }


    return l3
}


/*
*   Helper functions
*/

fun copy(l: Ledger): Ledger {
    return Ledger(
        idToAccounts = l.idToAccounts.toMutableMap()
    );
}