package uk.sotsog.werschreibt.wear

import com.google.android.gms.wearable.MessageEvent
import com.google.android.gms.wearable.WearableListenerService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import uk.sotsog.werschreibt.data.SchafkopfRepository
import uk.sotsog.werschreibt.domain.GameType
import uk.sotsog.werschreibt.domain.RoundEntry

class WearCommandListenerService : WearableListenerService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onMessageReceived(messageEvent: MessageEvent) {
        super.onMessageReceived(messageEvent)
        if (messageEvent.path == WearSyncManager.PATH_PASS) {
            scope.launch {
                val repo = SchafkopfRepository.getInstance(applicationContext)
                repo.recordRound(RoundEntry(GameType.KEIN_SPIEL, emptyList()))
                WearSyncManager.pushState(applicationContext, repo.state.value)
            }
        }
    }
}
