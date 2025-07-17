class Account(val id: String) {
    var createdAmount: Long = 0
        private set;
    var burnedAmount: Long = 0
        private set;
    val givenTo: MutableMap<String, Long> = mutableMapOf();
    val ackFrom: MutableMap<String, Long> = mutableMapOf();

    fun balance(): Long {
        val given = givenTo.values.sum();
        val acked = ackFrom.values.sum();
        return createdAmount + acked - (burnedAmount + given);
    }
}

fun initialize(id: String) {

}

fun create(a: Account, amount: Long) {

}

fun burn(a: Account, amount: Long) {

}

fun giveTo(a: Account, id: String) {

}

fun ackFrom(a: Account, b: Account) {

}


