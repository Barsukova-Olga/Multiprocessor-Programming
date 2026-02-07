import java.util.concurrent.atomic.*

/**
 * @author TODO: Last Name, First Name
 */
class TreiberStack<E> : Stack<E> {
    // Initially, the stack is empty.
    private val top = AtomicReference<Node<E>?>(null)

    override fun push(element: E) {
        while(true) {
            val current_top = top.get()
            val value = Node(element, current_top)
            if(top.compareAndSet(current_top, value)) break
        }
        return
    }

    override fun pop(): E? {
        while (true) {
            val current_top = top.get()
            if (current_top == null) {
                return null
            }
            val next_top = current_top.next
            val result = current_top.element
            if (top.compareAndSet(current_top, next_top)) {
                return result;
            }
        }
    }

    private class Node<E>(
        val element: E,
        val next: Node<E>?
    )
}
