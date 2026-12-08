package `in`.solidwork.app

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.ImageButton
import android.widget.ProgressBar
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.google.android.material.button.MaterialButton

class MainActivity : AppCompatActivity() {

    private lateinit var webView: WebView
    private lateinit var swipeRefresh: SwipeRefreshLayout
    private lateinit var progressBar: ProgressBar
    private lateinit var tvOfflineBanner: TextView
    private lateinit var tvHeaderTitle: TextView
    private lateinit var btnSolidWork: MaterialButton
    private lateinit var btnTallyIndia: MaterialButton

    private val urlSolidWork = "https://solidwork.in"
    private val urlTallyIndia = "https://tallyindia.in"
    private var currentBaseUrl = urlSolidWork

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        webView = findViewById(R.id.webView)
        swipeRefresh = findViewById(R.id.swipeRefresh)
        progressBar = findViewById(R.id.progressBar)
        tvOfflineBanner = findViewById(R.id.tvOfflineBanner)
        tvHeaderTitle = findViewById(R.id.tvHeaderTitle)
        btnSolidWork = findViewById(R.id.btnSolidWork)
        btnTallyIndia = findViewById(R.id.btnTallyIndia)
        val btnRefresh: ImageButton = findViewById(R.id.btnRefresh)

        configureWebView()
        updateNetworkState()

        loadSite(urlSolidWork, isSolidWork = true)

        btnSolidWork.setOnClickListener {
            loadSite(urlSolidWork, isSolidWork = true)
        }

        btnTallyIndia.setOnClickListener {
            loadSite(urlTallyIndia, isSolidWork = false)
        }

        btnRefresh.setOnClickListener {
            updateNetworkState()
            webView.reload()
        }

        swipeRefresh.setColorSchemeResources(R.color.sw_orange)
        swipeRefresh.setOnRefreshListener {
            updateNetworkState()
            webView.reload()
        }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (webView.canGoBack()) {
                    webView.goBack()
                } else {
                    finish()
                }
            }
        })
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun configureWebView() {
        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = true
            allowFileAccess = true
            useWideViewPort = true
            loadWithOverviewMode = true
            builtInZoomControls = false
            cacheMode = if (isOnline()) {
                WebSettings.LOAD_DEFAULT
            } else {
                WebSettings.LOAD_CACHE_ELSE_NETWORK
            }
        }

        webView.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                progressBar.visibility = if (newProgress < 100) View.VISIBLE else View.GONE
                progressBar.progress = newProgress
            }
        }

        webView.webViewClient = object : WebViewClient() {
            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                updateNetworkState()
                super.onPageStarted(view, url, favicon)
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                swipeRefresh.isRefreshing = false
                super.onPageFinished(view, url)
            }

            override fun shouldOverrideUrlLoading(
                view: WebView?,
                request: WebResourceRequest?
            ): Boolean {
                val url = request?.url?.toString() ?: return false
                if (url.startsWith("tel:") || url.startsWith("mailto:") || url.startsWith("whatsapp:")) {
                    startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                    return true
                }
                return false
            }

            override fun onReceivedError(
                view: WebView?,
                request: WebResourceRequest?,
                error: WebResourceError?
            ) {
                swipeRefresh.isRefreshing = false
                if (request?.isForMainFrame == true) {
                    val fallbackAsset = if (currentBaseUrl.contains("tallyindia")) {
                        "file:///android_asset/tallyindia/index.html"
                    } else {
                        "file:///android_asset/solidwork/index.html"
                    }
                    view?.loadUrl(fallbackAsset)
                }
            }
        }
    }

    private fun loadSite(url: String, isSolidWork: Boolean) {
        currentBaseUrl = url
        updateNetworkState()

        if (isSolidWork) {
            tvHeaderTitle.text = "Solid Works"
            btnSolidWork.backgroundTintList = ContextCompat.getColorStateList(this, R.color.sw_orange)
            btnTallyIndia.backgroundTintList = ContextCompat.getColorStateList(this, R.color.sw_grey)
        } else {
            tvHeaderTitle.text = "Solid Works • Tally Partner"
            btnTallyIndia.backgroundTintList = ContextCompat.getColorStateList(this, R.color.sw_orange)
            btnSolidWork.backgroundTintList = ContextCompat.getColorStateList(this, R.color.sw_grey)
        }

        webView.loadUrl(url)
    }

    private fun updateNetworkState() {
        val online = isOnline()
        tvOfflineBanner.visibility = if (online) View.GONE else View.VISIBLE
        webView.settings.cacheMode = if (online) {
            WebSettings.LOAD_DEFAULT
        } else {
            WebSettings.LOAD_CACHE_ELSE_NETWORK
        }
    }

    private fun isOnline(): Boolean {
        val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = cm.activeNetwork ?: return false
        val capabilities = cm.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }
}
