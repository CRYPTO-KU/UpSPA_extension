package com.upspa.mobile.study

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.upspa.mobile.R

private const val FIGURE_FEATURES = "'lnum' 1, 'pnum' 1"

internal object StudyAccessTheme {
    val background = Color(0xFFEDF0F5)
    val header = Color(0xFFC4DEF9)
    val inactive = header
    val primary = Color(0xFF013C4C)
    val inactiveStroke = Color(0xFF92A2A6)
    val text = Color.Black

    private val ubuntu = FontFamily(
        Font(R.font.ubuntu_medium, FontWeight.Medium),
        Font(R.font.ubuntu_bold, FontWeight.Bold),
    )
    @OptIn(ExperimentalTextApi::class)
    private val libreFranklin = FontFamily(
        Font(
            R.font.libre_franklin,
            weight = FontWeight.Normal,
            variationSettings = FontVariation.Settings(FontVariation.weight(400)),
        ),
        Font(
            R.font.libre_franklin,
            weight = FontWeight.SemiBold,
            variationSettings = FontVariation.Settings(FontVariation.weight(600)),
        ),
        Font(
            R.font.libre_franklin,
            weight = FontWeight.Bold,
            variationSettings = FontVariation.Settings(FontVariation.weight(700)),
        ),
    )

    val titleStyle = TextStyle(
        fontFamily = ubuntu,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.48).sp,
        fontFeatureSettings = FIGURE_FEATURES,
    )
    val descriptionStyle = TextStyle(
        fontFamily = ubuntu,
        fontWeight = FontWeight.Medium,
        fontSize = 20.sp,
        lineHeight = 24.sp,
        letterSpacing = (-0.4).sp,
        fontFeatureSettings = FIGURE_FEATURES,
    )
    val buttonStyle = titleStyle.copy(
        fontSize = 20.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.4).sp,
    )
    val bodyStyle = TextStyle(
        fontFamily = libreFranklin,
        fontSize = 18.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.36).sp,
        fontFeatureSettings = FIGURE_FEATURES,
    )
    val labelStyle = bodyStyle.copy(lineHeight = 20.sp)
    val inputStyle = bodyStyle.copy(
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.4).sp,
    )
    val warningStyle = bodyStyle.copy(
        fontWeight = FontWeight.Bold,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = (-0.32).sp,
    )
    val brandStyle = titleStyle.copy(
        fontSize = 32.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.64).sp,
    )
}

@Composable
internal fun StudyBrandHeader(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(StudyAccessTheme.header)
            .padding(top = 70.dp, bottom = 20.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                // The icon artwork extends 0.75dp beyond each edge of its Figma slot.
                Image(
                    painter = painterResource(R.drawable.study_brand_logo),
                    contentDescription = null,
                    modifier = Modifier.requiredSize(41.5.dp),
                )
            }
            Text(
                text = "upSPA",
                color = StudyAccessTheme.primary,
                style = StudyAccessTheme.brandStyle,
                textAlign = TextAlign.Center,
                maxLines = 1,
                modifier = Modifier.widthIn(min = 96.dp),
            )
        }
    }
}

@Composable
internal fun StudyUnlockMark(modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(R.drawable.study_unlock_mark),
        contentDescription = null,
        modifier = modifier.size(34.dp),
    )
}
