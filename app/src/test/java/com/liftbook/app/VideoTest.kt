package com.liftbook.app

import com.liftbook.app.data.EXERCISE_VIDEOS
import com.liftbook.app.data.ExerciseLibrary
import org.junit.Assert.assertTrue
import org.junit.Test

class VideoTest {
    @Test fun everyExerciseHasADemoVideo() {
        val missing = ExerciseLibrary.all.filter { EXERCISE_VIDEOS[it.id].isNullOrEmpty() }.map { it.id }
        assertTrue("No video for: $missing", missing.isEmpty())
        val badIds = EXERCISE_VIDEOS.values.flatten().filterNot { Regex("[A-Za-z0-9_-]{11}").matches(it) }
        assertTrue("Malformed video ids: $badIds", badIds.isEmpty())
    }
}
