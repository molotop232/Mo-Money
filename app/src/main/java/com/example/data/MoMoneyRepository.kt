package com.example.data

import android.content.Context
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

/**
 * Persists MoMoneyState as JSON in SharedPreferences scoped per authenticated Google UID
 * so multiple accounts on the same device never mix personal financial data.
 * Never re-inserts fake demo cards or transactions when a real customer has empty lists.
 */
class MoMoneyRepository(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val adapter get() = stateAdapter

    private fun keyForUser(uid: String?): String =
        if (uid.isNullOrBlank()) STATE_KEY_GUEST else "${STATE_KEY_USER_PREFIX}${uid}"

    fun load(uid: String? = null): MoMoneyState {
        val key = keyForUser(uid)
        val raw = prefs.getString(key, null) ?: return createEmptyState()
        return try {
            val loaded = adapter.fromJson(raw) ?: return createEmptyState()
            val migrated = MoMoneyStateMigration.migrateState(loaded)
            if (loaded.schemaVersion != migrated.schemaVersion || loaded != migrated) {
                save(migrated, uid)
            }
            migrated
        } catch (_: Exception) {
            createEmptyState()
        }
    }

    fun save(state: MoMoneyState, uid: String? = null) {
        try {
            val stamped = if (state.schemaVersion < MoMoneyStateMigration.CURRENT_SCHEMA_VERSION) {
                MoMoneyStateMigration.migrateState(state)
            } else state
            val json = adapter.toJson(stamped)
            prefs.edit().putString(keyForUser(uid), json).apply()
        } catch (_: Exception) {
            // Keep app running gracefully if serialization fails
        }
    }

    fun clearToEmpty(uid: String? = null, currency: String = "PEN", exchangeRate: Double = 3.49): MoMoneyState {
        val empty = createEmptyState(currency = currency, exchangeRate = exchangeRate)
        save(empty, uid)
        return empty
    }

    fun loadDemo(uid: String? = null, currency: String = "PEN", exchangeRate: Double = 3.49): MoMoneyState {
        val demo = createDemoState(currency = currency, exchangeRate = exchangeRate)
        save(demo, uid)
        return demo
    }

    fun clearAndReset(uid: String? = null): MoMoneyState = clearToEmpty(uid)

    fun saveDarkModePreference(darkMode: Boolean) {
        prefs.edit().putBoolean(KEY_DARK_MODE, darkMode).apply()
    }

    fun loadDarkModePreference(): Boolean = prefs.getBoolean(KEY_DARK_MODE, false)

    fun saveActiveUid(uid: String?) {
        prefs.edit().putString(KEY_ACTIVE_UID, uid.orEmpty()).apply()
    }

    fun loadActiveUid(): String? = prefs.getString(KEY_ACTIVE_UID, null)?.takeIf { it.isNotBlank() }

    fun saveNotifWidgetEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_NOTIF_WIDGET_ENABLED, enabled).apply()
    }

    fun isNotifWidgetEnabled(): Boolean = prefs.getBoolean(KEY_NOTIF_WIDGET_ENABLED, false)

    fun saveNotifLockScreenPublic(isPublic: Boolean) {
        prefs.edit().putBoolean(KEY_NOTIF_LOCKSCREEN_PUBLIC, isPublic).apply()
    }

    fun isNotifLockScreenPublic(): Boolean = prefs.getBoolean(KEY_NOTIF_LOCKSCREEN_PUBLIC, true)

    fun enqueuePendingCloudTxId(txId: Long) {
        val current = getPendingCloudTxIds().toMutableSet()
        current.add(txId.toString())
        prefs.edit()
            .putStringSet(KEY_PENDING_CLOUD_TX_IDS, current)
            .putLong(KEY_EXTERNAL_REV, getExternalRevision() + 1L)
            .apply()
    }

    fun getPendingCloudTxIds(): Set<String> =
        prefs.getStringSet(KEY_PENDING_CLOUD_TX_IDS, emptySet())?.toSet() ?: emptySet()

    fun clearPendingCloudTxIds() {
        prefs.edit().remove(KEY_PENDING_CLOUD_TX_IDS).apply()
    }

    fun enqueuePendingCloudCardId(cardId: String) {
        if (cardId.isBlank()) return
        val current = getPendingCloudCardIds().toMutableSet()
        current.add(cardId)
        prefs.edit()
            .putStringSet(KEY_PENDING_CLOUD_CARD_IDS, current)
            .putLong(KEY_EXTERNAL_REV, getExternalRevision() + 1L)
            .apply()
    }

    fun getPendingCloudCardIds(): Set<String> =
        prefs.getStringSet(KEY_PENDING_CLOUD_CARD_IDS, emptySet())?.toSet() ?: emptySet()

    fun clearPendingCloudCardIds() {
        prefs.edit().remove(KEY_PENDING_CLOUD_CARD_IDS).apply()
    }

    fun getExternalRevision(): Long = prefs.getLong(KEY_EXTERNAL_REV, 0L)

    fun getDispatchedAlertKeys(): Set<String> =
        prefs.getStringSet(KEY_DISPATCHED_ALERT_KEYS, emptySet())?.toSet() ?: emptySet()

    fun markAlertKeysDispatched(newKeys: Set<String>, activeKeys: Set<String>? = null) {
        if (newKeys.isEmpty() && activeKeys == null) return
        val merged = getDispatchedAlertKeys().toMutableSet()
        if (activeKeys != null) {
            merged.retainAll(activeKeys)
        }
        merged.addAll(newKeys)
        prefs.edit().putStringSet(KEY_DISPATCHED_ALERT_KEYS, merged).apply()
    }

    fun clearDispatchedAlertKeys() {
        prefs.edit().remove(KEY_DISPATCHED_ALERT_KEYS).apply()
    }

    fun getUpdateManifestUrl(): String =
        prefs.getString(KEY_UPDATE_MANIFEST_URL, "")?.trim().orEmpty()

    fun saveUpdateManifestUrl(url: String) {
        prefs.edit().putString(KEY_UPDATE_MANIFEST_URL, url.trim()).apply()
    }

    companion object {
        private val moshi: Moshi by lazy {
            Moshi.Builder()
                .addLast(KotlinJsonAdapterFactory())
                .build()
        }
        private val stateAdapter by lazy {
            moshi.adapter(MoMoneyState::class.java)
        }
        private const val PREFS_NAME = "mo_money_prefs"
        private const val STATE_KEY_GUEST = "mo_money_guest_v3"
        private const val STATE_KEY_USER_PREFIX = "mo_money_user_v3_"
        private const val KEY_DARK_MODE = "mo_money_dark_mode"
        private const val KEY_ACTIVE_UID = "mo_money_active_uid"
        private const val KEY_NOTIF_WIDGET_ENABLED = "mo_money_notif_widget_enabled"
        private const val KEY_NOTIF_LOCKSCREEN_PUBLIC = "mo_money_notif_lockscreen_public"
        private const val KEY_PENDING_CLOUD_TX_IDS = "mo_money_pending_cloud_tx_ids"
        private const val KEY_PENDING_CLOUD_CARD_IDS = "mo_money_pending_cloud_card_ids"
        private const val KEY_EXTERNAL_REV = "mo_money_external_rev"
        private const val KEY_DISPATCHED_ALERT_KEYS = "mo_money_dispatched_alert_keys"
        private const val KEY_UPDATE_MANIFEST_URL = "mo_money_update_manifest_url"
    }
}
