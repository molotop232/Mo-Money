package com.example.widget

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Intent
import android.graphics.drawable.Icon
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.example.R
import com.example.data.MoMoneyCalculations
import com.example.data.MoMoneyRepository

/**
 * Android Quick Settings Control Panel Tile ("Panel de control superior").
 * Tapping this tile collapses the shade and opens only the translucent QuickEntryPopupActivity
 * so the user can record an Expense or Income immediately without opening the full app.
 */
class MoMoneyQuickSettingsTileService : TileService() {

    private fun resolveSubtitle(): String {
        val repo = MoMoneyRepository(this)
        val st = repo.load(repo.loadActiveUid())
        val wallet = if (st.debitWallet == "plin") "Plin" else "Yape"
        val rawMethod = st.widgetMethod.ifBlank { wallet }
        val method = if (rawMethod == "Débito") "Débito •• ${st.debitLast4.ifBlank { "4821" }}" else rawMethod
        val sym = MoMoneyCalculations.currencySymbol(st)
        return "$method ($sym) · Gasto / Ingreso"
    }

    override fun onStartListening() {
        super.onStartListening()
        qsTile?.apply {
            state = Tile.STATE_ACTIVE
            label = getString(R.string.qs_tile_label)
            icon = Icon.createWithResource(this@MoMoneyQuickSettingsTileService, R.drawable.ic_qs_momoney)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                subtitle = resolveSubtitle()
            }
            updateTile()
        }
    }

    override fun onTileAdded() {
        super.onTileAdded()
        qsTile?.apply {
            state = Tile.STATE_ACTIVE
            label = getString(R.string.qs_tile_label)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                subtitle = resolveSubtitle()
            }
            updateTile()
        }
    }

    override fun onClick() {
        super.onClick()
        if (isLocked) {
            unlockAndRun { launchQuickEntryPopup() }
        } else {
            launchQuickEntryPopup()
        }
    }

    @SuppressLint("StartActivityAndCollapseDeprecated")
    private fun launchQuickEntryPopup() {
        val intent = Intent(this, QuickEntryPopupActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MoMoneyWidgetBridge.EXTRA_IS_EXPENSE, true)
            putExtra(MoMoneyWidgetBridge.EXTRA_OPEN_ROUTE, MoMoneyWidgetBridge.ROUTE_OPEN_EXPENSE)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val pendingIntent = PendingIntent.getActivity(
                this,
                501,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            startActivityAndCollapse(pendingIntent)
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(intent)
        }
    }
}
