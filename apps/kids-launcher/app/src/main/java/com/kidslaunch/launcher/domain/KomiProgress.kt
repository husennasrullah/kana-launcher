package com.kidslaunch.launcher.domain

// The first board establishes a baseline. Replayed boards never lower it.
internal fun newKomiStars(previous: Int?, total: Int): Int =
    if (previous == null) 0 else (total - previous).coerceAtLeast(0)
