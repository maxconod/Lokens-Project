package nz.lokens2023.algorithm_1

import kotlin.math.max

import nz.lokens2023.algorithm_2.balance;
import nz.lokens2023.algorithm_2.unackedFrom;

import kotlinx.serialization.Serializable

// Ideally, would check in the backend for this.
val C = setOf("@vlZ1RCuEEa8BDyhS0FikQun4ANFieSNiqZP65t8F00Q=.ed25519")

@Serializable
class Account(
    val id: String,
    var createdAmount: Long = 0,
    var burnedAmount: Long = 0,
    val givenTo: MutableMap<String, Long> = mutableMapOf(),
    val ackFrom: MutableMap<String, Long> = mutableMapOf()
)

fun initialize(id: String): Account {
    return Account(id = id);
}

fun create(a: Account, amount: Long): Account {
    if (a.id in C && amount > 0) {
        var aNew = copy(a);
        aNew.createdAmount += amount;
        return aNew;
    } else {
        return a;
    }
}

fun burn(a: Account, amount: Long): Account {
    if (amount > 0 && balance(a) >= amount) {
        var aNew = copy(a);
        aNew.burnedAmount += amount;
        return aNew;
    }
    else {
        return a;
    }
}

fun giveTo(a: Account, amount: Long, id: String): Account {
    if (amount > 0 && balance(a) >= amount) {
        var aNew = copy(a);
        // The pseudocode for this algorithm specifies using the old state
        // However it is safer to use the new state that was just created
        // Especially to avoid bugs in multithreaded environments or any potential mutation.
        val current = aNew.givenTo.getOrDefault(id, 0)
        aNew.givenTo[id] = current + amount;
        return aNew;
    } else {
        return a;
    }
}

fun ackFrom(a: Account, b: Account): Account {
    if (unackedFrom(a, b) > 0) {
        var aNew = copy(a);
        val current = aNew.ackFrom.getOrDefault(b.id, 0);
        val received = b.givenTo.getOrDefault(a.id, 0);
        aNew.ackFrom[b.id] = maxOf(current, received);
        return aNew;
    } else {
        return a;
    }
}

/*
*   Helper functions
*/

fun copy(a: Account): Account {
    return Account(
        id = a.id,
        createdAmount = a.createdAmount,
        burnedAmount = a.burnedAmount,
        givenTo = a.givenTo.toMutableMap(),
        ackFrom = a.ackFrom.toMutableMap()
    );
}




