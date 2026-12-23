package com.ringsound.app.lx

import android.content.Context
import android.os.Handler
import android.os.HandlerThread
import com.ringsound.app.data.Http
import com.ringsound.app.data.Song
import com.whl.quickjs.wrapper.JSCallFunction
import com.whl.quickjs.wrapper.JSFunction
import com.whl.quickjs.wrapper.JSObject
import com.whl.quickjs.wrapper.QuickJSContext
import com.whl.quickjs.android.QuickJSLoader
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference

data class LxInitResult(
    val platforms: List<String>,
    val qualities: Map<String, List<String>>,
    val actions: Map<String, List<String>>,
)

class LxRuntime(private val context: Context) {
    private val thread = HandlerThread("lx-js").apply { start() }
    private val handler = Handler(thread.looper)
    private var js: QuickJSContext? = null
    private val httpCalls = ConcurrentHashMap<Int, okhttp3.Call>()
    @Volatile private var initedJson: String? = null
    @Volatile private var initError: String? = null
    @Volatile var updateAlert: String = ""
        private set
    @Volatile var loadedSourceId: String? = null
        private set

    init {
        QuickJSLoader.init()
    }

    fun load(sourceId: String, script: String, header: LxScriptHeader): LxInitResult {
        val latch = CountDownLatch(1)
        val result = AtomicReference<LxInitResult>()
        val error = AtomicReference<String>()
        handler.post {
            try {
                destroyContext()
                initedJson = null
                initError = null
                updateAlert = ""
                val runtime = QuickJSContext.create()
                runtime.setMaxStackSize(1024 * 1024)
                runtime.setMemoryLimit(32 * 1024 * 1024)
                bindNative(runtime)
                val info = JSONObject()
                    .put("name", header.name)
                    .put("description", header.description)
                    .put("version", header.version)
                    .put("author", header.author)
                    .put("homepage", header.homepage)
                    .put("rawScript", script.take(200_000))
                runtime.evaluate("globalThis.__rsScriptInfo = ${info};")
                val bootstrap = context.assets.open("lx_bootstrap.js").bufferedReader().use { it.readText() }
                runtime.evaluate(bootstrap, "lx_bootstrap.js")
                runtime.evaluate(script, "user-source.js")
                js = runtime
                loadedSourceId = sourceId
                val deadline = System.currentTimeMillis() + 12_000
                while (initedJson == null && initError == null && System.currentTimeMillis() < deadline) {
                    pump(runtime)
                    Thread.sleep(20)
                }
                val payload = initedJson ?: error(initError ?: "脚本初始化超时，未发送 inited")
                result.set(parseInit(payload))
            } catch (t: Throwable) {
                error.set(t.message ?: t.javaClass.simpleName)
                destroyContext()
            } finally {
                latch.countDown()
            }
        }
        if (!latch.await(20, TimeUnit.SECONDS)) error("音源脚本加载超时")
        error.get()?.let { throw IllegalStateException(it) }
        return result.get() ?: throw IllegalStateException("音源脚本加载失败")
    }

    fun musicUrl(song: Song, quality: String): String {
        val value = invoke(song, "musicUrl", quality)
        val url = value?.toString().orEmpty()
        if (!url.startsWith("http")) error("音源没有返回可用的播放地址")
        return url
    }

    fun lyric(song: Song): String {
        val value = invoke(song, "lyric", null) ?: return ""
        return when (value) {
            is JSONObject -> value.optString("lyric")
            is Map<*, *> -> value["lyric"]?.toString().orEmpty()
            else -> value.toString()
        }
    }

    fun pic(song: Song): String {
        val value = invoke(song, "pic", null) ?: return ""
        return value.toString()
    }

    fun unload() {
        val latch = CountDownLatch(1)
        handler.post {
            destroyContext()
            latch.countDown()
        }
        latch.await(3, TimeUnit.SECONDS)
    }

