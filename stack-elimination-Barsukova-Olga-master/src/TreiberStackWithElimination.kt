import java.util.concurrent.atomic.*

/**
 * @author TODO: Last Name, First Name
 */
open class TreiberStackWithElimination<E> : Stack<E> {
    private val stack = TreiberStack<E>()

    // TODO: Try to optimize concurrent push and pop operations,
    // TODO: synchronizing them in an `rendezvousSlots` cell.
    private val rendezvousSlots = AtomicReferenceArray<Any?>(ELIMINATION_ARRAY_SIZE)

    override fun push(element: E) {
        if (tryPushWithElimination(element)) return
        stack.push(element)
    }

    protected open fun tryPushWithElimination(element: E): Boolean {
        //TODO("Implement me!")
        val randomID = (0..(ELIMINATION_ARRAY_SIZE - 1)).random()

        if (rendezvousSlots.compareAndSet(randomID, CELL_STATE_EMPTY, element)) {
            var count = ELIMINATION_WAIT_CYCLES
            while (count > 0) {
                count--

                Thread.yield()

                val value = rendezvousSlots.get(randomID)
                if (value == CELL_STATE_RETRIEVED) {
                    rendezvousSlots.set(randomID, CELL_STATE_EMPTY)
                    return true
                }

               else if (value == CELL_STATE_EMPTY) {
                    rendezvousSlots.set(randomID, CELL_STATE_EMPTY)
                    return true
                }

            }
            if(rendezvousSlots.compareAndSet(randomID, element, CELL_STATE_EMPTY)){
                return false
            } else {
            rendezvousSlots.set(randomID, CELL_STATE_EMPTY)
            return true}
        } else {
            return false
        }
        // TODO: Choose a random cell in `rendezvousSlots`
        // TODO: and try to install the element there.
        // TODO: Wait `ELIMINATION_WAIT_CYCLES` loop cycles
        // TODO: in hope that a concurrent `pop()` grabs the
        // TODO: element. If so, clean the cell and finish,
        // TODO: returning `true`. Otherwise, move the cell
        // TODO: to the empty state and return `false`.
    }

    override fun pop(): E? = tryPopWithElimination() ?: stack.pop()

    private fun tryPopWithElimination(): E? {
        //TODO("Implement me!")

        val randomID = (0..(ELIMINATION_ARRAY_SIZE - 1)).random()
        val value = rendezvousSlots.get(randomID)

        if ((value == CELL_STATE_EMPTY) || (value == CELL_STATE_RETRIEVED)) {
            return null
        }

        if (rendezvousSlots.compareAndSet(randomID, value, CELL_STATE_RETRIEVED)) {
            return value as E?
        }
        return null


        // TODO: Choose a random cell in `rendezvousSlots`
        // TODO: and try to retrieve an element from there.
        // TODO: On success, return the element.
        // TODO: Otherwise, if the cell is empty, return `null`.
    }

    companion object {
        private const val ELIMINATION_ARRAY_SIZE = 3 // Do not change!
        private const val ELIMINATION_WAIT_CYCLES = 1 // Do not change!

        // Initially, all cells are in EMPTY state.
        private val CELL_STATE_EMPTY = null

        // `tryPopElimination()` moves the cell state
        // to `RETRIEVED` if the cell contains an element.
        private val CELL_STATE_RETRIEVED = Any()
    }
}
