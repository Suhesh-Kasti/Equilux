package com.equilux.app.feature.train

import com.equilux.app.R

internal data class ExerciseSample(
    val nameRes: Int,
    val sets: Int,
    val reps: Int,
)

internal data class TrainPlan(
    val labelRes: Int,
    val titleRes: Int,
    val exercises: List<ExerciseSample>,
)

internal val SplitLabels = listOf(R.string.train_split_muscle, R.string.train_split_ppl)

internal val MuscleGroupPlans = listOf(
    TrainPlan(
        labelRes = R.string.train_muscle_back,
        titleRes = R.string.train_plan_back,
        exercises = listOf(
            ExerciseSample(R.string.exercise_lat_pulldown, 4, 10),
            ExerciseSample(R.string.exercise_seated_row, 3, 12),
            ExerciseSample(R.string.exercise_barbell_row, 4, 8),
            ExerciseSample(R.string.exercise_face_pull, 3, 15),
            ExerciseSample(R.string.exercise_deadlift, 3, 8),
        ),
    ),
    TrainPlan(
        labelRes = R.string.train_muscle_biceps,
        titleRes = R.string.train_plan_biceps,
        exercises = listOf(
            ExerciseSample(R.string.exercise_barbell_curl, 4, 10),
            ExerciseSample(R.string.exercise_hammer_curl, 3, 12),
            ExerciseSample(R.string.exercise_preacher_curl, 3, 12),
            ExerciseSample(R.string.exercise_cable_curl, 3, 15),
        ),
    ),
    TrainPlan(
        labelRes = R.string.train_muscle_shoulders,
        titleRes = R.string.train_plan_shoulders,
        exercises = listOf(
            ExerciseSample(R.string.exercise_overhead_press, 4, 8),
            ExerciseSample(R.string.exercise_lateral_raise, 4, 12),
            ExerciseSample(R.string.exercise_rear_delt_fly, 3, 15),
            ExerciseSample(R.string.exercise_front_raise, 3, 12),
        ),
    ),
    TrainPlan(
        labelRes = R.string.train_muscle_triceps,
        titleRes = R.string.train_plan_triceps,
        exercises = listOf(
            ExerciseSample(R.string.exercise_rope_pushdown, 4, 12),
            ExerciseSample(R.string.exercise_skull_crusher, 3, 10),
            ExerciseSample(R.string.exercise_overhead_extension, 3, 12),
            ExerciseSample(R.string.exercise_bench_dips, 3, 12),
        ),
    ),
    TrainPlan(
        labelRes = R.string.train_muscle_chest,
        titleRes = R.string.train_plan_chest,
        exercises = listOf(
            ExerciseSample(R.string.exercise_bench_press, 4, 8),
            ExerciseSample(R.string.exercise_incline_press, 3, 10),
            ExerciseSample(R.string.exercise_chest_fly, 3, 12),
            ExerciseSample(R.string.exercise_push_up, 3, 15),
        ),
    ),
    TrainPlan(
        labelRes = R.string.train_muscle_legs,
        titleRes = R.string.train_plan_legs,
        exercises = listOf(
            ExerciseSample(R.string.exercise_back_squat, 4, 8),
            ExerciseSample(R.string.exercise_romanian_deadlift, 3, 10),
            ExerciseSample(R.string.exercise_leg_press, 3, 12),
            ExerciseSample(R.string.exercise_walking_lunge, 3, 12),
            ExerciseSample(R.string.exercise_calf_raise, 4, 15),
        ),
    ),
)

internal val PushPullLegsPlans = listOf(
    TrainPlan(
        labelRes = R.string.train_muscle_push,
        titleRes = R.string.train_plan_push,
        exercises = listOf(
            ExerciseSample(R.string.exercise_bench_press, 4, 8),
            ExerciseSample(R.string.exercise_incline_press, 3, 10),
            ExerciseSample(R.string.exercise_overhead_press, 4, 8),
            ExerciseSample(R.string.exercise_lateral_raise, 3, 12),
            ExerciseSample(R.string.exercise_rope_pushdown, 3, 12),
        ),
    ),
    TrainPlan(
        labelRes = R.string.train_muscle_pull,
        titleRes = R.string.train_plan_pull,
        exercises = listOf(
            ExerciseSample(R.string.exercise_lat_pulldown, 4, 10),
            ExerciseSample(R.string.exercise_seated_row, 3, 12),
            ExerciseSample(R.string.exercise_face_pull, 3, 15),
            ExerciseSample(R.string.exercise_barbell_curl, 3, 10),
            ExerciseSample(R.string.exercise_hammer_curl, 3, 12),
        ),
    ),
    TrainPlan(
        labelRes = R.string.train_muscle_legs,
        titleRes = R.string.train_plan_leg_power,
        exercises = listOf(
            ExerciseSample(R.string.exercise_back_squat, 4, 8),
            ExerciseSample(R.string.exercise_romanian_deadlift, 3, 10),
            ExerciseSample(R.string.exercise_leg_press, 3, 12),
            ExerciseSample(R.string.exercise_walking_lunge, 3, 12),
            ExerciseSample(R.string.exercise_calf_raise, 4, 15),
        ),
    ),
)