    private fun invoke(song: Song, action: String, quality: String?): Any? {
        val latch = CountDownLatch(1)
        val result = AtomicReference<Any?>()
        val error = AtomicReference<String>()
        handler.post {
            try {
                val runtime = js ?: error("音源脚本尚未加载")
                val musicInfo = musicInfoJson(song)
                val info = JSONObject().put("musicInfo", musicInfo)
                if (action == "musicUrl") info.put("type", quality ?: "128k")
                val payload = JSONObject()
                    .put("source", song.platform.ifBlank { "kw" })
                    .put("action", action)
                    .put("info", info)
                runtime.evaluate("globalThis.__rsPending = true; globalThis.__rsDone = null; globalThis.__rsFail = null;")
                val invokeFn = runtime.globalObject.getJSFunction("__rsInvoke")
                val promise = invokeFn.call(payload.toString())
                invokeFn.release()
                if (promise is JSObject) {
                    attachPromise(runtime, promise)
                } else {
                    runtime.evaluate(
                        "globalThis.__rsDone = ${JSONObject.quote(promise?.toString() ?: "")}; globalThis.__rsPending = false;",
                    )
                }
                val deadline = System.currentTimeMillis() + 20_000
                var done: String? = null
                var fail: String? = null
                while (System.currentTimeMillis() < deadline) {
                    pump(runtime)
                    done = runtime.evaluate("globalThis.__rsDone == null ? '' : JSON.stringify(globalThis.__rsDone)") as? String
                    fail = runtime.evaluate("globalThis.__rsFail == null ? '' : String(globalThis.__rsFail)") as? String
                    if (!done.isNullOrEmpty() || !fail.isNullOrEmpty()) break
                    val pending = runtime.evaluate("globalThis.__rsPending === true")
                    if (pending == false && done.isNullOrEmpty() && fail.isNullOrEmpty()) {
                        // still waiting for promise settlement
                    }
                    Thread.sleep(15)
                }
                if (!fail.isNullOrEmpty()) error(fail)
                if (done.isNullOrEmpty()) error("音源请求超时")
                result.set(decodeJsonValue(done!!))
            } catch (t: Throwable) {
                error.set(t.message ?: "音源请求失败")
            } finally {
                latch.countDown()
            }
        }
        if (!latch.await(25, TimeUnit.SECONDS)) throw IllegalStateException("音源请求超时")
        error.get()?.let { throw IllegalStateException(it) }
        return result.get()
    }

    private fun attachPromise(runtime: QuickJSContext, promise: JSObject) {
        val then = promise.getJSFunction("then")
        then.call(
            JSCallFunction { args ->
                val value = args.firstOrNull()
                val encoded = encodeJs(runtime, value)
                runtime.evaluate("globalThis.__rsDone = $encoded; globalThis.__rsPending = false;")
                null
            },
            JSCallFunction { args ->
                val message = args.firstOrNull()?.toString() ?: "failed"
                runtime.evaluate(
                    "globalThis.__rsFail = ${JSONObject.quote(message)}; globalThis.__rsPending = false;",
                )
                null
            },
        )
        then.release()
        promise.release()
    }

    private fun encodeJs(runtime: QuickJSContext, value: Any?): String {
        return when (value) {
            null -> "null"
            is String -> JSONObject.quote(value)
            is Number, is Boolean -> value.toString()
            is JSObject -> runtime.stringify(value)
            else -> JSONObject.quote(value.toString())
        }
    }

    private fun decodeJsonValue(raw: String): Any? {
        val text = raw.trim()
        if (text == "null" || text.isEmpty()) return null
        return try {
            when {
                text.startsWith("{") -> JSONObject(text)
                text.startsWith("[") -> JSONArray(text)
                text.startsWith("\"") -> JSONObject("{\"v\":$text}").getString("v")
                else -> text
            }
        } catch (_: Exception) {
            text.trim('"')
        }
    }

    private fun musicInfoJson(song: Song): JSONObject {
        val obj = JSONObject()
            .put("name", song.title)
            .put("singer", song.artist)
            .put("albumName", song.album)
            .put("albumId", song.albumId)
            .put("songmid", song.songmid.ifBlank { song.id })
            .put("source", song.platform)
            .put("interval", formatInterval(song.durationMs))
            .put("img", song.coverUri)
        if (song.hash.isNotBlank()) obj.put("hash", song.hash)
        if (song.copyrightId.isNotBlank()) obj.put("copyrightId", song.copyrightId)
        if (song.mediaMid.isNotBlank()) obj.put("strMediaMid", song.mediaMid)
        if (song.songId.isNotBlank()) obj.put("songId", song.songId)
        obj.put("types", JSONArray())
        obj.put("_types", JSONObject())
        obj.put("typeUrl", JSONObject())
        return obj
    }

    private fun formatInterval(ms: Long): String {
        if (ms <= 0) return ""
        val total = (ms / 1000).toInt()
        return "%02d:%02d".format(total / 60, total % 60)
    }

