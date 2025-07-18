package nz.lokens2023.algorithm_5

import nz.lokens2023.algorithm_1.Account;

class Ledger(
    val idToAccounts: MutableMap<String, Account> = mutableMapOf()
)

fun initialize(): Ledger {
    return Ledger()
}