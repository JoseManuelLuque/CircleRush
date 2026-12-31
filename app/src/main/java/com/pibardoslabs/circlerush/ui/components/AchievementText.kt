package com.pibardoslabs.circlerush.ui.components

import androidx.annotation.StringRes
import com.pibardoslabs.circlerush.R
import com.pibardoslabs.circlerush.domain.model.Achievement

@StringRes
fun achievementTitleRes(achievement: Achievement): Int = when (achievement) {
    Achievement.FIRST_CIRCLE -> R.string.achievement_first_title
    Achievement.ALMOST_PERFECT -> R.string.achievement_99_title
    Achievement.PERFECT_CIRCLE -> R.string.achievement_100_title
    Achievement.TEN_GAMES -> R.string.achievement_ten_title
    Achievement.FIFTY_GAMES -> R.string.achievement_fifty_title
    Achievement.NO_GUIDE -> R.string.achievement_noguide_title
    Achievement.SPEED -> R.string.achievement_speed_title
    Achievement.SOCIAL -> R.string.achievement_social_title
    Achievement.TOP_100 -> R.string.achievement_top100_title
}

@StringRes
fun achievementDescriptionRes(achievement: Achievement): Int = when (achievement) {
    Achievement.FIRST_CIRCLE -> R.string.achievement_first_desc
    Achievement.ALMOST_PERFECT -> R.string.achievement_99_desc
    Achievement.PERFECT_CIRCLE -> R.string.achievement_100_desc
    Achievement.TEN_GAMES -> R.string.achievement_ten_desc
    Achievement.FIFTY_GAMES -> R.string.achievement_fifty_desc
    Achievement.NO_GUIDE -> R.string.achievement_noguide_desc
    Achievement.SPEED -> R.string.achievement_speed_desc
    Achievement.SOCIAL -> R.string.achievement_social_desc
    Achievement.TOP_100 -> R.string.achievement_top100_desc
}
