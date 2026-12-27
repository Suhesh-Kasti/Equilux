package com.equilux.core.domain.wellness

import kotlinx.serialization.Serializable
import kotlin.math.roundToInt

@Serializable
data class PlannedExercise(
    val id: String,
    val exerciseId: String,
    val name: String,
    val muscleGroup: String,
    val equipment: String,
    val weekday: Int,
    val sets: Int = 3,
    val reps: Int = 10,
    val unit: String = "reps",
    val kcalPerSet: Double = 8.0,
) {
    val estimatedKcal: Int get() = (sets * kcalPerSet).roundToInt()
}

data class ExerciseCatalogItem(
    val id: String,
    val name: String,
    val muscleGroup: String,
    val equipment: String,
    val defaultSets: Int = 3,
    val defaultReps: Int = 10,
    val unit: String = "reps",
    val kcalPerSet: Double = 8.0,
)

// Curated compound and foundational movements based on open exercise references
// (wger / ExRx / ACSM-style movement patterns). Calories are estimates for an average adult.
object ExerciseCatalog {
    val items = listOf(
        // Chest
        ExerciseCatalogItem("bench_press", "Barbell bench press", "Chest", "Gym", 4, 8, kcalPerSet = 13.0),
        ExerciseCatalogItem("db_bench_press", "Dumbbell bench press", "Chest", "Gym", 3, 10, kcalPerSet = 12.0),
        ExerciseCatalogItem("incline_db_press", "Incline dumbbell press", "Chest", "Gym", 3, 10, kcalPerSet = 11.0),
        ExerciseCatalogItem("incline_bb_press", "Incline barbell press", "Chest", "Gym", 4, 8, kcalPerSet = 12.0),
        ExerciseCatalogItem("push_up", "Push-up", "Chest", "Bodyweight", 3, 12, kcalPerSet = 7.0),
        ExerciseCatalogItem("decline_push_up", "Decline push-up", "Chest", "Bodyweight", 3, 10, kcalPerSet = 8.0),
        ExerciseCatalogItem("cable_fly", "Cable fly", "Chest", "Gym", 3, 12, kcalPerSet = 7.0),
        ExerciseCatalogItem("pec_deck", "Pec deck", "Chest", "Gym", 3, 12, kcalPerSet = 7.0),
        ExerciseCatalogItem("chest_dip", "Chest dip", "Chest", "Bodyweight", 3, 8, kcalPerSet = 9.0),
        // Back
        ExerciseCatalogItem("t_bar_row", "T-bar row", "Back", "Gym", 4, 8, kcalPerSet = 13.0),
        ExerciseCatalogItem("barbell_row", "Barbell row", "Back", "Gym", 4, 8, kcalPerSet = 12.0),
        ExerciseCatalogItem("db_row", "Single-arm dumbbell row", "Back", "Gym", 3, 10, kcalPerSet = 10.0),
        ExerciseCatalogItem("chest_supported_row", "Chest-supported row", "Back", "Gym", 3, 10, kcalPerSet = 9.0),
        ExerciseCatalogItem("seated_row", "Seated cable row", "Back", "Gym", 3, 10, kcalPerSet = 10.0),
        ExerciseCatalogItem("lat_pulldown", "Lat pulldown", "Back", "Gym", 3, 10, kcalPerSet = 10.0),
        ExerciseCatalogItem("pull_up", "Pull-up", "Back", "Bodyweight", 4, 6, kcalPerSet = 10.0),
        ExerciseCatalogItem("chin_up", "Chin-up", "Back", "Bodyweight", 3, 8, kcalPerSet = 10.0),
        ExerciseCatalogItem("inverted_row", "Inverted row", "Back", "Home", 3, 10, kcalPerSet = 8.0),
        ExerciseCatalogItem("straight_arm_pulldown", "Straight-arm pulldown", "Back", "Gym", 3, 12, kcalPerSet = 7.0),
        ExerciseCatalogItem("rack_pull", "Rack pull", "Back", "Gym", 3, 6, kcalPerSet = 14.0),
        ExerciseCatalogItem("shrug", "Barbell shrug", "Back", "Gym", 3, 12, kcalPerSet = 8.0),
        // Legs
        ExerciseCatalogItem("back_squat", "Barbell back squat", "Legs", "Gym", 4, 8, kcalPerSet = 15.0),
        ExerciseCatalogItem("front_squat", "Front squat", "Legs", "Gym", 3, 8, kcalPerSet = 14.0),
        ExerciseCatalogItem("goblet_squat", "Goblet squat", "Legs", "Home", 3, 12, kcalPerSet = 10.0),
        ExerciseCatalogItem("hack_squat", "Hack squat", "Legs", "Gym", 3, 10, kcalPerSet = 13.0),
        ExerciseCatalogItem("rdl", "Romanian deadlift", "Legs", "Gym", 3, 10, kcalPerSet = 14.0),
        ExerciseCatalogItem("deadlift", "Conventional deadlift", "Legs", "Gym", 4, 5, kcalPerSet = 17.0),
        ExerciseCatalogItem("sumo_deadlift", "Sumo deadlift", "Legs", "Gym", 4, 6, kcalPerSet = 16.0),
        ExerciseCatalogItem("leg_press", "Leg press", "Legs", "Gym", 3, 12, kcalPerSet = 13.0),
        ExerciseCatalogItem("leg_extension", "Leg extension", "Legs", "Gym", 3, 12, kcalPerSet = 7.0),
        ExerciseCatalogItem("leg_curl", "Lying leg curl", "Legs", "Gym", 3, 12, kcalPerSet = 7.0),
        ExerciseCatalogItem("split_squat", "Bulgarian split squat", "Legs", "Home", 3, 10, kcalPerSet = 11.0),
        ExerciseCatalogItem("walking_lunge", "Walking lunge", "Legs", "Bodyweight", 3, 12, kcalPerSet = 10.0),
        ExerciseCatalogItem("hip_thrust", "Hip thrust", "Legs", "Gym", 3, 10, kcalPerSet = 11.0),
        ExerciseCatalogItem("step_up", "Dumbbell step-up", "Legs", "Home", 3, 10, kcalPerSet = 9.0),
        ExerciseCatalogItem("calf_raise", "Standing calf raise", "Legs", "Home", 3, 15, kcalPerSet = 6.0),
        ExerciseCatalogItem("pistol_squat", "Pistol squat", "Legs", "Bodyweight", 3, 6, kcalPerSet = 10.0),
        // Shoulders
        ExerciseCatalogItem("overhead_press", "Overhead press", "Shoulders", "Gym", 3, 8, kcalPerSet = 11.0),
        ExerciseCatalogItem(
            "db_shoulder_press",
            "Dumbbell shoulder press",
            "Shoulders",
            "Home",
            3,
            10,
            kcalPerSet = 10.0,
        ),
        ExerciseCatalogItem("arnold_press", "Arnold press", "Shoulders", "Home", 3, 10, kcalPerSet = 10.0),
        ExerciseCatalogItem("lateral_raise", "Lateral raise", "Shoulders", "Home", 3, 12, kcalPerSet = 7.0),
        ExerciseCatalogItem("front_raise", "Front raise", "Shoulders", "Home", 3, 12, kcalPerSet = 6.0),
        ExerciseCatalogItem("rear_delt_fly", "Rear delt fly", "Shoulders", "Home", 3, 12, kcalPerSet = 6.0),
        ExerciseCatalogItem("face_pull", "Face pull", "Shoulders", "Gym", 3, 15, kcalPerSet = 6.0),
        ExerciseCatalogItem(
            "handstand_push_up",
            "Handstand push-up",
            "Shoulders",
            "Bodyweight",
            3,
            5,
            kcalPerSet = 11.0,
        ),
        // Arms
        ExerciseCatalogItem("db_curl", "Dumbbell curl", "Arms", "Home", 3, 12, kcalPerSet = 7.0),
        ExerciseCatalogItem("hammer_curl", "Hammer curl", "Arms", "Home", 3, 12, kcalPerSet = 7.0),
        ExerciseCatalogItem("ez_bar_curl", "EZ-bar curl", "Arms", "Gym", 3, 10, kcalPerSet = 8.0),
        ExerciseCatalogItem("preacher_curl", "Preacher curl", "Arms", "Gym", 3, 10, kcalPerSet = 7.0),
        ExerciseCatalogItem("cable_curl", "Cable curl", "Arms", "Gym", 3, 12, kcalPerSet = 7.0),
        ExerciseCatalogItem("tricep_pushdown", "Tricep rope pushdown", "Arms", "Gym", 3, 12, kcalPerSet = 7.0),
        ExerciseCatalogItem("skull_crusher", "Skull crusher", "Arms", "Gym", 3, 10, kcalPerSet = 8.0),
        ExerciseCatalogItem(
            "overhead_tricep_ext",
            "Overhead tricep extension",
            "Arms",
            "Home",
            3,
            12,
            kcalPerSet = 7.0,
        ),
        ExerciseCatalogItem("close_grip_bench", "Close-grip bench press", "Arms", "Gym", 3, 8, kcalPerSet = 11.0),
        ExerciseCatalogItem("dips", "Tricep dips", "Arms", "Bodyweight", 3, 10, kcalPerSet = 9.0),
        // Core
        ExerciseCatalogItem("plank", "Plank", "Core", "Bodyweight", 3, 45, "sec", 6.0),
        ExerciseCatalogItem("side_plank", "Side plank", "Core", "Bodyweight", 3, 30, "sec", 5.0),
        ExerciseCatalogItem("hanging_leg_raise", "Hanging leg raise", "Core", "Gym", 3, 10, kcalPerSet = 8.0),
        ExerciseCatalogItem("lying_leg_raise", "Lying leg raise", "Core", "Bodyweight", 3, 12, kcalPerSet = 6.0),
        ExerciseCatalogItem("cable_crunch", "Cable crunch", "Core", "Gym", 3, 15, kcalPerSet = 7.0),
        ExerciseCatalogItem("russian_twist", "Russian twist", "Core", "Home", 3, 20, kcalPerSet = 7.0),
        ExerciseCatalogItem("dead_bug", "Dead bug", "Core", "Bodyweight", 3, 12, kcalPerSet = 5.0),
        ExerciseCatalogItem("pallof_press", "Pallof press", "Core", "Gym", 3, 10, kcalPerSet = 6.0),
        ExerciseCatalogItem("ab_wheel", "Ab wheel rollout", "Core", "Home", 3, 8, kcalPerSet = 8.0),
        ExerciseCatalogItem("hollow_hold", "Hollow body hold", "Core", "Bodyweight", 3, 30, "sec", 6.0),
        // Cardio / conditioning (running and brisk walking stay in Steps)
        ExerciseCatalogItem("row_machine", "Rowing machine", "Cardio", "Gym", 1, 15, "min", 115.0),
        ExerciseCatalogItem("cycling", "Cycling", "Cardio", "Outdoor", 1, 20, "min", 130.0),
        ExerciseCatalogItem("jump_rope", "Jump rope", "Cardio", "Home", 3, 60, "sec", 10.0),
        ExerciseCatalogItem("kettlebell_swing", "Kettlebell swing", "Cardio", "Home", 3, 15, kcalPerSet = 12.0),
        ExerciseCatalogItem("burpee", "Burpee", "Cardio", "Bodyweight", 3, 10, kcalPerSet = 12.0),
        ExerciseCatalogItem("mountain_climber", "Mountain climber", "Cardio", "Bodyweight", 3, 30, "sec", 9.0),
        ExerciseCatalogItem("jumping_jack", "Jumping jack", "Cardio", "Bodyweight", 3, 30, "sec", 8.0),
        ExerciseCatalogItem("sled_push", "Sled push", "Cardio", "Gym", 3, 20, "sec", 14.0),
    )
}
