import java.util.concurrent.atomic.*

/**
 * @author TODO: Last Name, First Name
 *
 * TODO: Copy the code from `FAABasedQueueSimplified`
 * TODO: and implement the infinite array on a linked list
 * TODO: of fixed-size `Segment`s.
 */
class FAABasedQueue<E> : Queue<E> {
    private val enqIdx = AtomicLong(0)
    private val deqIdx = AtomicLong(0)
    private val head = AtomicReference(Segment(0))
    private val tail = AtomicReference(head.get())

    override fun enqueue(element: E) {
        while (true) {
            val i = enqIdx.getAndIncrement()
            val segmentID = i / SEGMENT_SIZE
            val curSegment = findOrCreateSegment(segmentID)
            val index = i % SEGMENT_SIZE
            if (curSegment.cells.compareAndSet(index.toInt(), null, element)) return
        }
    }

    private fun findOrCreateSegment(id: Long): Segment {
        val curTail = tail.get()
        var curSegmemt = head.get()
        while (true) {
            if (curSegmemt.id == id) {
                return curSegmemt
            }
            var segmemt_next = curSegmemt.next.get()
            if (segmemt_next == null) {
                val segment_new = Segment(curSegmemt.id + 1)
                if (curSegmemt.next.compareAndSet(null, segment_new)) {
                    tail.compareAndSet(curTail, segment_new)
                    segmemt_next = segment_new
                } else {
                    segmemt_next = curSegmemt.next.get()
                }
            }
            curSegmemt = segmemt_next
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

    override fun dequeue(): E? {
        while (true) {
            if (!shouldTryToDequeue()) return null
            val i = deqIdx.getAndIncrement()
            val segmentID = i / SEGMENT_SIZE
            val curSegment = findOrCreateSegment(segmentID)
            val index = i % SEGMENT_SIZE
            val curCell = curSegment.cells.get(index.toInt())

            if (curCell == POISONED) {
                continue
            }
            if (curCell == null) {
                if (curSegment.cells.compareAndSet(index.toInt(), null, POISONED)) continue

                val value = curSegment.cells.get(index.toInt())
                if (value != POISONED && curSegment.cells.compareAndSet(index.toInt(), value, POISONED)) {
                    return value as E
                }
                continue
            }
            if (curSegment.cells.compareAndSet(index.toInt(), curCell, POISONED)) {
                return curCell as E
            }
        }
    }
}

private class Segment(val id: Long) {
    val next = AtomicReference<Segment?>(null)
    val cells = AtomicReferenceArray<Any?>(SEGMENT_SIZE)
}

// DO NOT CHANGE THIS CONSTANT
private const val SEGMENT_SIZE = 2

private val POISONED = Any()
