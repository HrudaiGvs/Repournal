package com.liftbook.app.data

import com.liftbook.app.data.Equipment.BARBELL
import com.liftbook.app.data.Equipment.BODYWEIGHT
import com.liftbook.app.data.Equipment.CABLE
import com.liftbook.app.data.Equipment.DUMBBELL
import com.liftbook.app.data.Equipment.EZ_BAR
import com.liftbook.app.data.Equipment.KETTLEBELL
import com.liftbook.app.data.Equipment.MACHINE
import com.liftbook.app.data.Muscle.ABS
import com.liftbook.app.data.Muscle.ADDUCTORS
import com.liftbook.app.data.Muscle.BICEPS
import com.liftbook.app.data.Muscle.CALVES
import com.liftbook.app.data.Muscle.FOREARMS
import com.liftbook.app.data.Muscle.FRONT_DELTS
import com.liftbook.app.data.Muscle.GLUTES
import com.liftbook.app.data.Muscle.HAMSTRINGS
import com.liftbook.app.data.Muscle.LATS
import com.liftbook.app.data.Muscle.LOWER_BACK
import com.liftbook.app.data.Muscle.OBLIQUES
import com.liftbook.app.data.Muscle.QUADS
import com.liftbook.app.data.Muscle.REAR_DELTS
import com.liftbook.app.data.Muscle.SIDE_DELTS
import com.liftbook.app.data.Muscle.TRAPS
import com.liftbook.app.data.Muscle.TRICEPS
import com.liftbook.app.data.Muscle.UPPER_BACK
import com.liftbook.app.data.TrackType.BODYWEIGHT_REPS
import com.liftbook.app.data.TrackType.TIME
import com.liftbook.app.data.Muscle.CHEST as M_CHEST

private typealias Cat = Category

internal fun ex(
    id: String,
    name: String,
    category: Category,
    equipment: Equipment,
    muscles: List<Pair<Muscle, Int>>,
    steps: List<String>,
    tips: List<String> = emptyList(),
    type: TrackType = TrackType.WEIGHT_REPS,
) = Exercise(id, name, category, equipment, muscles, steps, tips, type)

/**
 * Built-in exercise library. Muscle percentages are approximate relative contributions
 * (from EMG literature and common coaching consensus), meant as a guide, not lab data.
 */
object ExerciseLibrary {

    val all: List<Exercise> = BASE + EXTRA_EXERCISES

