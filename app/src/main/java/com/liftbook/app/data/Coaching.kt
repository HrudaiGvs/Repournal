package com.liftbook.app.data

import kotlin.math.roundToInt
import kotlin.math.sqrt

// ───────────────────────────── common mistakes ─────────────────────────────

private val BENCH = listOf(
    "Bouncing the bar off the chest instead of touching lightly and pausing.",
    "Letting the shoulder blades come off the bench — keep them pinned back and down.",
    "Flaring the elbows straight out to 90°, which loads the shoulder joint.",
    "Lifting the hips off the bench to finish a rep.",
)
private val FLY = listOf(
    "Bending and straightening the elbows so it turns into a press.",
    "Going too heavy and losing the stretch at the bottom.",
    "Dropping the hands below shoulder level and straining the front of the shoulder.",
)
private val PUSH_UP = listOf(
    "Hips sagging or piking — the body should stay one straight line.",
    "Doing half reps; lower until the chest is just off the floor.",
    "Elbows flared straight out to the sides.",
)
private val DIP = listOf(
    "Dropping too deep and pushing the shoulders forward into a painful position.",
    "Shrugging the shoulders up toward the ears.",
    "Swinging the legs to get the body up.",
)
private val OHP = listOf(
    "Arching the lower back to push the weight up.",
    "Pressing the weight forward instead of straight up over the shoulders.",
    "Stopping short of full lockout overhead.",
)
private val RAISE = listOf(
    "Swinging the weight up with momentum from the body.",
    "Shrugging the traps so the shoulders rise toward the ears.",
    "Lifting too heavy — the side and rear delts respond to strict, light work.",
)
private val REAR = listOf(
    "Squeezing the shoulder blades too hard so the back does the work instead of the rear delts.",
    "Bending the elbows more as the set goes on, turning it into a row.",
    "Using momentum instead of a controlled arc.",
)
private val SHRUG = listOf(
    "Rolling the shoulders in circles — move straight up and down.",
    "Bending the elbows and turning it into an upright row.",
    "No pause at the top, so the traps never fully contract.",
)
private val VERTICAL_PULL = listOf(
    "Pulling with the arms only — start by pulling the shoulder blades down.",
    "Leaning far back and swinging the body to move the weight.",
    "Not returning to a full stretch at the top of each rep.",
)
private val ROW = listOf(
    "Rounding the lower back while bent over.",
    "Yanking the weight with the hips or torso instead of the back.",
    "Pulling to the chest with the elbows flared instead of driving them toward the hips.",
)
private val SEATED_ROW = listOf(
    "Rocking the torso back and forth to move the weight.",
    "Shrugging at the end of the pull instead of squeezing the shoulder blades together.",
    "Letting the weight snap forward instead of controlling the stretch.",
)
private val STRAIGHT_ARM = listOf(
    "Bending the elbows so it becomes a pushdown.",
    "Hinging and un-hinging the hips to move the bar.",
    "Rushing the return instead of controlling the stretch overhead.",
)
private val DEADLIFT = listOf(
    "Rounding the lower back off the floor.",
    "Letting the bar drift away from the legs.",
    "Jerking the bar off the floor instead of taking the slack out first.",
    "Leaning back or hyperextending at the top.",
)
private val HINGE = listOf(
    "Bending the knees too much so it turns into a squat.",
    "Rounding the back to reach lower than your hamstrings allow.",
    "Letting the weight drift away from the legs.",
)
private val BACK_EXT = listOf(
    "Hyperextending at the top — stop when the body is in a straight line.",
    "Swinging up with momentum instead of a controlled raise.",
    "Rounding the upper back on the way down.",
)
private val SQUAT = listOf(
    "Knees caving inward on the way up.",
    "Heels lifting off the floor.",
    "Cutting depth short — aim for hips at least level with the knees.",
    "Letting the chest drop so the squat turns into a good morning.",
)
private val LEG_PRESS = listOf(
    "Lowering so deep the lower back peels off the pad.",
    "Locking the knees out hard at the top.",
    "Placing the feet too low so the heels lift.",
)
private val LUNGE = listOf(
    "Front knee caving inward.",
    "Pushing off the back leg instead of driving through the front heel.",
    "Taking too short a step so the front knee shoots far past the toes.",
)
private val LEG_EXT = listOf(
    "Swinging the weight up and dropping it back down.",
    "Seat set wrong so the knee isn't lined up with the machine's pivot.",
    "Lifting the hips off the seat at the top.",
)
private val LEG_CURL = listOf(
    "Lifting the hips off the pad to finish the rep.",
    "Rushing the lowering phase — the slow return builds the hamstrings.",
    "Partial reps that never reach a full stretch.",
)
private val NORDIC = listOf(
    "Bending at the hips instead of keeping a straight line from knees to head.",
    "Dropping fast instead of fighting the descent.",
    "Skipping the hands — use them to catch yourself and push back up.",
)
private val HIP_THRUST = listOf(
    "Arching the lower back at the top instead of squeezing the glutes.",
    "Feet too far out so the hamstrings take over.",
    "Not reaching full hip extension at the top.",
)
private val GLUTE_ISO = listOf(
    "Arching the lower back to move the leg further.",
    "Using momentum instead of a controlled squeeze.",
    "Rotating the hips open during the movement.",
)
private val CALF = listOf(
    "Bouncing at the bottom instead of pausing in the stretch.",
    "Short range — go all the way down and all the way up.",
    "Bending the knees to help the weight up on standing raises.",
)
private val CURL = listOf(
    "Swinging the body to get the weight up.",
    "Elbows drifting forward so the front delts help.",
    "Dropping the weight instead of lowering it under control.",
)
private val PREACHER = listOf(
    "Bouncing out of the bottom with straight, locked elbows.",
    "Lifting the elbows or shoulders off the pad.",
    "Not lowering all the way — the stretched position matters.",
)
private val PUSHDOWN = listOf(
    "Elbows drifting forward and back so the shoulders help.",
    "Leaning over the bar and using bodyweight to push it down.",
    "Stopping short of full lockout.",
)
private val OVERHEAD_EXT = listOf(
    "Elbows flaring wide to the sides.",
    "Arching the lower back as the weight goes overhead.",
    "Moving the upper arms instead of just the forearms.",
)
private val SKULL = listOf(
    "Letting the elbows flare out.",
    "Upper arms moving, turning it into a pullover.",
    "Going too heavy and losing control near the head.",
)
private val WRIST = listOf(
    "Moving the forearms off the support.",
    "Using too much weight and only moving a few centimetres.",
    "Rushing the reps instead of a full curl.",
)
private val CARRY = listOf(
    "Letting the shoulders round forward.",
    "Leaning or twisting toward the weight.",
    "Taking long, unstable strides.",
)
private val HANG = listOf(
    "Letting the shoulders shrug up passively into the ears.",
    "Swinging the body.",
    "Gripping with the thumbs off the bar.",
)
private val PLANK = listOf(
    "Hips sagging toward the floor.",
    "Hips piked high to make it easier.",
    "Holding the breath instead of breathing steadily.",
)
private val CRUNCH = listOf(
    "Pulling on the neck with the hands.",
    "Using momentum instead of curling the spine.",
    "Coming all the way up so the hip flexors take over.",
)
private val LEG_RAISE = listOf(
    "Swinging the legs with momentum.",
    "Only lifting the legs without curling the pelvis.",
    "Arching the lower back on the way down.",
)
private val ROTATION = listOf(
    "Moving only the arms instead of rotating through the trunk.",
    "Rounding the lower back.",
    "Going too fast to control the movement.",
)
private val AB_WHEEL = listOf(
    "Letting the lower back sag at the far point.",
    "Rolling out further than you can control.",
    "Bending at the hips on the way back instead of pulling with the abs.",
)
private val SWING = listOf(
    "Squatting the weight up instead of hinging.",
    "Lifting with the arms instead of snapping the hips.",
    "Leaning back at the top.",
)
private val JUMP = listOf(
    "Landing stiff-legged instead of absorbing through the hips and knees.",
    "Knees caving in on the landing.",
    "Rushing reps without resetting your position.",
)

