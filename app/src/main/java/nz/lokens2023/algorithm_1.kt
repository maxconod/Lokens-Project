
class Account(val id: String) {
    private var balance: Long = 0;
    private var burned_amount: Long = 0;
    private val givenTo = mutableMapOf<String, Long>();
    private val ackFrom = mutableMapOf<String, Long>();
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


