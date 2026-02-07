import Result
import java.util.concurrent.*
import java.util.concurrent.atomic.*

/**
 * @author TODO: Last Name, First Name
 */
class FlatCombiningQueue<E> : Queue<E> {
    private val queue = ArrayDeque<E>() // sequential queue
    private val combinerLock = AtomicBoolean(false) // unlocked initially
    private val tasksForCombiner = AtomicReferenceArray<Any?>(TASKS_FOR_COMBINER_SIZE)

    fun tryLock(): Boolean {
        return combinerLock.compareAndSet(false, true)
    }

    fun unlock() {
        combinerLock.set(false)
    }

    fun completeTasksForCombiner() {
        for (i in 0 until tasksForCombiner.length()) {
            val task = tasksForCombiner[i]
            if (task == Dequeue) {
                tasksForCombiner[i] = Result(queue.removeFirstOrNull())
            } else if (task != null && task !is Result<*>) {
                queue.addLast(task as E)
                tasksForCombiner[i] = Result(Unit)
            }
        }
    }

    fun addEnqueueTasksForCombiner(element: E): Int {
        while (true) {
            for (i in 0 until tasksForCombiner.length()) {
                if (tasksForCombiner.compareAndSet(i, null, element)) {
                    return i
                }
            }
        }
    }

    fun addDequeueTasksForCombiner(): Int {
        while (true) {
            for (i in 0 until tasksForCombiner.length()) {
                if (tasksForCombiner.compareAndSet(i, null, Dequeue)) {
                    return i
                }
            }
        }
    }

    fun waitResult(index: Int): Any? {
        while (true) {
            if (tasksForCombiner[index] is Result<*>) {
                val element = tasksForCombiner[index] as Result<*>
                tasksForCombiner.set(index, null)
                return element.value

            } else {
                if (tryLock()) {
                    completeTasksForCombiner()
                    val element = tasksForCombiner[index]
                    if (element is Result<*>) {
                        tasksForCombiner.set(index, null)
                        unlock()
                        return element.value
                    }
                    unlock()
                }
            }
        }
    }


    override fun enqueue(element: E) {
        while (true) {
            if (tryLock()) {
                queue.addLast(element)
                completeTasksForCombiner()
                unlock()
                return
            } else {
                val index = addEnqueueTasksForCombiner(element)
                waitResult(index)
                return
            }

            // TODO: Make this code thread-safe using the flat-combining technique.
            // TODO: 1.  Try to become a combiner by
            // TODO:     changing `combinerLock` from `false` (unlocked) to `true` (locked).
            // TODO: 2a. On success, apply this operation and help others by traversing
            // TODO:     `tasksForCombiner`, performing the announced operations, and
            // TODO:      updating the corresponding cells to `Result`.
            // TODO: 2b. If the lock is already acquired, announce this operation in
            // TODO:     `tasksForCombiner` by replacing a random cell state from
            // TODO:      `null` with the element. Wait until either the cell state
            // TODO:      updates to `Result` (do not forget to clean it in this case),
            // TODO:      or `combinerLock` becomes available to acquire.

        }
    }

    override fun dequeue(): E? {
        while (true) {
            if (tryLock()) {
                val element = queue.removeFirstOrNull()
                completeTasksForCombiner()
                unlock()
                return element
            } else {
                val index = addDequeueTasksForCombiner()
                return waitResult(index) as E?
            }
            // TODO: Make this code thread-safe using the flat-combining technique.
            // TODO: 1.  Try to become a combiner by
            // TODO:     changing `combinerLock` from `false` (unlocked) to `true` (locked).
            // TODO: 2a. On success, apply this operation and help others by traversing
            // TODO:     `tasksForCombiner`, performing the announced operations, and
            // TODO:      updating the corresponding cells to `Result`.
            // TODO: 2b. If the lock is already acquired, announce this operation in
            // TODO:     `tasksForCombiner` by replacing a random cell state from
            // TODO:      `null` with `Dequeue`. Wait until either the cell state
            // TODO:      updates to `Result` (do not forget to clean it in this case),
            // TODO:      or `combinerLock` becomes available to acquire.

        }
    }

    private fun randomCellIndex(): Int =
        ThreadLocalRandom.current().nextInt(tasksForCombiner.length())
}

private const val TASKS_FOR_COMBINER_SIZE = 3 // Do not change this constant!

// TODO: Put this token in `tasksForCombiner` for dequeue().
// TODO: enqueue()-s should put the inserting element.
private object Dequeue

// TODO: Put the result wrapped with `Result` when the operation in `tasksForCombiner` is processed.
private class Result<V>(
    val value: V
)
