package com.qwenlava.app

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.webkit.*
import com.google.mediapipe.tasks.genai.llminference.LlmInference
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.*

class MainActivity : Activity() {
    private lateinit var web: WebView
    private var chooser: ValueCallback<Array<Uri>>? = null
    private val io = Executors.newCachedThreadPool()
    private val gen = Executors.newSingleThreadExecutor()
    private val paused = ConcurrentHashMap<String, Boolean>()
    private var engine: LlmInference? = null
    private var engineId: String? = null
    @Volatile private var stop = false
    @Volatile private var sink: ((String, Boolean) -> Unit)? = null

    private fun js(s: String) = runOnUiThread { web.evaluateJavascript(s, null) }
    private fun q(s: String) = JSONObject.quote(s)
    private fun model(id: String) = File(filesDir, "models/$id.task")

    inner class Bridge {
        @JavascriptInterface fun has(id: String) = model(id).exists()
        @JavascriptInterface fun remove(id: String) {
            model(id).delete(); File(filesDir, "models/$id.task.part").delete()
            if (engineId == id) { engine?.close(); engine = null; engineId = null }
        }
        @JavascriptInterface fun cancel(id: String) { paused[id] = true }
        @JavascriptInterface fun download(id: String, url: String) { paused[id] = false; io.execute { download(id, url) } }
        @JavascriptInterface fun stop() { stop = true }
        @JavascriptInterface fun chat(k: Int, id: String, prompt: String) { stop = false; gen.execute { run(k, id, prompt) } }
    }

    private fun download(id: String, url: String) {
        try {
            val dir = File(filesDir, "models"); dir.mkdirs()
            val part = File(dir, "$id.task.part"); var have = part.length()
            val c = URL(url).openConnection() as HttpURLConnection
            c.connectTimeout = 20000; c.readTimeout = 30000
            if (have > 0) c.setRequestProperty("Range", "bytes=$have-")
            val code = c.responseCode
            if (code != 200 && code != 206) throw Exception("Server answered HTTP $code")
            if (code == 200) have = 0
            val total = have + c.contentLengthLong
            var done = have; var last = 0L
            c.inputStream.use { ins ->
                FileOutputStream(part, code == 206).use { out ->
                    val buf = ByteArray(65536)
                    while (true) {
                        if (paused[id] == true) { js("nDone(${q(id)},false,'Paused. Tap the model to resume.')"); return }
                        val n = ins.read(buf); if (n < 0) break
                        out.write(buf, 0, n); done += n
                        val now = System.currentTimeMillis()
                        if (now - last > 250) { last = now; js("nDl(${q(id)},$done,$total)") }
                    }
                }
            }
            part.renameTo(model(id)); js("nDone(${q(id)},true,'')")
        } catch (e: Exception) { js("nDone(${q(id)},false,${q(e.message ?: "Network error")})") }
    }

    private fun run(k: Int, id: String, prompt: String) {
        try {
            if (engineId != id) {
                engine?.close(); engine = null
                val o = LlmInference.LlmInferenceOptions.builder()
                    .setModelPath(model(id).absolutePath).setMaxTokens(1024)
                    .setResultListener { p, d -> sink?.invoke(p, d) }.build()
                engine = LlmInference.createFromOptions(this, o); engineId = id
            }
            val latch = CountDownLatch(1)
            sink = { p, d -> if (!stop) js("nTok($k,${q(p)})"); if (d) latch.countDown() }
            engine!!.generateResponseAsync(prompt)
            latch.await(10, TimeUnit.MINUTES)
            js("nEnd($k,'')")
        } catch (e: Throwable) { js("nEnd($k,${q(e.message ?: "The model could not start. Try a smaller one.")})") }
    }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        window.setDecorFitsSystemWindows(true)
        web = WebView(this)
        web.settings.apply {
            javaScriptEnabled = true; domStorageEnabled = true; allowFileAccess = true
            @Suppress("DEPRECATION") allowUniversalAccessFromFileURLs = true
            mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
        }
        web.setBackgroundColor(0xFF140400.toInt())
        web.addJavascriptInterface(Bridge(), "QOW")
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
