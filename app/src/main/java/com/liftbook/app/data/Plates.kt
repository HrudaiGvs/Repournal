package com.liftbook.app.data

/** Standard kg plates, heaviest first. */
val PLATES = listOf(25.0, 20.0, 15.0, 10.0, 5.0, 2.5, 1.25)

/** Equipment loaded with plates on a bar (plate calculator applies). */
fun Exercise.usesBar(): Boolean = equipment == Equipment.BARBELL || equipment == Equipment.EZ_BAR || equipment == Equipment.SMITH

fun defaultBar(ex: Exercise): Double = when (ex.equipment) {
    Equipment.EZ_BAR -> 10.0
    Equipment.BARBELL -> 20.0
    // Smith bars vary by machine; 15 kg is a common middle. The user's pick is remembered per exercise.
    Equipment.SMITH -> 15.0
    else -> 0.0
}

/** Plates per side to make [total] on a [bar]; [remainder] is what couldn't be loaded (total kg, both sides). */
data class PlateLoad(val perSide: List<Double>, val remainder: Double) {
    val loaded get() = perSide.sum() * 2
}

fun plateLoad(total: Double, bar: Double): PlateLoad {
    var side = ((total - bar) / 2).coerceAtLeast(0.0)
    val out = mutableListOf<Double>()
    for (p in PLATES) while (side + 1e-9 >= p) { out += p; side -= p }
    return PlateLoad(out, (side * 2).let { if (it < 1e-6) 0.0 else it })
}

