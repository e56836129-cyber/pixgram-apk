package com.example.notifications

import android.app.NotificationManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.R
import com.example.data.local.AccountPreferencesStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NotificationPreferencesTest {

    @Test
    fun `notification strings match allow and allowed labels`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("Allow Notifications", context.getString(R.string.allow_notifications_title))
        assertEquals("Push Notifications Allowed", context.getString(R.string.push_notifications_allowed))
    }

    @Test
    fun `preferences store defaults and persists push notification toggles`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = AccountPreferencesStore(context)

        assertFalse(store.pushNotificationsEnabled.value)
        assertTrue(store.notifyCreatorsEnabled.value)
        assertTrue(store.notifyInteractionsEnabled.value)
        assertTrue(store.notifyShortsEnabled.value)
        assertFalse(store.notificationPromptDismissed.value)

        store.setPushNotificationsEnabled(true)
        store.setNotifyCreatorsEnabled(false)
        store.setNotifyInteractionsEnabled(false)
        store.setNotifyShortsEnabled(false)
        store.dismissNotificationPrompt()

        val reloaded = AccountPreferencesStore(context)
        assertTrue(reloaded.pushNotificationsEnabled.value)
        assertFalse(reloaded.notifyCreatorsEnabled.value)
        assertFalse(reloaded.notifyInteractionsEnabled.value)
        assertFalse(reloaded.notifyShortsEnabled.value)
        assertTrue(reloaded.notificationPromptDismissed.value)
    }

    @Test
    fun `ensureChannels registers activity and creators channels`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        PixgramNotificationManager.ensureChannels(context)

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        assertNotNull(manager.getNotificationChannel(PixgramNotificationManager.CHANNEL_ACTIVITY))
        assertNotNull(manager.getNotificationChannel(PixgramNotificationManager.CHANNEL_CREATORS))
    }
}
