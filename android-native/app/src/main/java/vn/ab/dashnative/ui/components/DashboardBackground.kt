package vn.ab.dashnative.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.ui.Modifier
import vn.ab.dashnative.ui.theme.DashBackground

fun Modifier.dashboardBackground(): Modifier = this
    .fillMaxSize()
    .background(DashBackground)
    .safeDrawingPadding()
