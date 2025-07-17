package nz.lokens2023.algorithm_4

import nz.lokens2023.algorithm_1.Account
import nz.lokens2023.algorithm_1.initialize

fun greatestLowerBound(a: Account, aNew: Account): Account {
    if (a.id != aNew.id) {
        throw Exception("ERROR: IDs of both states must match.");
    }

    val aNewNew = initialize(a.id);
    aNewNew.createdAmount = minOf(a.createdAmount, aNew.createdAmount);
    aNewNew.burnedAmount = minOf(a.burnedAmount, aNew.burnedAmount);
    val givenToIntersection = a.givenTo.keys.intersect(aNew.givenTo.keys);

    for (id in givenToIntersection) {
        val current = minOf(
            a.givenTo.getOrDefault(id, 0),
            aNew.givenTo.getOrDefault(id, 0)
        );
        aNewNew.givenTo[id] = current;
    }

    val ackFromIntersection = a.ackFrom.keys.intersect(aNew.ackFrom.keys);

    for (id in ackFromIntersection) {
        val current = minOf(
            a.ackFrom.getOrDefault(id, 0),
            aNew.ackFrom.getOrDefault(id, 0)
        );
        aNewNew.ackFrom[id] = current;
    }

    return aNewNew
}