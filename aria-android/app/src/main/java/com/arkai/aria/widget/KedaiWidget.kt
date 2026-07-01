package com.arkai.aria.widget

import android.content.Context
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.*
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.arkai.aria.MainActivity
import androidx.glance.Image
import androidx.glance.ImageProvider
import com.arkai.aria.R
import androidx.glance.appwidget.cornerRadius

@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
class KedaiWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            WidgetContent()
        }
    }
}

@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
@androidx.compose.runtime.Composable
fun WidgetContent() {
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(ColorProvider(android.graphics.Color.parseColor("#121212")))
            .cornerRadius(16.dp)
            .padding(16.dp)
            .clickable(actionStartActivity<MainActivity>())
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "KEDai",
                style = TextStyle(
                    color = ColorProvider(android.graphics.Color.WHITE),
                    fontSize = 18.sp
                ),
                modifier = GlanceModifier.defaultWeight()
            )
            Text(
                text = "🧠 Ready",
                style = TextStyle(
                    color = ColorProvider(android.graphics.Color.parseColor("#4ade80")),
                    fontSize = 14.sp
                )
            )
        }
        
        Spacer(GlanceModifier.height(16.dp))
        
        Text(
            text = "Tap to speak or chat",
            style = TextStyle(
                color = ColorProvider(android.graphics.Color.parseColor("#9ca3af")),
                fontSize = 14.sp
            )
        )
    }
}

class KedaiWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = KedaiWidget()
}
