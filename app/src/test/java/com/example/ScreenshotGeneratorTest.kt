package com.example

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.unit.dp
import com.example.ui.screens.GameScreenPreview
import com.example.ui.screens.HomeScreenPreview
import com.example.ui.screens.LearnScreenPreview
import com.example.ui.screens.SettingsScreenPreview
import com.example.ui.screens.StatsScreenPreview
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLooper
import java.io.File
import java.io.FileOutputStream

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class ScreenshotGeneratorTest {

    private fun renderPreviewToFile(fileName: String, content: @Composable () -> Unit) {
        val controller = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        val activity = controller.get()
        val density = activity.resources.displayMetrics.density
        val widthPx = (412 * density).toInt()
        val heightPx = (915 * density).toInt()

        val composeView = ComposeView(activity).apply {
            setContent {
                Box(modifier = Modifier.size(412.dp, 915.dp)) {
                    content()
                }
            }
        }
        activity.setContentView(composeView)
        ShadowLooper.idleMainLooper()

        val widthSpec = View.MeasureSpec.makeMeasureSpec(widthPx, View.MeasureSpec.EXACTLY)
        val heightSpec = View.MeasureSpec.makeMeasureSpec(heightPx, View.MeasureSpec.EXACTLY)
        composeView.measure(widthSpec, heightSpec)
        composeView.layout(0, 0, widthPx, heightPx)
        ShadowLooper.idleMainLooper()

        val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        composeView.draw(canvas)

        val outDir = File("fastlane/metadata/android/en-US/images/phoneScreenshots").let {
            if (it.exists() || File("fastlane").exists()) it
            else File("../fastlane/metadata/android/en-US/images/phoneScreenshots")
        }
        outDir.mkdirs()
        val outFile = File(outDir, fileName)
        FileOutputStream(outFile).use { stream ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
        }
    }

    @Test
    fun captureHome() = renderPreviewToFile("1.png") { HomeScreenPreview() }

    @Test
    fun captureGame() = renderPreviewToFile("2.png") { GameScreenPreview() }

    @Test
    fun captureLearn() = renderPreviewToFile("3.png") { LearnScreenPreview() }

    @Test
    fun captureStats() = renderPreviewToFile("4.png") { StatsScreenPreview() }

    @Test
    fun captureSettings() = renderPreviewToFile("5.png") { SettingsScreenPreview() }
}
