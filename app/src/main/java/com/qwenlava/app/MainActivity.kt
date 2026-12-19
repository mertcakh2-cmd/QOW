package com.qwenlava.app

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.webkit.*

class MainActivity : Activity() {
    private lateinit var web: WebView
    private var chooser: ValueCallback<Array<Uri>>? = null

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        window.setDecorFitsSystemWindows(true)
        web = WebView(this)
        web.settings.apply {
            javaScriptEnabled = true; domStorageEnabled = true
            allowFileAccess = true
            @Suppress("DEPRECATION") allowUniversalAccessFromFileURLs = true
            mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
        }
        web.setBackgroundColor(0xFF140400.toInt())
        web.webChromeClient = object : WebChromeClient() {
            override fun onShowFileChooser(v: WebView, cb: ValueCallback<Array<Uri>>, p: FileChooserParams): Boolean {
                chooser?.onReceiveValue(null); chooser = cb
                startActivityForResult(p.createIntent(), 7); return true
            }
        }
        web.loadUrl("file:///android_asset/index.html")
        setContentView(web)
    }
    @Deprecated("x") override fun onActivityResult(r: Int, c: Int, d: Intent?) {
        if (r == 7) { chooser?.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(c, d)); chooser = null }
    }
    @Deprecated("x") override fun onBackPressed() { web.evaluateJavascript("window.goBack&&goBack()") { if (it != "true") super.onBackPressed() } }
}
