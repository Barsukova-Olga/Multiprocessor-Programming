import java.util.concurrent.atomic.*
import kotlin.math.E

/**
 * Implementation of the Michael-Scott queue algorithm.
 *
 * @author :TODO: LastName FirstName
 */
class MichaelScottQueue<E> {
    private val head: AtomicReference<Node<E>>
    private val tail: AtomicReference<Node<E>>

    init {
        val dummy = Node<E>(null)
        head = AtomicReference(dummy)
        tail = AtomicReference(dummy)
    }

    fun enqueue(element: E) {
        val value = Node(element)
        while(true) {
            val current_tail = tail.get()
            val next  = current_tail.next.get()
            if (tail.get() == current_tail){
                if(next == null){
                    if (current_tail.next.compareAndSet(null, value)) {
                        tail.compareAndSet(current_tail, value)
                        return
                        }
                } else{
                    tail.compareAndSet(current_tail, next)
                }
            }
        }
    }

    fun dequeue(): E? {
        while (true) {
            val current_head = head.get()
            val current_tail = tail.get()
            val next = current_head.next.get()

            if (current_head == head.get()) {
                if (current_tail == current_head) {
                    if(null == next) {
                        return null;
                    } else {
                        tail.compareAndSet(current_tail, next)
                    }

                } else {
                    val value = next?.element
                    if(head.compareAndSet(current_head, next)){
                        next?.element = null
                        return value
                    }
                }
            }
        }
    }

    // FOR TEST PURPOSE, DO NOT CHANGE IT.
    fun validate() {
        check(tail.get().next.get() == null) {
            "At the end of the execution, `tail.next` must be `null`"
        }
        check(head.get().element == null) {
            "At the end of the execution, the dummy node shouldn't store an element"
        }
    }

    private class Node<E>(
        var element: E?
    ) {
        val next = AtomicReference<Node<E>?>(null)
    }
}
