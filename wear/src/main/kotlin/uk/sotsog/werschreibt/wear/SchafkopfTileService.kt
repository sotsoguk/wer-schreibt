package uk.sotsog.werschreibt.wear

import androidx.wear.protolayout.ActionBuilders
import androidx.wear.protolayout.ColorBuilders.argb
import androidx.wear.protolayout.DimensionBuilders.expand
import androidx.wear.protolayout.LayoutElementBuilders
import androidx.wear.protolayout.ModifiersBuilders
import androidx.wear.protolayout.ResourceBuilders
import androidx.wear.protolayout.TimelineBuilders
import androidx.wear.tiles.RequestBuilders
import androidx.wear.tiles.TileBuilders
import androidx.wear.tiles.TileService
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture

class SchafkopfTileService : TileService() {

    override fun onTileRequest(requestParams: RequestBuilders.TileRequest): ListenableFuture<TileBuilders.Tile> {
        val payload = WearStateStore.load(this)

        val openAppAction = ActionBuilders.LaunchAction.Builder()
            .setAndroidActivity(
                ActionBuilders.AndroidActivity.Builder()
                    .setPackageName(packageName)
                    .setClassName(WearMainActivity::class.java.name)
                    .build()
            )
            .build()

        val rootColumn = LayoutElementBuilders.Column.Builder()
            .setHorizontalAlignment(LayoutElementBuilders.HORIZONTAL_ALIGN_CENTER)
            .setModifiers(
                ModifiersBuilders.Modifiers.Builder()
                    .setClickable(
                        ModifiersBuilders.Clickable.Builder()
                            .setId("open_app")
                            .setOnClick(openAppAction)
                            .build()
                    )
                    .build()
            )

        if (!payload.hasActiveSession || payload.playerNames.size < 4) {
            rootColumn.addContent(
                textElement("Wer schreibt?", 16f, 0xFF7D9678.toInt(), bold = true)
            )
            rootColumn.addContent(
                textElement("Kein aktives Spiel", 13f, 0xFFBDBDBD.toInt(), bold = false)
            )
        } else {
            val dealerName = payload.playerNames.getOrElse(payload.dealerSeatIndex) { "?" }
            rootColumn.addContent(
                textElement("Es gibt: $dealerName", 16f, 0xFF9AC794.toInt(), bold = true)
            )
            if (payload.kreuzbockText.isNotEmpty()) {
                rootColumn.addContent(
                    textElement(payload.kreuzbockText, 12f, 0xFFFFD54F.toInt(), bold = true)
                )
            } else if (payload.pendingBockDoublings > 0) {
                rootColumn.addContent(
                    textElement("Bock ×${payload.bockMultiplier}", 12f, 0xFFFFD54F.toInt(), bold = true)
                )
            }
            for (i in 0 until 4) {
                val line = "${payload.playerNames[i]}: ${payload.formattedScores.getOrElse(i) { "0" }}"
                val color = when {
                    payload.rawScores.getOrElse(i) { 0 } > 0 -> 0xFF81C784.toInt()
                    payload.rawScores.getOrElse(i) { 0 } < 0 -> 0xFFEF9A9A.toInt()
                    else -> 0xFFFFFFFF.toInt()
                }
                rootColumn.addContent(textElement(line, 13f, color, bold = i == payload.dealerSeatIndex))
            }
        }

        val rootBox = LayoutElementBuilders.Box.Builder()
            .setWidth(expand())
            .setHeight(expand())
            .setHorizontalAlignment(LayoutElementBuilders.HORIZONTAL_ALIGN_CENTER)
            .setVerticalAlignment(LayoutElementBuilders.VERTICAL_ALIGN_CENTER)
            .addContent(rootColumn.build())
            .build()

        val tile = TileBuilders.Tile.Builder()
            .setResourcesVersion("1")
            .setTileTimeline(
                TimelineBuilders.Timeline.Builder()
                    .addTimelineEntry(
                        TimelineBuilders.TimelineEntry.Builder()
                            .setLayout(
                                LayoutElementBuilders.Layout.Builder()
                                    .setRoot(rootBox)
                                    .build()
                            )
                            .build()
                    )
                    .build()
            )
            .build()

        return Futures.immediateFuture(tile)
    }

    override fun onTileResourcesRequest(
        requestParams: RequestBuilders.ResourcesRequest
    ): ListenableFuture<ResourceBuilders.Resources> {
        return Futures.immediateFuture(
            ResourceBuilders.Resources.Builder().setVersion("1").build()
        )
    }

    private fun textElement(
        text: String,
        sizeSp: Float,
        colorArgb: Int,
        bold: Boolean
    ): LayoutElementBuilders.Text {
        val fontStyle = LayoutElementBuilders.FontStyle.Builder()
            .setSize(androidx.wear.protolayout.DimensionBuilders.sp(sizeSp))
            .setColor(argb(colorArgb))
            .setWeight(
                if (bold) LayoutElementBuilders.FONT_WEIGHT_BOLD
                else LayoutElementBuilders.FONT_WEIGHT_NORMAL
            )
            .build()
        return LayoutElementBuilders.Text.Builder()
            .setText(text)
            .setFontStyle(fontStyle)
            .build()
    }
}
