package com.qiblafinder.app.domain.map

import com.google.common.truth.Truth.assertThat
import com.qiblafinder.app.domain.model.MapOrientationMode
import org.junit.Test

class MapOrientationControllerTest {

    @Test
    fun `NORTH_UP keeps map bearing at 0 and rotates user icon by device heading`() {
        val state = MapOrientationController.compute(
            mode = MapOrientationMode.NORTH_UP,
            deviceTrueHeading = 125.0,
            qiblaBearingTrueNorth = 218.5
        )
        assertThat(state.mapCameraBearing).isEqualTo(0.0)
        assertThat(state.userHeadingIconRotation).isWithin(1e-6).of(125.0)
        assertThat(state.compassDialRotation).isWithin(1e-6).of(235.0)
        assertThat(state.qiblaRelativeToDevice).isWithin(1e-6).of(93.5)
    }

    @Test
    fun `HEADING_UP rotates map by device heading and keeps user icon pointing up`() {
        val state = MapOrientationController.compute(
            mode = MapOrientationMode.HEADING_UP,
            deviceTrueHeading = 240.0,
            qiblaBearingTrueNorth = 218.5
        )
        assertThat(state.mapCameraBearing).isWithin(1e-6).of(240.0)
        assertThat(state.userHeadingIconRotation).isWithin(1e-6).of(0.0)
        assertThat(state.qiblaRelativeToDevice).isWithin(1e-6).of(-21.5)
    }

    @Test
    fun `smoothAngle interpolates across 359 to 1 degree without spinning backwards`() {
        val next = MapOrientationController.smoothAngle(
            currentDegrees = 359.0,
            targetDegrees = 1.0,
            alpha = 0.5
        )
        assertThat(next).isWithin(1e-6).of(0.0)

        val nextReverse = MapOrientationController.smoothAngle(
            currentDegrees = 1.0,
            targetDegrees = 359.0,
            alpha = 0.5
        )
        assertThat(nextReverse).isWithin(1e-6).of(0.0)
    }
}
