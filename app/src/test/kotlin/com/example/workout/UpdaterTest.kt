package com.example.workout

import com.example.workout.update.Updater.Companion.isNewer
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdaterTest {
  @Test fun newerVersions() {
    assertTrue(isNewer("1.2", "1.1"))
    assertTrue(isNewer("1.10", "1.9"))
    assertTrue(isNewer("2.0", "1.99"))
    assertTrue(isNewer("1.1.1", "1.1"))
  }

  @Test fun sameOrOlderVersions() {
    assertFalse(isNewer("1.1", "1.1"))
    assertFalse(isNewer("1.1.0", "1.1"))
    assertFalse(isNewer("1.0", "1.1"))
    assertFalse(isNewer("1.9", "1.10"))
  }
}
