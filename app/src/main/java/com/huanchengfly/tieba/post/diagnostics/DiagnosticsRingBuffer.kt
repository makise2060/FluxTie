package com.huanchengfly.tieba.post.diagnostics

internal class DiagnosticsRingBuffer<T>(initialCapacity: Int) {
    init {
        require(initialCapacity > 0) { "capacity must be positive" }
    }

    private var items = arrayOfNulls<Any?>(initialCapacity)
    private var start = 0
    private var count = 0

    var dropped: Long = 0L
        private set

    val capacity: Int
        get() = items.size

    val size: Int
        get() = count

    fun add(item: T) {
        if (count < items.size) {
            items[(start + count) % items.size] = item
            count += 1
        } else {
            items[start] = item
            start = (start + 1) % items.size
            dropped += 1L
        }
    }

    fun snapshot(): List<T> {
        if (count == 0) return emptyList()
        return List(count) { index ->
            @Suppress("UNCHECKED_CAST")
            items[(start + index) % items.size] as T
        }
    }

    fun resize(newCapacity: Int) {
        require(newCapacity > 0) { "capacity must be positive" }
        if (newCapacity == items.size) return
        val current = snapshot()
        val keep = if (current.size <= newCapacity) current else current.takeLast(newCapacity)
        if (current.size > newCapacity) {
            dropped += (current.size - newCapacity).toLong()
        }
        items = arrayOfNulls(newCapacity)
        start = 0
        count = keep.size
        keep.forEachIndexed { index, item ->
            items[index] = item
        }
    }

    fun clear() {
        items.fill(null)
        start = 0
        count = 0
        dropped = 0L
    }
}
