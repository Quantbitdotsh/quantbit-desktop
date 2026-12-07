package com.quantbit.desktop.relay

internal class BoundedIdCache(private val maximum: Int) {
    private val ids = mutableSetOf<String>()
    private val order = ArrayDeque<String>()

    @Synchronized
    fun add(id: String): Boolean {
        if (!ids.add(id)) return false
        order.addLast(id)
        while (order.size > maximum) {
            ids.remove(order.removeFirst())
        }
        return true
    }
}
