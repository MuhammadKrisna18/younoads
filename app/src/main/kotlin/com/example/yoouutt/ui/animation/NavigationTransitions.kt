package com.example.yoouutt.ui.animation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.TransformOrigin
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.scene.Scene

object GlobalNavigationTransitions {

    val forwardTransitionSpec: AnimatedContentTransitionScope<Scene<NavKey>>.() -> ContentTransform = {
        (fadeIn(
            animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing)
        ) togetherWith fadeOut(
            animationSpec = tween(durationMillis = 130, easing = FastOutLinearInEasing)
        )).apply {
            targetContentZIndex = 1f
        }
    }

    val popTransitionSpec: AnimatedContentTransitionScope<Scene<NavKey>>.() -> ContentTransform = {
        (fadeIn(
            animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing)
        ) togetherWith (
            slideOutHorizontally(
                targetOffsetX = { -it },
                animationSpec = tween(durationMillis = 1000, easing = FastOutSlowInEasing)
            ) + shrinkHorizontally(
                shrinkTowards = Alignment.Start,
                animationSpec = tween(durationMillis = 1000, easing = FastOutSlowInEasing)
            ) + fadeOut(
                animationSpec = tween(durationMillis = 850, easing = FastOutLinearInEasing)
            )
        )).apply {
            targetContentZIndex = 0f
        }
    }

    val predictivePopTransitionSpec: AnimatedContentTransitionScope<Scene<NavKey>>.(Int) -> ContentTransform = {
        (fadeIn(
            animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing)
        ) togetherWith (
            slideOutHorizontally(
                targetOffsetX = { -it },
                animationSpec = tween(durationMillis = 1000, easing = FastOutSlowInEasing)
            ) + shrinkHorizontally(
                shrinkTowards = Alignment.Start,
                animationSpec = tween(durationMillis = 1000, easing = FastOutSlowInEasing)
            ) + fadeOut(
                animationSpec = tween(durationMillis = 850, easing = FastOutLinearInEasing)
            )
        )).apply {
            targetContentZIndex = 0f
        }
    }

    val playerPopTransitionSpec: AnimatedContentTransitionScope<Scene<NavKey>>.() -> ContentTransform = {
        (fadeIn(
            animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing)
        ) togetherWith (
            scaleOut(
                targetScale = 0.34f,
                transformOrigin = TransformOrigin(0.90f, 0.85f),
                animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing)
            ) + fadeOut(
                animationSpec = tween(durationMillis = 260, easing = FastOutLinearInEasing)
            )
        )).apply {
            targetContentZIndex = 0f
        }
    }

    val appTransitionSpec: AnimatedContentTransitionScope<Scene<NavKey>>.() -> ContentTransform = forwardTransitionSpec
}
