import java.util.concurrent.atomic.*

class Solution(val env: Environment) : Lock<Solution.Node> {
    private val tail = AtomicReference<Node?>(null)

    override fun lock(): Node {
        val my = Node() // сделали узел
        val nodeMy = tail.getAndSet(my)
        if (nodeMy == null) {
            return my;
        }
        nodeMy.next.set(my)
        while (my.lockFlag.get()) {
            env.park()
        }
        return my // вернули узел
    }

    override fun unlock(node: Node) {
        if (node.next.get() == null) {
            if (tail.compareAndSet(node, null)) {
                return
            }
            while (node.next.get() == null) {
                continue
            }
        }
        var nextNode = node.next.get()
        if (nextNode == null) {
            while (nextNode == null) {
                nextNode = node.next.get()
            }
        }
        val next = nextNode
        next.lockFlag.set(false)
        env.unpark(next.thread)
    }

    class Node {
        val thread = Thread.currentThread() // запоминаем поток, которые создал узел
        val lockFlag = AtomicReference(true)
        val next: AtomicReference<Node?> = AtomicReference(null)
    }
}