    private val BASE: List<Exercise> get() = listOf(
        // ───────────── CHEST ─────────────
        ex("bench_press", "Barbell Bench Press", Cat.CHEST, BARBELL,
            listOf(M_CHEST to 65, TRICEPS to 20, FRONT_DELTS to 15),
            listOf(
                "Lie on the bench with eyes under the bar, feet planted flat.",
                "Grip slightly wider than shoulder width; squeeze shoulder blades together and down.",
                "Unrack, lower the bar under control to mid-chest with elbows ~45–70° from the torso.",
                "Press up and slightly back until arms are locked out over the shoulders.",
            ),
            listOf("Keep a slight arch and glutes on the bench.", "Touch the chest lightly — no bouncing.")),
        ex("incline_bench_press", "Incline Barbell Press", Cat.CHEST, BARBELL,
            listOf(M_CHEST to 55, FRONT_DELTS to 25, TRICEPS to 20),
            listOf(
                "Set the bench to 30–45°.",
                "Grip just outside shoulder width, shoulder blades pinned back.",
                "Lower the bar to the upper chest just below the collarbones.",
                "Press up in a straight line over the shoulders.",
            ),
            listOf("Steeper than 45° shifts work to the shoulders.")),
        ex("decline_bench_press", "Decline Bench Press", Cat.CHEST, BARBELL,
            listOf(M_CHEST to 70, TRICEPS to 20, FRONT_DELTS to 10),
            listOf(
                "Secure legs under the pads on a 15–30° decline.",
                "Unrack with straight arms over the lower chest.",
                "Lower to the lower chest, elbows tucked slightly.",
                "Press back up to lockout.",
            ),
            listOf("Use a spotter — re-racking from a decline is awkward.")),
        ex("db_bench_press", "Dumbbell Bench Press", Cat.CHEST, DUMBBELL,
            listOf(M_CHEST to 65, TRICEPS to 20, FRONT_DELTS to 15),
            listOf(
                "Sit with dumbbells on your thighs, lie back and kick them up to chest level.",
                "Press the dumbbells up until arms are straight, palms facing forward.",
                "Lower slowly until the dumbbells are beside the chest with a deep stretch.",
                "Press up and slightly together.",
            ),
            listOf("Allows a deeper stretch than the barbell.", "Keep wrists stacked over elbows.")),
        ex("incline_db_press", "Incline Dumbbell Press", Cat.CHEST, DUMBBELL,
            listOf(M_CHEST to 55, FRONT_DELTS to 28, TRICEPS to 17),
            listOf(
                "Set the bench to 30–45° and kick the dumbbells up.",
                "Start with arms extended above the upper chest.",
                "Lower under control to the sides of the upper chest.",
                "Press up, bringing the dumbbells slightly together.",
            ),
            listOf("Keep shoulder blades retracted throughout.")),
        ex("db_fly", "Dumbbell Fly", Cat.CHEST, DUMBBELL,
            listOf(M_CHEST to 80, FRONT_DELTS to 15, BICEPS to 5),
            listOf(
                "Lie flat holding dumbbells above the chest, palms facing each other.",
                "With a soft bend in the elbows, open the arms wide in an arc.",
                "Stop when you feel a deep stretch at chest level.",
                "Squeeze the chest to bring the weights back together.",
            ),
            listOf("Keep the elbow angle fixed — it's a hug, not a press.", "Use lighter weight than you think.")),
        ex("cable_crossover", "Cable Fly", Cat.CHEST, CABLE,
            listOf(M_CHEST to 80, FRONT_DELTS to 15, BICEPS to 5),
            listOf(
                "Set pulleys high, grab a handle in each hand and step forward into a split stance.",
                "Lean slightly forward with a soft bend in the elbows.",
                "Sweep the hands down and together in front of the hips.",
                "Squeeze, then return slowly to the stretch.",
            ),
            listOf("Low pulleys sweeping upward target the upper chest.")),
        ex("pec_deck", "Pec Deck / Machine Fly", Cat.CHEST, MACHINE,
            listOf(M_CHEST to 85, FRONT_DELTS to 15),
            listOf(
                "Adjust the seat so the handles are at chest height.",
                "Sit tall, back against the pad, grip the handles.",
                "Bring the handles together in a wide arc.",
                "Pause and squeeze, then return slowly.",
            ),
            listOf("Don't let the weights slam at the back.")),
        ex("machine_chest_press", "Machine Chest Press", Cat.CHEST, MACHINE,
            listOf(M_CHEST to 65, TRICEPS to 20, FRONT_DELTS to 15),
            listOf(
                "Adjust the seat so handles line up with mid-chest.",
                "Plant feet, back flat on the pad, shoulder blades back.",
                "Press the handles forward to near lockout.",
                "Return slowly until you feel a stretch in the chest.",
            )),
        ex("push_up", "Push-Up", Cat.CHEST, BODYWEIGHT,
            listOf(M_CHEST to 55, TRICEPS to 20, FRONT_DELTS to 15, ABS to 10),
            listOf(
                "Hands slightly wider than shoulders, body in a straight line from head to heels.",
                "Brace your core and squeeze the glutes.",
                "Lower until the chest is just above the floor, elbows ~45°.",
                "Push the floor away to return to the top.",
            ),
            listOf("Hips shouldn't sag or pike.", "Elevate hands to make it easier, feet to make it harder."),
            type = BODYWEIGHT_REPS),
        ex("chest_dip", "Chest Dip", Cat.CHEST, BODYWEIGHT,
            listOf(M_CHEST to 50, TRICEPS to 35, FRONT_DELTS to 15),
            listOf(
                "Support yourself on parallel bars with straight arms.",
                "Lean the torso forward ~30° and let elbows flare slightly.",
                "Lower until upper arms are about parallel to the floor.",
                "Press back up to lockout.",
            ),
            listOf("Forward lean = more chest; upright = more triceps."),
            type = BODYWEIGHT_REPS),

        // ───────────── BACK ─────────────
        ex("deadlift", "Deadlift", Cat.BACK, BARBELL,
            listOf(GLUTES to 25, HAMSTRINGS to 25, LOWER_BACK to 20, QUADS to 10, TRAPS to 10, FOREARMS to 10),
            listOf(
                "Stand with mid-foot under the bar, feet hip-width.",
                "Hinge down and grip just outside the legs; shins touch the bar.",
                "Chest up, back flat, pull the slack out of the bar.",
                "Drive through the floor, keeping the bar close, and stand tall with hips locked.",
                "Hinge back down with control.",
            ),
            listOf("The bar travels in a straight vertical line.", "Never round the lower back under load.")),
        ex("pull_up", "Pull-Up", Cat.BACK, BODYWEIGHT,
            listOf(LATS to 55, BICEPS to 20, UPPER_BACK to 15, FOREARMS to 10),
            listOf(
                "Hang from the bar with an overhand grip, hands slightly wider than shoulders.",
                "Pull shoulder blades down, then drive elbows toward the ribs.",
                "Pull until the chin clears the bar.",
                "Lower all the way to a dead hang under control.",
            ),
            listOf("Avoid kipping or swinging.", "Use a band or assisted machine if needed."),
            type = BODYWEIGHT_REPS),
        ex("chin_up", "Chin-Up", Cat.BACK, BODYWEIGHT,
            listOf(LATS to 45, BICEPS to 35, UPPER_BACK to 10, FOREARMS to 10),
            listOf(
                "Hang with an underhand grip, shoulder-width.",
                "Pull elbows down and back toward the hips.",
                "Bring the chin over the bar.",
                "Lower slowly to full extension.",
            ),
            type = BODYWEIGHT_REPS),
        ex("lat_pulldown", "Lat Pulldown", Cat.BACK, CABLE,
            listOf(LATS to 55, BICEPS to 20, UPPER_BACK to 15, REAR_DELTS to 10),
            listOf(
                "Sit with thighs locked under the pad, grip the bar wider than shoulders.",
                "Lean back slightly, chest up.",
                "Pull the bar to the upper chest by driving the elbows down.",
                "Let the bar rise slowly until arms are fully extended.",
            ),
            listOf("Think 'elbows to back pockets'.", "Don't pull behind the neck.")),
        ex("barbell_row", "Barbell Row", Cat.BACK, BARBELL,
            listOf(LATS to 35, UPPER_BACK to 30, BICEPS to 15, REAR_DELTS to 10, LOWER_BACK to 10),
            listOf(
                "Hold the bar with an overhand grip, hinge until the torso is ~45° or lower.",
                "Keep the back flat and knees soft.",
                "Row the bar to the lower ribs, squeezing the shoulder blades.",
                "Lower under control without standing up.",
            ),
            listOf("Avoid using momentum from the hips.")),
        ex("db_row", "One-Arm Dumbbell Row", Cat.BACK, DUMBBELL,
            listOf(LATS to 45, UPPER_BACK to 25, BICEPS to 15, REAR_DELTS to 10, FOREARMS to 5),
            listOf(
                "Place one knee and hand on a bench, back flat.",
                "Hold the dumbbell with arm hanging straight down.",
                "Row it toward the hip, elbow close to the body.",
                "Lower to a full stretch.",
            ),
            listOf("Pull with the elbow, not the hand.", "Don't rotate the torso.")),
        ex("seated_cable_row", "Seated Cable Row", Cat.BACK, CABLE,
            listOf(UPPER_BACK to 35, LATS to 35, BICEPS to 15, REAR_DELTS to 15),
            listOf(
                "Sit with feet on the platform, knees slightly bent, grab the handle.",
                "Sit tall with chest up and arms extended.",
                "Row the handle to the stomach, squeezing shoulder blades together.",
                "Extend the arms slowly, letting the shoulders reach forward slightly.",
            ),
            listOf("Don't rock the torso back and forth.")),
        ex("t_bar_row", "T-Bar Row", Cat.BACK, BARBELL,
            listOf(UPPER_BACK to 35, LATS to 35, BICEPS to 15, REAR_DELTS to 10, LOWER_BACK to 5),
            listOf(
                "Straddle the bar, hinge forward with a flat back.",
                "Grip the handle close to the plates.",
                "Row toward the chest, elbows driving back.",
                "Lower under control.",
            )),
        ex("chest_supported_row", "Chest-Supported Row", Cat.BACK, MACHINE,
            listOf(UPPER_BACK to 40, LATS to 35, REAR_DELTS to 15, BICEPS to 10),
            listOf(
                "Lie chest-down on the pad, grip the handles.",
                "Pull the handles back, squeezing shoulder blades together.",
                "Pause briefly at the top.",
                "Return slowly to a full stretch.",
            ),
            listOf("Great for isolating the back without lower-back fatigue.")),
        ex("straight_arm_pulldown", "Straight-Arm Pulldown", Cat.BACK, CABLE,
            listOf(LATS to 75, TRICEPS to 15, ABS to 10),
            listOf(
                "Stand facing a high pulley holding a bar or rope with straight arms.",
                "Hinge slightly forward, arms in front at head height.",
                "Sweep the bar down to the thighs, keeping arms straight.",
                "Return slowly overhead.",
            )),
        ex("back_extension", "Back Extension", Cat.BACK, BODYWEIGHT,
            listOf(LOWER_BACK to 50, GLUTES to 30, HAMSTRINGS to 20),
            listOf(
                "Set the pad at hip level, ankles secured.",
                "Cross arms over the chest (or hold a plate).",
                "Lower the torso by hinging at the hips.",
                "Raise until the body is in a straight line — don't hyperextend.",
            ),
            type = BODYWEIGHT_REPS),
        ex("shrug", "Dumbbell Shrug", Cat.BACK, DUMBBELL,
            listOf(TRAPS to 85, FOREARMS to 15),
            listOf(
                "Stand tall holding dumbbells at your sides.",
                "Lift the shoulders straight up toward the ears.",
                "Hold for a second at the top.",
                "Lower slowly.",
            ),
            listOf("Don't roll the shoulders.")),

        // ───────────── SHOULDERS ─────────────
        ex("overhead_press", "Overhead Press", Cat.SHOULDERS, BARBELL,
            listOf(FRONT_DELTS to 45, TRICEPS to 25, SIDE_DELTS to 20, TRAPS to 10),
            listOf(
                "Bar on the front of the shoulders, grip just outside shoulder width.",
                "Brace the core and squeeze the glutes.",
                "Press the bar straight up, moving the head back slightly to clear it.",
                "Lock out overhead with the bar over mid-foot, then lower to the shoulders.",
            ),
            listOf("Don't lean back excessively.")),
        ex("db_shoulder_press", "Dumbbell Shoulder Press", Cat.SHOULDERS, DUMBBELL,
            listOf(FRONT_DELTS to 45, SIDE_DELTS to 25, TRICEPS to 25, TRAPS to 5),
            listOf(
                "Sit on an upright bench, dumbbells at shoulder height, palms forward.",
                "Press the dumbbells up until arms are straight.",
                "Lower until the dumbbells are at ear level or just below.",
            ),
            listOf("Keep elbows slightly forward of the torso.")),
        ex("arnold_press", "Arnold Press", Cat.SHOULDERS, DUMBBELL,
            listOf(FRONT_DELTS to 45, SIDE_DELTS to 30, TRICEPS to 20, TRAPS to 5),
            listOf(
                "Start with dumbbells in front of the shoulders, palms facing you.",
                "Press up while rotating the palms to face forward.",
                "Lock out overhead.",
                "Reverse the rotation on the way down.",
            )),
        ex("machine_shoulder_press", "Machine Shoulder Press", Cat.SHOULDERS, MACHINE,
            listOf(FRONT_DELTS to 50, TRICEPS to 30, SIDE_DELTS to 20),
            listOf(
                "Adjust the seat so handles are at shoulder height.",
                "Press the handles overhead to near lockout.",
                "Lower under control.",
            )),
        ex("lateral_raise", "Lateral Raise", Cat.SHOULDERS, DUMBBELL,
            listOf(SIDE_DELTS to 75, TRAPS to 15, FRONT_DELTS to 10),
            listOf(
                "Stand with dumbbells at your sides, slight bend in the elbows.",
                "Raise the arms out to the sides, leading with the elbows.",
                "Stop at shoulder height.",
                "Lower slowly — fight the weight down.",
            ),
            listOf("Light weight, strict form.", "Don't shrug the shoulders up.")),
        ex("cable_lateral_raise", "Cable Lateral Raise", Cat.SHOULDERS, CABLE,
            listOf(SIDE_DELTS to 80, TRAPS to 15, FRONT_DELTS to 5),
            listOf(
                "Stand side-on to a low pulley, handle in the far hand.",
                "Raise the arm out to the side to shoulder height.",
                "Lower under control across the body.",
            ),
            listOf("Constant tension makes the bottom range harder than with dumbbells.")),
        ex("front_raise", "Front Raise", Cat.SHOULDERS, DUMBBELL,
            listOf(FRONT_DELTS to 75, M_CHEST to 15, SIDE_DELTS to 10),
            listOf(
                "Stand with dumbbells in front of the thighs.",
                "Raise one or both arms straight in front to shoulder height.",
                "Lower slowly.",
            )),
        ex("rear_delt_fly", "Reverse Dumbbell Fly", Cat.SHOULDERS, DUMBBELL,
            listOf(REAR_DELTS to 60, UPPER_BACK to 30, TRAPS to 10),
            listOf(
                "Hinge forward until the torso is nearly parallel to the floor.",
                "Let the dumbbells hang, palms facing each other.",
                "Raise the arms out wide, squeezing the rear shoulders.",
                "Lower under control.",
            ),
            listOf("Lead with the pinkies; keep a soft elbow.")),
        ex("face_pull", "Face Pull", Cat.SHOULDERS, CABLE,
            listOf(REAR_DELTS to 50, UPPER_BACK to 25, TRAPS to 15, SIDE_DELTS to 10),
            listOf(
                "Set a rope at upper-chest or face height.",
                "Grip with thumbs toward you, step back with arms extended.",
                "Pull the rope toward the face, separating the hands, elbows high.",
                "Finish with hands beside the ears, then return slowly.",
            ),
            listOf("Excellent for shoulder health and posture.")),
        ex("upright_row", "Upright Row", Cat.SHOULDERS, EZ_BAR,
            listOf(SIDE_DELTS to 45, TRAPS to 35, BICEPS to 10, FRONT_DELTS to 10),
            listOf(
                "Hold the bar with a shoulder-width grip in front of the thighs.",
                "Pull the bar up along the body, leading with the elbows.",
                "Stop when the elbows reach shoulder height.",
                "Lower slowly.",
            ),
            listOf("A wider grip is easier on the shoulders.")),

        // ───────────── BICEPS ─────────────
        ex("barbell_curl", "Barbell Curl", Cat.BICEPS, BARBELL,
            listOf(BICEPS to 80, FOREARMS to 20),
            listOf(
                "Stand tall holding the bar underhand at shoulder width.",
                "Keep elbows pinned at your sides.",
                "Curl the bar up toward the shoulders.",
                "Lower all the way down slowly.",
            ),
            listOf("No swinging — if you need to, the weight is too heavy.")),
        ex("db_curl", "Dumbbell Curl", Cat.BICEPS, DUMBBELL,
            listOf(BICEPS to 80, FOREARMS to 20),
            listOf(
                "Stand with dumbbells at your sides, palms forward.",
                "Curl up, keeping elbows still.",
                "Squeeze at the top.",
                "Lower slowly to full extension.",
            )),
        ex("hammer_curl", "Hammer Curl", Cat.BICEPS, DUMBBELL,
            listOf(BICEPS to 55, FOREARMS to 45),
            listOf(
                "Hold dumbbells with palms facing each other.",
                "Curl up while keeping the neutral grip.",
                "Lower under control.",
            ),
            listOf("Builds the brachialis and brachioradialis for thicker arms.")),
        ex("preacher_curl", "Preacher Curl", Cat.BICEPS, EZ_BAR,
            listOf(BICEPS to 85, FOREARMS to 15),
            listOf(
                "Sit with the backs of your upper arms flat on the preacher pad.",
                "Hold the bar underhand.",
                "Curl up until forearms are nearly vertical.",
                "Lower slowly until arms are almost straight.",
            ),
            listOf("Don't bounce out of the bottom.")),
        ex("incline_db_curl", "Incline Dumbbell Curl", Cat.BICEPS, DUMBBELL,
            listOf(BICEPS to 85, FOREARMS to 10, FRONT_DELTS to 5),
            listOf(
                "Lie back on a bench set to ~45°, arms hanging straight down.",
                "Curl the dumbbells without moving the upper arms.",
                "Lower to a full stretch.",
            ),
            listOf("The stretched position hits the long head hard.")),
        ex("cable_curl", "Cable Curl", Cat.BICEPS, CABLE,
            listOf(BICEPS to 80, FOREARMS to 20),
            listOf(
                "Stand facing a low pulley holding a straight bar or rope.",
                "Curl up with elbows fixed at your sides.",
                "Lower slowly.",
            )),
        ex("concentration_curl", "Concentration Curl", Cat.BICEPS, DUMBBELL,
            listOf(BICEPS to 90, FOREARMS to 10),
            listOf(
                "Sit, brace the back of the upper arm against the inner thigh.",
                "Curl the dumbbell toward the shoulder.",
                "Squeeze hard at the top, then lower slowly.",
            )),

        // ───────────── TRICEPS ─────────────
        ex("close_grip_bench", "Close-Grip Bench Press", Cat.TRICEPS, BARBELL,
            listOf(TRICEPS to 55, M_CHEST to 30, FRONT_DELTS to 15),
            listOf(
                "Lie on the bench, grip the bar about shoulder-width.",
                "Lower to the lower chest with elbows tucked close.",
                "Press up to lockout.",
            ),
            listOf("Too narrow a grip strains the wrists.")),
        ex("rope_pushdown", "Rope Pushdown", Cat.TRICEPS, CABLE,
            listOf(TRICEPS to 95, FOREARMS to 5),
            listOf(
                "Stand facing a high pulley, rope in both hands.",
                "Pin elbows to your sides.",
                "Push down and spread the rope apart at the bottom.",
                "Return slowly until forearms are just above parallel.",
            ),
            listOf("Only the forearms should move.")),
        ex("skull_crusher", "Skull Crusher", Cat.TRICEPS, EZ_BAR,
            listOf(TRICEPS to 92, FOREARMS to 8),
            listOf(
                "Lie on a bench holding the bar above the chest.",
                "Bend at the elbows, lowering the bar toward the forehead or just behind the head.",
                "Extend the arms back to the start.",
            ),
            listOf("Keep upper arms angled slightly back, not vertical.")),
        ex("overhead_triceps_ext", "Overhead Triceps Extension", Cat.TRICEPS, DUMBBELL,
            listOf(TRICEPS to 90, ABS to 5, FOREARMS to 5),
            listOf(
                "Hold one dumbbell with both hands overhead.",
                "Lower it behind the head by bending the elbows.",
                "Extend back up, keeping elbows pointing forward.",
            ),
            listOf("Stretches the long head of the triceps.")),
        ex("bench_dip", "Bench Dip", Cat.TRICEPS, BODYWEIGHT,
            listOf(TRICEPS to 70, M_CHEST to 15, FRONT_DELTS to 15),
            listOf(
                "Hands on a bench behind you, legs extended in front.",
                "Lower by bending the elbows to about 90°.",
                "Press back up.",
            ),
            type = BODYWEIGHT_REPS),
        ex("triceps_dip", "Triceps Dip", Cat.TRICEPS, BODYWEIGHT,
            listOf(TRICEPS to 60, M_CHEST to 25, FRONT_DELTS to 15),
            listOf(
                "Support yourself on parallel bars, body upright.",
                "Lower by bending the elbows, keeping them close.",
                "Press back up to lockout.",
            ),
            type = BODYWEIGHT_REPS),
        ex("db_kickback", "Dumbbell Kickback", Cat.TRICEPS, DUMBBELL,
            listOf(TRICEPS to 90, REAR_DELTS to 10),
            listOf(
                "Hinge forward, upper arm parallel to the floor.",
                "Extend the forearm back until the arm is straight.",
                "Squeeze, then return slowly.",
            )),

        // ───────────── FOREARMS ─────────────
        ex("wrist_curl", "Wrist Curl", Cat.FOREARMS, DUMBBELL,
            listOf(FOREARMS to 100),
            listOf(
                "Sit with forearms on your thighs, palms up, wrists over the knees.",
                "Let the dumbbell roll down to the fingertips.",
                "Curl the wrist up as high as possible.",
            )),
        ex("reverse_wrist_curl", "Reverse Wrist Curl", Cat.FOREARMS, DUMBBELL,
            listOf(FOREARMS to 100),
            listOf(
                "Forearms on thighs, palms facing down.",
                "Lift the back of the hand up toward you.",
                "Lower slowly.",
            )),
        ex("reverse_curl", "Reverse Curl", Cat.FOREARMS, EZ_BAR,
            listOf(FOREARMS to 55, BICEPS to 45),
            listOf(
                "Hold the bar with an overhand grip.",
                "Curl up keeping elbows at your sides.",
                "Lower slowly.",
            )),
        ex("farmers_carry", "Farmer's Carry", Cat.FOREARMS, DUMBBELL,
            listOf(FOREARMS to 40, TRAPS to 25, ABS to 15, OBLIQUES to 10, QUADS to 10),
            listOf(
                "Pick up heavy dumbbells or handles, one in each hand.",
                "Stand tall, shoulders back, core braced.",
                "Walk with short, quick steps for time or distance.",
            ),
            listOf("Log the weight per hand and the time."),
            type = TIME),
        ex("dead_hang", "Dead Hang", Cat.FOREARMS, BODYWEIGHT,
            listOf(FOREARMS to 60, LATS to 25, UPPER_BACK to 15),
            listOf(
                "Grab a pull-up bar with an overhand grip.",
                "Hang with arms straight and shoulders engaged.",
                "Hold as long as possible.",
            ),
            type = TIME),

        // ───────────── LEGS (QUADS) ─────────────
        ex("back_squat", "Back Squat", Cat.LEGS, BARBELL,
            listOf(QUADS to 45, GLUTES to 30, ADDUCTORS to 10, LOWER_BACK to 10, HAMSTRINGS to 5),
            listOf(
                "Bar on the upper back, feet shoulder-width, toes slightly out.",
                "Brace the core and break at the hips and knees together.",
                "Squat until hips are at or below knee level, knees tracking over toes.",
                "Drive up through the whole foot, chest up.",
            ),
            listOf("Keep heels down.", "Take a big breath and brace before each rep.")),
        ex("front_squat", "Front Squat", Cat.LEGS, BARBELL,
            listOf(QUADS to 55, GLUTES to 20, ABS to 10, ADDUCTORS to 10, UPPER_BACK to 5),
            listOf(
                "Rest the bar on the front of the shoulders, elbows high.",
                "Squat straight down keeping the torso upright.",
                "Go as deep as mobility allows.",
                "Drive up, keeping elbows high.",
            )),
        ex("goblet_squat", "Goblet Squat", Cat.LEGS, KETTLEBELL,
            listOf(QUADS to 50, GLUTES to 25, ABS to 15, ADDUCTORS to 10),
            listOf(
                "Hold a dumbbell or kettlebell at the chest.",
                "Squat down between the knees, chest tall.",
                "Elbows track inside the knees at the bottom.",
                "Stand back up.",
            ),
            listOf("A great way to learn squat depth.")),
        ex("leg_press", "Leg Press", Cat.LEGS, MACHINE,
            listOf(QUADS to 55, GLUTES to 25, ADDUCTORS to 10, HAMSTRINGS to 10),
            listOf(
                "Sit with back flat, feet shoulder-width on the platform.",
                "Release the safeties and lower until knees are near 90° or deeper.",
                "Press back up without locking the knees.",
            ),
            listOf("Don't let the lower back peel off the pad.", "Higher feet = more glutes.")),
        ex("hack_squat", "Hack Squat", Cat.LEGS, MACHINE,
            listOf(QUADS to 65, GLUTES to 20, ADDUCTORS to 10, HAMSTRINGS to 5),
            listOf(
                "Shoulders under the pads, feet shoulder-width on the platform.",
                "Release and squat down under control.",
                "Drive back up through the mid-foot.",
            )),
        ex("leg_extension", "Leg Extension", Cat.LEGS, MACHINE,
            listOf(QUADS to 100),
            listOf(
                "Sit with knees aligned with the machine pivot, pad on the shins.",
                "Extend the legs until straight.",
                "Squeeze the quads, then lower slowly.",
            )),
        ex("bulgarian_split_squat", "Bulgarian Split Squat", Cat.LEGS, DUMBBELL,
            listOf(QUADS to 45, GLUTES to 35, ADDUCTORS to 10, HAMSTRINGS to 10),
            listOf(
                "Rear foot on a bench, front foot about two steps forward.",
                "Lower straight down until the back knee nearly touches the floor.",
                "Drive through the front heel to stand.",
            ),
            listOf("Lean forward slightly for more glutes, stay upright for more quads.")),
        ex("walking_lunge", "Walking Lunge", Cat.LEGS, DUMBBELL,
            listOf(QUADS to 45, GLUTES to 35, HAMSTRINGS to 10, ADDUCTORS to 10),
            listOf(
                "Hold dumbbells at your sides.",
                "Step forward and lower until both knees are at ~90°.",
                "Push through the front foot and step into the next lunge.",
            ),
            listOf("Log reps per leg.")),
        ex("step_up", "Step-Up", Cat.LEGS, DUMBBELL,
            listOf(QUADS to 45, GLUTES to 40, HAMSTRINGS to 10, CALVES to 5),
            listOf(
                "Stand in front of a box or bench holding dumbbells.",
                "Place one foot fully on the box.",
                "Drive through that foot to stand on top.",
                "Step down under control.",
            )),
        ex("hip_adduction", "Hip Adduction", Cat.LEGS, MACHINE,
            listOf(ADDUCTORS to 100),
            listOf(
                "Sit with the pads on the inside of your knees.",
                "Squeeze the legs together.",
                "Return slowly to the stretch.",
            )),

        // ───────────── HAMSTRINGS ─────────────
        ex("romanian_deadlift", "Romanian Deadlift", Cat.HAMSTRINGS, BARBELL,
            listOf(HAMSTRINGS to 50, GLUTES to 30, LOWER_BACK to 15, FOREARMS to 5),
            listOf(
                "Stand holding the bar at hip height, knees soft.",
                "Push the hips back, sliding the bar down the thighs.",
                "Go until you feel a strong hamstring stretch (usually mid-shin).",
                "Drive the hips forward to stand.",
            ),
            listOf("Back stays flat; knees barely bend.")),
        ex("lying_leg_curl", "Lying Leg Curl", Cat.HAMSTRINGS, MACHINE,
            listOf(HAMSTRINGS to 90, CALVES to 10),
            listOf(
                "Lie face down, pad just above the heels.",
                "Curl the heels toward the glutes.",
                "Lower slowly to full extension.",
            ),
            listOf("Keep hips pressed into the bench.")),
        ex("seated_leg_curl", "Seated Leg Curl", Cat.HAMSTRINGS, MACHINE,
            listOf(HAMSTRINGS to 95, CALVES to 5),
            listOf(
                "Sit with the pad on the lower calves, thigh pad locked down.",
                "Curl the legs down and back.",
                "Return slowly.",
            )),
        ex("good_morning", "Good Morning", Cat.HAMSTRINGS, BARBELL,
            listOf(HAMSTRINGS to 45, LOWER_BACK to 30, GLUTES to 25),
            listOf(
                "Bar on the upper back, feet hip-width, knees soft.",
                "Hinge at the hips, keeping the back flat.",
                "Lower until the torso is near parallel or you feel a deep stretch.",
                "Drive the hips forward to stand.",
            ),
            listOf("Start light.")),
        ex("nordic_curl", "Nordic Curl", Cat.HAMSTRINGS, BODYWEIGHT,
            listOf(HAMSTRINGS to 90, GLUTES to 5, CALVES to 5),
            listOf(
                "Kneel with ankles anchored.",
                "Keep the body straight from knees to head.",
                "Lower forward as slowly as possible.",
                "Catch yourself with your hands and push back up.",
            ),
            type = BODYWEIGHT_REPS),
        ex("single_leg_rdl", "Single-Leg RDL", Cat.HAMSTRINGS, DUMBBELL,
            listOf(HAMSTRINGS to 45, GLUTES to 40, OBLIQUES to 10, LOWER_BACK to 5),
            listOf(
                "Stand on one leg holding a dumbbell in the opposite hand.",
                "Hinge forward, extending the free leg behind you.",
                "Lower until the torso is near parallel.",
                "Return to standing.",
            ),
            listOf("Square the hips to the floor.")),

        // ───────────── GLUTES ─────────────
        ex("hip_thrust", "Barbell Hip Thrust", Cat.GLUTES, BARBELL,
            listOf(GLUTES to 70, HAMSTRINGS to 20, QUADS to 10),
            listOf(
                "Upper back on a bench, bar over the hips (use a pad).",
                "Feet flat, shins vertical at the top.",
                "Drive the hips up until the body is flat from knees to shoulders.",
                "Squeeze the glutes, then lower.",
            ),
            listOf("Tuck the chin and keep ribs down.")),
        ex("glute_bridge", "Glute Bridge", Cat.GLUTES, BODYWEIGHT,
            listOf(GLUTES to 70, HAMSTRINGS to 25, ABS to 5),
            listOf(
                "Lie on your back, knees bent, feet flat.",
                "Drive through the heels to lift the hips.",
                "Squeeze the glutes at the top.",
                "Lower slowly.",
            ),
            type = BODYWEIGHT_REPS),
        ex("cable_kickback", "Cable Glute Kickback", Cat.GLUTES, CABLE,
            listOf(GLUTES to 85, HAMSTRINGS to 15),
            listOf(
                "Attach an ankle strap to a low pulley.",
                "Hinge forward slightly, holding the frame.",
                "Kick the leg back and up, squeezing the glute.",
                "Return slowly.",
            )),
        ex("hip_abduction", "Hip Abduction", Cat.GLUTES, MACHINE,
            listOf(GLUTES to 100),
            listOf(
                "Sit with the pads on the outside of your knees.",
                "Push the legs apart.",
                "Return slowly.",
            ),
            listOf("Targets the glute medius — key for hip stability.")),
        ex("sumo_deadlift", "Sumo Deadlift", Cat.GLUTES, BARBELL,
            listOf(GLUTES to 30, QUADS to 20, ADDUCTORS to 15, HAMSTRINGS to 15, LOWER_BACK to 10, TRAPS to 5, FOREARMS to 5),
            listOf(
                "Wide stance, toes out, grip the bar inside the knees.",
                "Hips down, chest up, push the knees out.",
                "Push the floor apart and stand up with the bar close.",
                "Lower with control.",
            )),
        ex("kb_swing", "Kettlebell Swing", Cat.GLUTES, KETTLEBELL,
            listOf(GLUTES to 45, HAMSTRINGS to 30, LOWER_BACK to 10, ABS to 5, FRONT_DELTS to 5, FOREARMS to 5),
            listOf(
                "Stand with feet wider than hips, kettlebell in front.",
                "Hike it back between the legs by hinging at the hips.",
                "Snap the hips forward to float the bell to chest height.",
                "Let it fall back and repeat.",
            ),
            listOf("It's a hip hinge, not a squat or a front raise.")),

        // ───────────── CALVES ─────────────
        ex("standing_calf_raise", "Standing Calf Raise", Cat.CALVES, MACHINE,
            listOf(CALVES to 100),
            listOf(
                "Shoulders under the pads, balls of the feet on the edge.",
                "Lower the heels for a full stretch.",
                "Rise as high as possible onto the toes.",
                "Pause, then lower slowly.",
            ),
            listOf("Pause at the bottom to remove the bounce.")),
        ex("seated_calf_raise", "Seated Calf Raise", Cat.CALVES, MACHINE,
            listOf(CALVES to 100),
            listOf(
                "Sit with the pad on the lower thighs, balls of feet on the platform.",
                "Lower the heels, then press up as high as possible.",
            ),
            listOf("Bent-knee calf raises emphasise the soleus.")),
        ex("leg_press_calf", "Leg Press Calf Raise", Cat.CALVES, MACHINE,
            listOf(CALVES to 100),
            listOf(
                "Sit in the leg press with the balls of the feet on the bottom edge.",
                "Legs straight (knees unlocked), press through the toes.",
                "Lower for a full stretch.",
            )),

        // ───────────── CORE ─────────────
        ex("plank", "Plank", Cat.CORE, BODYWEIGHT,
            listOf(ABS to 55, OBLIQUES to 25, LOWER_BACK to 10, FRONT_DELTS to 10),
            listOf(
                "Forearms on the floor, elbows under shoulders.",
                "Body in a straight line from head to heels.",
                "Brace the abs and squeeze the glutes.",
                "Hold.",
            ),
            listOf("Don't let the hips sag or pike up."),
            type = TIME),
        ex("side_plank", "Side Plank", Cat.CORE, BODYWEIGHT,
            listOf(OBLIQUES to 65, ABS to 15, GLUTES to 10, SIDE_DELTS to 10),
            listOf(
                "Lie on one side, forearm under the shoulder.",
                "Lift the hips so the body forms a straight line.",
                "Hold, then switch sides.",
            ),
            type = TIME),
        ex("crunch", "Crunch", Cat.CORE, BODYWEIGHT,
            listOf(ABS to 90, OBLIQUES to 10),
            listOf(
                "Lie on your back, knees bent, hands by the temples.",
                "Curl the shoulders off the floor by contracting the abs.",
                "Lower slowly.",
            ),
            listOf("Don't pull on your neck."),
            type = BODYWEIGHT_REPS),
        ex("hanging_leg_raise", "Hanging Leg Raise", Cat.CORE, BODYWEIGHT,
            listOf(ABS to 65, OBLIQUES to 15, FOREARMS to 10, LATS to 10),
            listOf(
                "Hang from a bar with straight arms.",
                "Raise the legs (straight or bent) up toward the chest by curling the pelvis.",
                "Lower slowly without swinging.",
            ),
            type = BODYWEIGHT_REPS),
        ex("cable_crunch", "Cable Crunch", Cat.CORE, CABLE,
            listOf(ABS to 85, OBLIQUES to 15),
            listOf(
                "Kneel facing a high pulley, rope held beside the head.",
                "Crunch down by flexing the spine, bringing elbows toward the knees.",
                "Return slowly.",
            ),
            listOf("Hips stay still — the movement comes from the spine.")),
        ex("russian_twist", "Russian Twist", Cat.CORE, BODYWEIGHT,
            listOf(OBLIQUES to 65, ABS to 35),
            listOf(
                "Sit with knees bent, lean back slightly, feet up or down.",
                "Rotate the torso side to side, touching the floor beside the hips.",
            ),
            listOf("Count each side as one rep."),
            type = BODYWEIGHT_REPS),
        ex("ab_wheel", "Ab Wheel Rollout", Cat.CORE, BODYWEIGHT,
            listOf(ABS to 60, LATS to 15, OBLIQUES to 15, TRICEPS to 10),
            listOf(
                "Kneel holding the wheel under the shoulders.",
                "Roll forward slowly, keeping the core braced and back flat.",
                "Go as far as you can control, then pull back.",
            ),
            type = BODYWEIGHT_REPS),
        ex("pallof_press", "Pallof Press", Cat.CORE, CABLE,
            listOf(OBLIQUES to 60, ABS to 30, GLUTES to 10),
            listOf(
                "Stand side-on to a cable at chest height, handle at the chest.",
                "Press the handle straight out, resisting rotation.",
                "Hold for a breath, then return.",
            ),
            listOf("Anti-rotation work for a strong, stable trunk.")),
        ex("dead_bug", "Dead Bug", Cat.CORE, BODYWEIGHT,
            listOf(ABS to 75, OBLIQUES to 25),
            listOf(
                "Lie on your back, arms up, knees bent at 90° over the hips.",
                "Press the lower back into the floor.",
                "Extend the opposite arm and leg slowly, then return.",
                "Alternate sides.",
            ),
            type = BODYWEIGHT_REPS),
    )

    private val byId = all.associateBy { it.id }

    fun get(id: String): Exercise? = byId[id]

    fun search(query: String): List<Exercise> {
        val q = query.trim()
        if (q.isEmpty()) return all
        return all.filter { e ->
            e.name.contains(q, true) || e.category.label.contains(q, true) ||
                e.equipment.label.contains(q, true) || e.muscles.any { it.first.label.contains(q, true) }
        }.sortedBy { if (it.name.startsWith(q, true)) 0 else if (it.name.contains(q, true)) 1 else 2 }
    }
}