    private fun bindNative(runtime: QuickJSContext) {
        val nativeObj = runtime.createNewJSObject()
        nativeObj.setProperty("http", JSCallFunction { args ->
            val id = (args.getOrNull(0) as? Number)?.toInt() ?: return@JSCallFunction null
            val url = args.getOrNull(1)?.toString().orEmpty()
            val options = args.getOrNull(2)?.toString().orEmpty()
            Thread {
                try {
                    val opt = JSONObject(options.ifBlank { "{}" })
                    val headers = mutableMapOf<String, String>()
                    opt.optJSONObject("headers")?.let { h ->
                        h.keys().forEach { headers[it] = h.optString(it) }
                    }
                    val resp = Http.executeLx(
                        url = url,
                        method = opt.optString("method", "get"),
                        headers = headers,
                        body = jsonValue(opt, "body"),
                        form = jsonValue(opt, "form"),
                        formData = jsonValue(opt, "formData"),
                        timeoutMs = opt.optInt("timeout"),
                    )
                    val bodyJson = when (val body = resp.body) {
                        is JSONObject, is JSONArray -> body.toString()
                        else -> JSONObject.quote(resp.rawBody)
                    }
                    val respJson = JSONObject()
                        .put("statusCode", resp.statusCode)
                        .put("statusMessage", resp.statusMessage)
                        .put("headers", JSONObject(resp.headers as Map<*, *>))
                        .put("body", if (resp.body is JSONObject || resp.body is JSONArray) resp.body else resp.rawBody)
                    handler.post {
                        val current = js ?: return@post
                        current.evaluate(
                            "globalThis.__rsDispatchHttp($id, null, ${JSONObject.quote(respJson.toString())});",
                        )
                        pump(current)
                    }
                    // bodyJson kept to ensure parse path stays referenced
                    bodyJson.length
                } catch (t: Throwable) {
                    handler.post {
                        val current = js ?: return@post
                        current.evaluate(
                            "globalThis.__rsDispatchHttp($id, ${JSONObject.quote(t.message ?: "request failed")}, null);",
                        )
                        pump(current)
                    }
                }
            }.start()
            null
        })
        nativeObj.setProperty("cancel", JSCallFunction { args ->
            val id = (args.getOrNull(0) as? Number)?.toInt() ?: return@JSCallFunction null
            httpCalls.remove(id)?.cancel()
            null
        })
        nativeObj.setProperty("onInited", JSCallFunction { args ->
            initedJson = args.getOrNull(0)?.toString()
            null
        })
        nativeObj.setProperty("onUpdateAlert", JSCallFunction { args ->
            updateAlert = args.getOrNull(0)?.toString().orEmpty()
            null
        })
        nativeObj.setProperty("md5", JSCallFunction { args -> LxCrypto.md5(args.getOrNull(0)?.toString().orEmpty()) })
        nativeObj.setProperty("randomBytes", JSCallFunction { args ->
            LxCrypto.randomBytes((args.getOrNull(0) as? Number)?.toInt() ?: 0)
        })
        nativeObj.setProperty("aesEncrypt", JSCallFunction { args ->
            LxCrypto.aesEncrypt(
                args.getOrNull(0)?.toString().orEmpty(),
                args.getOrNull(1)?.toString().orEmpty(),
                args.getOrNull(2)?.toString().orEmpty(),
                args.getOrNull(3)?.toString().orEmpty(),
            )
        })
        nativeObj.setProperty("rsaEncrypt", JSCallFunction { args ->
            LxCrypto.rsaEncrypt(args.getOrNull(0)?.toString().orEmpty(), args.getOrNull(1)?.toString().orEmpty())
        })
        nativeObj.setProperty("inflate", JSCallFunction { args -> LxCrypto.inflate(args.getOrNull(0)?.toString().orEmpty()) })
        nativeObj.setProperty("deflate", JSCallFunction { args -> LxCrypto.deflate(args.getOrNull(0)?.toString().orEmpty()) })
        nativeObj.setProperty("strToB64", JSCallFunction { args ->
            LxCrypto.strToB64(args.getOrNull(0)?.toString().orEmpty(), args.getOrNull(1)?.toString() ?: "utf8")
        })
        nativeObj.setProperty("b64ToBin", JSCallFunction { args -> LxCrypto.b64ToBin(args.getOrNull(0)?.toString().orEmpty()) })
        nativeObj.setProperty("binToB64", JSCallFunction { args -> LxCrypto.binToB64(args.getOrNull(0)?.toString().orEmpty()) })
        nativeObj.setProperty("bytesToStr", JSCallFunction { args ->
            LxCrypto.bytesToStr(args.getOrNull(0)?.toString().orEmpty(), args.getOrNull(1)?.toString() ?: "utf8")
        })
        runtime.globalObject.setProperty("__rsNative", nativeObj)
        nativeObj.release()
    }

    private fun jsonValue(obj: JSONObject, key: String): Any? {
        if (!obj.has(key) || obj.isNull(key)) return null
        return obj.get(key)
    }

    private fun pump(runtime: QuickJSContext) {
        try {
            runtime.evaluate("void 0")
        } catch (_: Throwable) {
        }
    }

    private fun parseInit(payload: String): LxInitResult {
        val root = JSONObject(payload)
        val sources = root.optJSONObject("sources") ?: JSONObject()
        val platforms = mutableListOf<String>()
        val qualities = mutableMapOf<String, List<String>>()
        val actions = mutableMapOf<String, List<String>>()
        sources.keys().forEach { key ->
            val item = sources.optJSONObject(key) ?: return@forEach
            platforms += key
            qualities[key] = item.optJSONArray("qualitys").toStringList()
            actions[key] = item.optJSONArray("actions").toStringList()
        }
        return LxInitResult(platforms, qualities, actions)
    }

    private fun JSONArray?.toStringList(): List<String> {
        if (this == null) return emptyList()
        return buildList {
            for (i in 0 until length()) add(optString(i))
        }
    }

    private fun destroyContext() {
        httpCalls.values.forEach { it.cancel() }
        httpCalls.clear()
        try {
            js?.destroy()
        } catch (_: Throwable) {
        }
        js = null
        loadedSourceId = null
    }
}