/** Common mistakes for an exercise. */
fun mistakesFor(ex: Exercise): List<String> = when (ex.id) {
    "bench_press", "incline_bench_press", "decline_bench_press", "db_bench_press", "incline_db_press", "smith_bench_press",
    "close_grip_bench", "db_floor_press", "machine_chest_press", "incline_machine_press", "landmine_press", "jm_press" -> BENCH
    "db_fly", "incline_db_fly", "cable_crossover", "low_cable_fly", "pec_deck", "dumbbell_pullover" -> FLY
    "push_up", "decline_push_up", "diamond_push_up", "pike_push_up", "mountain_climber" -> PUSH_UP
    "chest_dip", "triceps_dip", "bench_dip", "machine_triceps_dip" -> DIP
    "overhead_press", "db_shoulder_press", "arnold_press", "machine_shoulder_press", "smith_shoulder_press", "push_press" -> OHP
    "lateral_raise", "cable_lateral_raise", "machine_lateral_raise", "front_raise", "cable_front_raise", "upright_row" -> RAISE
    "rear_delt_fly", "reverse_pec_deck", "cable_rear_delt_fly", "face_pull", "band_pull_apart" -> REAR
    "shrug", "barbell_shrug" -> SHRUG
    "pull_up", "chin_up", "neutral_grip_pull_up", "lat_pulldown", "close_grip_pulldown" -> VERTICAL_PULL
    "barbell_row", "pendlay_row", "t_bar_row", "db_row", "meadows_row", "inverted_row" -> ROW
    "seated_cable_row", "chest_supported_row", "iso_lateral_row", "single_arm_cable_row" -> SEATED_ROW
    "straight_arm_pulldown" -> STRAIGHT_ARM
    "deadlift", "sumo_deadlift", "rack_pull" -> DEADLIFT
    "romanian_deadlift", "stiff_leg_deadlift", "db_romanian_deadlift", "good_morning", "single_leg_rdl", "cable_pull_through" -> HINGE
    "back_extension", "reverse_hyper", "superman_hold" -> BACK_EXT
    "back_squat", "front_squat", "goblet_squat", "smith_squat", "hack_squat", "pendulum_squat", "sissy_squat", "wall_sit" -> SQUAT
    "leg_press", "leg_press_calf" -> LEG_PRESS
    "walking_lunge", "reverse_lunge", "bulgarian_split_squat", "step_up", "lateral_lunge", "cossack_squat" -> LUNGE
    "leg_extension" -> LEG_EXT
    "lying_leg_curl", "seated_leg_curl", "standing_leg_curl", "ball_leg_curl" -> LEG_CURL
    "nordic_curl", "glute_ham_raise" -> NORDIC
    "hip_thrust", "hip_thrust_machine", "single_leg_hip_thrust", "glute_bridge", "frog_pump" -> HIP_THRUST
    "cable_kickback", "hip_abduction", "hip_adduction", "banded_lateral_walk" -> GLUTE_ISO
    "standing_calf_raise", "seated_calf_raise", "smith_calf_raise", "single_leg_calf_raise", "donkey_calf_raise" -> CALF
    "barbell_curl", "db_curl", "hammer_curl", "ez_bar_curl", "cable_curl", "rope_hammer_curl", "bayesian_curl", "drag_curl",
    "zottman_curl", "incline_db_curl", "reverse_curl" -> CURL
    "preacher_curl", "machine_preacher_curl", "concentration_curl", "spider_curl" -> PREACHER
    "rope_pushdown", "straight_bar_pushdown", "reverse_grip_pushdown", "db_kickback" -> PUSHDOWN
    "overhead_triceps_ext", "overhead_cable_ext" -> OVERHEAD_EXT
    "skull_crusher" -> SKULL
    "wrist_curl", "reverse_wrist_curl", "behind_back_wrist_curl" -> WRIST
    "farmers_carry", "suitcase_carry" -> CARRY
    "dead_hang" -> HANG
    "plank", "side_plank", "hollow_hold" -> PLANK
    "crunch", "cable_crunch", "decline_sit_up", "bicycle_crunch", "dead_bug" -> CRUNCH
    "hanging_leg_raise", "hanging_knee_raise", "captains_chair_raise", "lying_leg_raise" -> LEG_RAISE
    "russian_twist", "cable_woodchopper", "pallof_press", "db_side_bend" -> ROTATION
    "ab_wheel" -> AB_WHEEL
    "kb_swing" -> SWING
    "jump_squat" -> JUMP
    else -> emptyList()
}

