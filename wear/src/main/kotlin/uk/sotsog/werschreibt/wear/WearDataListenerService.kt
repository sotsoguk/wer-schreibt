package uk.sotsog.werschreibt.wear

import androidx.wear.tiles.TileService
import com.google.android.gms.wearable.DataEvent
import com.google.android.gms.wearable.DataEventBuffer
import com.google.android.gms.wearable.DataMapItem
import com.google.android.gms.wearable.WearableListenerService

class WearDataListenerService : WearableListenerService() {
    override fun onDataChanged(dataEvents: DataEventBuffer) {
        for (event in dataEvents) {
            if (event.type == DataEvent.TYPE_CHANGED && event.dataItem.uri.path == WearStateStore.PATH_STATE) {
                val dataMap = DataMapItem.fromDataItem(event.dataItem).dataMap
                val rawJson = dataMap.getString(WearStateStore.KEY_PAYLOAD) ?: continue
                WearStateStore.saveFromJson(applicationContext, rawJson)
                TileService.getUpdater(applicationContext)
                    .requestUpdate(SchafkopfTileService::class.java)
            }
        }
    }
}
