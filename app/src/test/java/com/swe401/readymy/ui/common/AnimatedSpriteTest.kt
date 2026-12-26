package com.swe401.readymy.ui.common
import com.swe401.readymy.R
import com.swe401.readymy.data.model.DisasterId
import com.swe401.readymy.domain.Stage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class AnimatedSpriteTest {
    @Test fun every_kenyalang_look_and_disaster_icon_moves() {
        val sprites = Stage.entries.map { buddyDrawable(it) } +
            listOf(R.drawable.pose_waving, R.drawable.pose_reading, R.drawable.pose_thumbs_up) +
            DisasterId.entries.map { pixelIcon(it) }
        sprites.forEach { assertNotNull("no animation for sprite $it", animatedSprite(it)) }
        assertEquals("each sprite has its own animation", sprites.size, sprites.mapNotNull { animatedSprite(it) }.toSet().size)
    }

    @Test fun other_sprites_stay_still() {
        listOf(R.drawable.kit_gobag, R.drawable.grow_arrow, R.drawable.fanfare_popper).forEach { assertEquals(null, animatedSprite(it)) }
    }
}
