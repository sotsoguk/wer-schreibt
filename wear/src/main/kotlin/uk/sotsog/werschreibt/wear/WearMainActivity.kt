package uk.sotsog.werschreibt.wear

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberScalingLazyListState
import androidx.wear.compose.material.Chip
import androidx.wear.compose.material.ChipDefaults
import androidx.wear.compose.material.MaterialTheme
import androidx.wear.compose.material.Scaffold
import androidx.wear.compose.material.Text
import androidx.wear.compose.material.TimeText
import androidx.wear.compose.material.Vignette
import androidx.wear.compose.material.VignettePosition
import com.google.android.gms.wearable.DataClient
import com.google.android.gms.wearable.DataEvent
import com.google.android.gms.wearable.DataEventBuffer
import com.google.android.gms.wearable.DataMapItem
import com.google.android.gms.wearable.Wearable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

private val SagePrimary = Color(0xFF7D9678)
private val SageContainer = Color(0xFF283626)
private val ScorePositive = Color(0xFF81C784)
private val ScoreNegative = Color(0xFFEF9A9A)
private val CardBg = Color(0xFF1F241F)

class WearMainActivity : ComponentActivity(), DataClient.OnDataChangedListener {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WearStateStore.load(this)
        setContent {
            MaterialTheme {
                WearSchafkopfScreen(
                    onSendPass = { sendPassToPhone() }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        Wearable.getDataClient(this).addListener(this)
        refreshFromDataLayer()
    }

    override fun onPause() {
        super.onPause()
        Wearable.getDataClient(this).removeListener(this)
    }

    override fun onDataChanged(dataEvents: DataEventBuffer) {
        for (event in dataEvents) {
            if (event.type == DataEvent.TYPE_CHANGED && event.dataItem.uri.path == WearStateStore.PATH_STATE) {
                val raw = DataMapItem.fromDataItem(event.dataItem).dataMap.getString(WearStateStore.KEY_PAYLOAD)
                if (raw != null) {
                    WearStateStore.saveFromJson(this, raw)
                }
            }
        }
    }

    private fun refreshFromDataLayer() {
        Wearable.getDataClient(this).dataItems.addOnSuccessListener { buffer ->
            try {
                for (item in buffer) {
                    if (item.uri.path == WearStateStore.PATH_STATE) {
                        val raw = DataMapItem.fromDataItem(item).dataMap.getString(WearStateStore.KEY_PAYLOAD)
                        if (raw != null) {
                            WearStateStore.saveFromJson(this, raw)
                        }
                    }
                }
            } finally {
                buffer.release()
            }
        }
    }

    private suspend fun sendPassToPhone() {
        runCatching {
            val nodes = Wearable.getNodeClient(this).connectedNodes.await()
            if (nodes.isEmpty()) {
                Toast.makeText(this, "Kein Handy verbunden", Toast.LENGTH_SHORT).show()
                return
            }
            for (node in nodes) {
                Wearable.getMessageClient(this)
                    .sendMessage(node.id, WearStateStore.PATH_PASS, ByteArray(0))
                    .await()
            }
            Toast.makeText(this, "Weiter gesendet", Toast.LENGTH_SHORT).show()
        }.onFailure {
            Toast.makeText(this, "Fehler beim Senden", Toast.LENGTH_SHORT).show()
        }
    }
}

@Composable
private fun WearSchafkopfScreen(
    onSendPass: suspend () -> Unit
) {
    val context = LocalContext.current
    val payload by WearStateStore.payload.collectAsState()
    var mySeat by remember { mutableIntStateOf(WearStateStore.getMySeatIndex(context)) }
    val scope = rememberCoroutineScope()
    val listState = rememberScalingLazyListState()

    Scaffold(
        timeText = { TimeText() },
        vignette = { Vignette(vignettePosition = VignettePosition.TopAndBottom) }
    ) {
        ScalingLazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
            state = listState,
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 28.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (!payload.hasActiveSession || payload.playerNames.size < 4) {
                item {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Text(
                            text = "Wer schreibt?",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = SagePrimary
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Starte ein Spiel auf Handy oder Tablet — der Stand erscheint hier automatisch.",
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center,
                            color = Color.LightGray
                        )
                    }
                }
            } else {
                // Geber-Karte
                item {
                    val dealerName = payload.playerNames.getOrElse(payload.dealerSeatIndex) { "?" }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(SageContainer)
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = if (payload.isClosed) "Abgeschlossen" else "Es gibt",
                            fontSize = 11.sp,
                            color = SagePrimary
                        )
                        Text(
                            text = dealerName,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (payload.kreuzbockText.isNotEmpty()) {
                            Text(
                                text = payload.kreuzbockText,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFFFD54F)
                            )
                        } else if (payload.pendingBockDoublings > 0) {
                            Text(
                                text = "Bock ×${payload.bockMultiplier}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFFFD54F)
                            )
                        }
                    }
                }

                // 2x2 Scoreboard (Antippen markiert "Ich" für Geber-Vibration)
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            WearPlayerTile(
                                name = payload.playerNames[0],
                                scoreText = payload.formattedScores.getOrElse(0) { "0" },
                                rawScore = payload.rawScores.getOrElse(0) { 0 },
                                isDealer = !payload.isClosed && payload.dealerSeatIndex == 0,
                                isMe = mySeat == 0,
                                onClick = {
                                    mySeat = if (mySeat == 0) -1 else 0
                                    WearStateStore.setMySeatIndex(context, mySeat)
                                },
                                modifier = Modifier.weight(1f)
                            )
                            WearPlayerTile(
                                name = payload.playerNames[1],
                                scoreText = payload.formattedScores.getOrElse(1) { "0" },
                                rawScore = payload.rawScores.getOrElse(1) { 0 },
                                isDealer = !payload.isClosed && payload.dealerSeatIndex == 1,
                                isMe = mySeat == 1,
                                onClick = {
                                    mySeat = if (mySeat == 1) -1 else 1
                                    WearStateStore.setMySeatIndex(context, mySeat)
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            WearPlayerTile(
                                name = payload.playerNames[2],
                                scoreText = payload.formattedScores.getOrElse(2) { "0" },
                                rawScore = payload.rawScores.getOrElse(2) { 0 },
                                isDealer = !payload.isClosed && payload.dealerSeatIndex == 2,
                                isMe = mySeat == 2,
                                onClick = {
                                    mySeat = if (mySeat == 2) -1 else 2
                                    WearStateStore.setMySeatIndex(context, mySeat)
                                },
                                modifier = Modifier.weight(1f)
                            )
                            WearPlayerTile(
                                name = payload.playerNames[3],
                                scoreText = payload.formattedScores.getOrElse(3) { "0" },
                                rawScore = payload.rawScores.getOrElse(3) { 0 },
                                isDealer = !payload.isClosed && payload.dealerSeatIndex == 3,
                                isMe = mySeat == 3,
                                onClick = {
                                    mySeat = if (mySeat == 3) -1 else 3
                                    WearStateStore.setMySeatIndex(context, mySeat)
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Quick-Action: Weiter (Kein Spiel)
                if (!payload.isClosed) {
                    item {
                        Chip(
                            onClick = { scope.launch { onSendPass() } },
                            label = { Text("Kein Spiel (Weiter)", fontSize = 12.sp) },
                            colors = ChipDefaults.chipColors(backgroundColor = SagePrimary),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                item {
                    Text(
                        text = "Tippe auf deinen Namen für Geber-Vibration · ${payload.roundCount} Runden",
                        fontSize = 10.sp,
                        textAlign = TextAlign.Center,
                        color = Color.Gray,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun WearPlayerTile(
    name: String,
    scoreText: String,
    rawScore: Int,
    isDealer: Boolean,
    isMe: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scoreColor = when {
        rawScore > 0 -> ScorePositive
        rawScore < 0 -> ScoreNegative
        else -> Color.White
    }
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(CardBg)
            .then(
                if (isDealer) Modifier.border(1.5.dp, SagePrimary, RoundedCornerShape(10.dp))
                else Modifier
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = if (isMe) "★ $name" else name,
            fontSize = 11.sp,
            color = if (isDealer) SagePrimary else Color.LightGray,
            fontWeight = if (isDealer || isMe) FontWeight.Bold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = scoreText,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = scoreColor,
            maxLines = 1
        )
    }
}
