package com.nexus.visionos.nativeapps

import android.content.ContentProvider
import android.content.ContentValues
import android.net.Uri
import android.os.Binder
import android.os.Bundle

/**
 * The one door through which the helper hands itself to Nexus. The manifest guards it with a
 * permission ordinary apps cannot hold, and [NativeLink.serverArrived] checks the caller and token.
 */
class ServerLinkProvider : ContentProvider() {
    override fun call(method: String, arg: String?, extras: Bundle?): Bundle? {
        if (method != "helper" || arg == null) return null
        val helper = extras?.getBinder("helper") ?: return null
        val lifeline = NativeLink.serverArrived(arg, helper, Binder.getCallingUid()) ?: return null
        return Bundle().apply { putBinder("lifeline", lifeline) }
    }

    override fun onCreate() = true
    override fun query(uri: Uri, projection: Array<out String>?, selection: String?, args: Array<out String>?, sort: String?) = null
    override fun getType(uri: Uri): String? = null
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, selection: String?, args: Array<out String>?) = 0
    override fun update(uri: Uri, values: ContentValues?, selection: String?, args: Array<out String>?) = 0
}
