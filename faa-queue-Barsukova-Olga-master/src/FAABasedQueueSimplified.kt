import com.sun.org.apache.xpath.internal.operations.Bool
import java.util.concurrent.atomic.*
import kotlin.math.*

/**
 * @author TODO: Last Name, First Name
 */
class FAABasedQueueSimplified<E> : Queue<E> {
    private val infiniteArray = AtomicReferenceArray<Any?>(1024) // conceptually infinite array
    private val enqIdx = AtomicLong(0)
    private val deqIdx = AtomicLong(0)

    override fun enqueue(element: E) {
        while (true) {
            val i = enqIdx.getAndIncrement()
            if (infiniteArray.compareAndSet(i.toInt(), null, element)) return
        }
    }

    @Suppress("UNCHECKED_CAST")
    override fun dequeue(): E? {
        while (true) {
            if (!shouldTryToDequeue()) return null
            val i = deqIdx.getAndIncrement()
            val a = infiniteArray.get(i.toInt())

            if (a == POISONED) {
                continue
            }
            if (a == null) {
                if (infiniteArray.compareAndSet(i.toInt(), null, POISONED)) continue

                val value = infiniteArray.get(i.toInt())
                if (value != POISONED && infiniteArray.compareAndSet(i.toInt(), value, POISONED)) {
                    return value as E
                }
                continue
            }
            if (infiniteArray.compareAndSet(i.toInt(), a, POISONED)) {
                return a as E
            }
        }
    }

    fun shouldTryToDequeue(): Boolean {
        while (true) {
            val curDeqID = deqIdx.get()
            val curEndId = enqIdx.get()
            if (curDeqID != deqIdx.get()) continue
            return curDeqID < curEndId
        }
    }

    override fun validate() {
        for (i in 0 until min(deqIdx.get().toInt(), enqIdx.get().toInt())) {
            check(infiniteArray[i] == null || infiniteArray[i] == POISONED) {
                "`infiniteArray[$i]` must be `null` or `POISONED` with `deqIdx = ${deqIdx.get()}` at the end of the execution"
            }
        }
        for (i in max(deqIdx.get().toInt(), enqIdx.get().toInt()) until infiniteArray.length()) {
            check(infiniteArray[i] == null || infiniteArray[i] == POISONED) {
                "`infiniteArray[$i]` must be `null` or `POISONED` with `enqIdx = ${enqIdx.get()}` at the end of the execution"
            }
        }
    }
}

// TODO: poison cells with this value.
private val POISONED = Any()