// ───────────────────────────── alternatives ─────────────────────────────

data class Alternative(val exercise: Exercise, val matchPct: Int)

/**
 * Exercises that train the same muscles in a similar proportion (cosine similarity of the
 * muscle-percentage vectors), preferring the same primary muscle. Best matches first.
 */
fun alternativesFor(ex: Exercise, limit: Int = 4): List<Alternative> {
    fun vec(e: Exercise) = e.muscles.toMap()
    val a = vec(ex)
    val na = sqrt(a.values.sumOf { it * it }.toDouble())
    return ExerciseLibrary.all.asSequence()
        .filter { it.id != ex.id }
        .map { other ->
            val b = vec(other)
            val dot = a.entries.sumOf { (m, v) -> v * (b[m] ?: 0) }.toDouble()
            val nb = sqrt(b.values.sumOf { it * it }.toDouble())
            var sim = if (na == 0.0 || nb == 0.0) 0.0 else dot / (na * nb)
            if (other.primaryMuscle != ex.primaryMuscle) sim *= 0.85
            Alternative(other, (sim * 100).roundToInt())
        }
        .filter { it.matchPct >= 60 }
        .sortedWith(compareByDescending<Alternative> { it.matchPct }.thenBy { it.exercise.equipment == ex.equipment })
        .take(limit)
        .toList()
}

/** Exercises that work [muscle], strongest first, with that muscle's share of the work. */
fun exercisesFor(muscle: Muscle): List<Pair<Exercise, Int>> =
    ExerciseLibrary.all.mapNotNull { e -> e.muscles.firstOrNull { it.first == muscle }?.let { e to it.second } }
        .sortedByDescending { it.second }
