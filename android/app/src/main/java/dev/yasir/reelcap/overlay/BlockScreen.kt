package dev.yasir.reelcap.overlay

import android.os.SystemClock
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.yasir.reelcap.R
import dev.yasir.reelcap.util.DateUtil
import kotlinx.coroutines.delay

/** What the block screen is showing. */
sealed interface BlockModel {
    val packageName: String

    /** Reel limit reached: feeds and reels are paused until [endsAtElapsed]. */
    data class Cooldown(
        override val packageName: String,
        val endsAtElapsed: Long,
        val reelLimit: Int,
        val allowLongForm: Boolean,
    ) : BlockModel

    /** Daily time limit reached for the selected apps. */
    data class DailyLimit(
        override val packageName: String,
        val usedMs: Long,
        val limitMs: Long,
        val appLabel: String,
    ) : BlockModel
}

class BlockActions(
    val onClose: () -> Unit,
    val onGrace: (String) -> Unit,
    val onOpenLongForm: () -> Unit,
    val onOpenApp: () -> Unit,
) {
    companion object {
        val NONE = BlockActions({}, {}, {}, {})
    }
}

@Composable
fun BlockScreen(model: BlockModel, actions: BlockActions) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF0D0D0D), Color(0xFF1A0A2E))))
            .systemBarsPadding(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.padding(32.dp),
        ) {
            when (model) {
                is BlockModel.Cooldown -> CooldownContent(model, actions)
                is BlockModel.DailyLimit -> DailyLimitContent(model, actions)
            }
        }
    }
}

@Composable
private fun CooldownContent(model: BlockModel.Cooldown, actions: BlockActions) {
    var now by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    LaunchedEffect(model.endsAtElapsed) {
        while (true) {
            now = SystemClock.elapsedRealtime()
            delay(1_000)
        }
    }
    val remaining = (model.endsAtElapsed - now).coerceAtLeast(0L)

    Text("🧊", fontSize = 64.sp)
    Text(
        stringResource(R.string.cooldown_title),
        fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Color.White, textAlign = TextAlign.Center,
    )
    Text(
        stringResource(R.string.cooldown_body, model.reelLimit),
        fontSize = 15.sp, color = Color(0xFFB0B0B0), textAlign = TextAlign.Center,
    )
    Text(
        DateUtil.formatCountdown(remaining),
        fontSize = 48.sp, fontWeight = FontWeight.Bold, color = Color(0xFF8B5CF6),
    )
    Text(
        stringResource(if (model.allowLongForm) R.string.cooldown_suggestions else R.string.cooldown_suggestions_offline),
        fontSize = 14.sp, color = Color(0xFF9CA3AF), textAlign = TextAlign.Center,
    )
    Spacer(Modifier.height(8.dp))
    PrimaryButton(stringResource(R.string.btn_ok_close), actions.onClose)
    if (model.allowLongForm) {
        SecondaryButton(stringResource(R.string.btn_watch_long_form), actions.onOpenLongForm)
    }
    TextButton(onClick = actions.onOpenApp) {
        Text(stringResource(R.string.btn_open_app, stringResource(R.string.app_name)), color = Color(0xFF6B7280))
    }
}

@Composable
private fun DailyLimitContent(model: BlockModel.DailyLimit, actions: BlockActions) {
    var confirmGrace by remember { mutableStateOf(false) }

    Text("🛡️", fontSize = 64.sp)
    Text(
        stringResource(R.string.lock_title),
        fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Color.White,
    )
    Text(
        stringResource(R.string.lock_body, DateUtil.formatMillisShort(model.limitMs)),
        fontSize = 15.sp, color = Color(0xFFB0B0B0), textAlign = TextAlign.Center,
    )
    Text(
        stringResource(R.string.lock_used_today, DateUtil.formatMillisShort(model.usedMs)),
        fontSize = 14.sp, color = Color(0xFF8B5CF6),
    )
    Spacer(Modifier.height(8.dp))
    // Inline confirmation: dialogs need an Activity window token, which an
    // accessibility overlay doesn't have.
    if (!confirmGrace) {
        PrimaryButton(stringResource(R.string.btn_close_app, model.appLabel), actions.onClose)
        SecondaryButton(stringResource(R.string.btn_grace_period), { confirmGrace = true }, Color(0xFFD97706))
    } else {
        Text(
            stringResource(R.string.grace_warning_message),
            fontSize = 14.sp, color = Color(0xFFFBBF24), textAlign = TextAlign.Center,
        )
        SecondaryButton(stringResource(R.string.btn_i_understand), { actions.onGrace(model.packageName) }, Color(0xFFD97706))
        PrimaryButton(stringResource(R.string.btn_cancel)) { confirmGrace = false }
    }
    Text(stringResource(R.string.lock_resets), fontSize = 12.sp, color = Color(0xFF4B5563))
}

@Composable
private fun PrimaryButton(text: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().height(52.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7C3AED)),
        shape = RoundedCornerShape(12.dp),
    ) { Text(text, fontWeight = FontWeight.SemiBold, fontSize = 16.sp) }
}

@Composable
private fun SecondaryButton(text: String, onClick: () -> Unit, color: Color = Color(0xFF34D399)) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().height(52.dp),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = color),
        border = BorderStroke(1.dp, color),
        shape = RoundedCornerShape(12.dp),
    ) { Text(text, fontSize = 15.sp) }
}
