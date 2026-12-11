package com.example.python

import android.annotation.SuppressLint
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Base64
import android.webkit.JavascriptInterface
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

class PyodideRunner(context: Context) {
  private val appContext = context.applicationContext
  private val mainHandler = Handler(Looper.getMainLooper())
  private val executionMutex = Mutex()
  private val requestCounter = AtomicInteger(0)
  private val pendingRequests = ConcurrentHashMap<Int, CompletableDeferred<PythonExecutionResult>>()

  private val _engineState = MutableStateFlow<PythonEngineState>(PythonEngineState.Loading)
  val engineState: StateFlow<PythonEngineState> = _engineState.asStateFlow()

  private var webView: WebView? = null
  private var isDestroyed = false

  init {
    mainHandler.post { initWebView() }
  }

  @SuppressLint("SetJavaScriptEnabled")
  private fun initWebView() {
    if (isDestroyed) return
    val wv =
      WebView(appContext).apply {
        settings.javaScriptEnabled = true
        settings.domStorageEnabled = true
        settings.cacheMode = WebSettings.LOAD_DEFAULT
        addJavascriptInterface(PyBridge(), "AndroidPyBridge")
        webViewClient =
          object : WebViewClient() {
            override fun onReceivedError(
              view: WebView?,
              request: WebResourceRequest?,
              error: WebResourceError?,
            ) {
              if (request?.isForMainFrame == true) {
                _engineState.value =
                  PythonEngineState.Error(
                    error?.description?.toString() ?: "Unable to load Python runtime"
                  )
              }
            }
          }
      }
    webView = wv
    loadPyodideHarness(wv)
  }

  fun reload() {
    mainHandler.post {
      if (isDestroyed) return@post
      _engineState.value = PythonEngineState.Loading
      val wv = webView
      if (wv == null) {
        initWebView()
      } else {
        loadPyodideHarness(wv)
      }
    }
  }

  private fun loadPyodideHarness(wv: WebView) {
    wv.loadDataWithBaseURL(
      "https://localhost/",
      PYODIDE_HARNESS_HTML,
      "text/html",
      "UTF-8",
      null,
    )
  }

  suspend fun runPython(code: String): PythonExecutionResult =
    executionMutex.withLock {
      if (_engineState.value !is PythonEngineState.Ready) {
        return PythonExecutionResult(
          output = "Python runtime is not ready yet. Check your connection or tap Retry.",
          isError = true,
          durationMs = 0L,
        )
      }

      val requestId = requestCounter.incrementAndGet()
      val deferred = CompletableDeferred<PythonExecutionResult>()
      pendingRequests[requestId] = deferred

      val encoded = Base64.encodeToString(code.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
      val startedAt = System.currentTimeMillis()

      withContext(Dispatchers.Main) {
        val wv = webView
        if (wv == null || isDestroyed) {
          pendingRequests.remove(requestId)
          deferred.complete(
            PythonExecutionResult(
              output = "Python runtime is unavailable.",
              isError = true,
              durationMs = 0L,
            )
          )
        } else {
          wv.evaluateJavascript("window.execPythonCode($requestId, '$encoded');", null)
        }
      }

      val result =
        withTimeoutOrNull(45_000L) { deferred.await() }
          ?: run {
            pendingRequests.remove(requestId)
            PythonExecutionResult(
              output = "Execution timed out after 45 seconds.",
              isError = true,
              durationMs = System.currentTimeMillis() - startedAt,
            )
          }

      result.copy(durationMs = System.currentTimeMillis() - startedAt)
    }

  fun destroy() {
    isDestroyed = true
    pendingRequests.values.forEach {
      it.complete(PythonExecutionResult("Python runtime closed.", true, 0L))
    }
    pendingRequests.clear()
    mainHandler.post {
      webView?.destroy()
      webView = null
    }
  }

  private inner class PyBridge {
    @JavascriptInterface
    fun onPyodideReady() {
      _engineState.value = PythonEngineState.Ready
    }

    @JavascriptInterface
    fun onPyodideError(message: String) {
      _engineState.value = PythonEngineState.Error(message.ifBlank { "Network error loading Python" })
    }

    @JavascriptInterface
    fun onExecutionComplete(requestId: Int, output: String, isError: Boolean) {
      val deferred = pendingRequests.remove(requestId) ?: return
      deferred.complete(
        PythonExecutionResult(
          output = output,
          isError = isError,
          durationMs = 0L,
        )
      )
    }
  }

  companion object {
    private val PYODIDE_HARNESS_HTML =
      """
      <!DOCTYPE html>
      <html>
      <head>
        <meta charset="UTF-8" />
        <script src="https://cdn.jsdelivr.net/pyodide/v0.26.4/full/pyodide.js"></script>
      </head>
      <body>
        <script>
          let pyodideInstance = null;

          async function initPyodide() {
            try {
              if (typeof loadPyodide !== 'function') {
                throw new Error('Pyodide script failed to load. Check internet connection.');
              }
              pyodideInstance = await loadPyodide();
              AndroidPyBridge.onPyodideReady();
            } catch (e) {
              AndroidPyBridge.onPyodideError(String(e && e.message ? e.message : e));
            }
          }

          function decodeBase64Utf8(b64) {
            const binary = atob(b64);
            const bytes = new Uint8Array(binary.length);
            for (let i = 0; i < binary.length; i++) {
              bytes[i] = binary.charCodeAt(i);
            }
            return new TextDecoder('utf-8').decode(bytes);
          }

          window.execPythonCode = async function(requestId, base64Code) {
            if (!pyodideInstance) {
              AndroidPyBridge.onExecutionComplete(requestId, 'Python is not loaded yet.', true);
              return;
            }
            const stdoutLines = [];
            const stderrLines = [];
            try {
              pyodideInstance.setStdout({
                batched: (text) => { stdoutLines.push(text); }
              });
              pyodideInstance.setStderr({
                batched: (text) => { stderrLines.push(text); }
              });
              const code = decodeBase64Utf8(base64Code);
              const result = await pyodideInstance.runPythonAsync(code);
              let combined = stdoutLines.join('\n');
              if (stderrLines.length > 0) {
                combined = combined ? (combined + '\n' + stderrLines.join('\n')) : stderrLines.join('\n');
              }
              if (!combined && result !== undefined && result !== null) {
                combined = String(result);
              }
              AndroidPyBridge.onExecutionComplete(requestId, combined, false);
            } catch (err) {
              let errText = String(err);
              if (stdoutLines.length > 0) {
                errText = stdoutLines.join('\n') + '\n' + errText;
              }
              AndroidPyBridge.onExecutionComplete(requestId, errText, true);
            }
          };

          initPyodide();
        </script>
      </body>
      </html>
      """.trimIndent()
  }
}
