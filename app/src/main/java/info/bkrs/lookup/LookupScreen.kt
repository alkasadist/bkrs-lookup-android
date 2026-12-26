package info.bkrs.lookup

import android.content.Intent
import android.net.Uri
import android.webkit.*
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.focus.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.*
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.*
import androidx.compose.ui.viewinterop.AndroidView

private val ink = Color(0xFF26231F)
private val red = Color(0xFFA33926)
private val paper = Color(0xFFFAF8F3)
private val palette = lightColorScheme(primary = red, surfaceContainerHigh = paper, surface = paper, background = paper,
    onSurface = ink, onBackground = ink, outline = Color(0xFFACA49C))

@Composable
private fun Symbol(id: Int, label: String, click: () -> Unit) {
    IconButton(onClick = click) { Icon(painterResource(id), label) }
}

@Composable
fun LookupScreen(
    model: LookupModel, camera: () -> Unit, gallery: () -> Unit,
    enabled: Boolean, blocked: Boolean, toggle: (Boolean) -> Unit, systemSettings: () -> Unit
) {
    val focus = LocalFocusManager.current
    val requester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    var settings by rememberSaveable { mutableStateOf(false) }
    val submit = {
        model.submit()
        if (model.message.isEmpty()) focus.clearFocus()
    }
    LaunchedEffect(model.focus) {
        if (model.focus > 0) {
            settings = false
            requester.requestFocus()
            keyboard?.show()
        }
    }
    LaunchedEffect(model.result, model.busy) {
        if (model.result.isNotEmpty() || model.busy) {
            settings = false
            focus.clearFocus()
        }
    }
    MaterialTheme(colorScheme = palette) {
        Surface(Modifier.fillMaxSize()) {
            Column(Modifier.safeDrawingPadding().imePadding()) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Icon(painterResource(R.drawable.book), null,
                        Modifier.size(36.dp).background(red, RoundedCornerShape(11.dp)).padding(5.dp), Color.White)
                    Text("BKRS Lookup", Modifier.padding(start = 10.dp).weight(1f),
                        fontSize = 21.sp, fontWeight = FontWeight.Bold)
                    Symbol(R.drawable.settings, "Настройки") { settings = true }
                }
                OutlinedTextField(
                    value = model.field, onValueChange = model::edit,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).focusRequester(requester),
                    placeholder = { Text("Введите слово") },
                    maxLines = 3, enabled = !model.busy,
                    shape = RoundedCornerShape(18.dp),
                    textStyle = LocalTextStyle.current.copy(fontSize = 20.sp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { submit() }),
                    trailingIcon = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (model.field.text.isNotEmpty()) Symbol(R.drawable.clear, "Очистить") {
                                model.reset()
                                model.focus++
                            }
                            FilledIconButton(onClick = submit, enabled = !model.busy) {
                                Icon(painterResource(R.drawable.search_icon), "Найти")
                            }
                        }
                    }
                )
                Row(Modifier.padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = camera) {
                        Icon(painterResource(R.drawable.camera), null)
                        Text("Камера", Modifier.padding(start = 6.dp))
                    }
                    TextButton(onClick = gallery) {
                        Icon(painterResource(R.drawable.gallery), null)
                        Text("Галерея", Modifier.padding(start = 6.dp))
                    }
                }
                if (model.message.isNotEmpty() || model.busy) {
                    Text(if (model.busy) "Распознаём иероглифы…" else model.message,
                        Modifier.padding(start = 20.dp, end = 20.dp, bottom = 10.dp), color = red)
                }
                if (model.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                if (model.result.isNotEmpty()) {
                    key(model.result) { Article(model.result) }
                } else if (!model.busy && model.field.text.isEmpty()) {
                    Column(Modifier.verticalScroll(rememberScrollState()).padding(20.dp)) {
                        Text("Попробуйте найти", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                        listOf("学习" to "учиться", "朋友" to "друг", "谢谢" to "спасибо").forEach { (word, hint) ->
                            TextButton(onClick = { model.reset(word); submit() }, modifier = Modifier.fillMaxWidth()) {
                                Text(word, fontSize = 23.sp)
                                Text(hint, Modifier.padding(start = 16.dp).weight(1f), color = ink, fontSize = 16.sp)
                                Icon(painterResource(R.drawable.search_icon), null, Modifier.size(18.dp))
                            }
                            HorizontalDivider()
                        }
                        Spacer(Modifier.height(20.dp))
                        Text("Выделите слово в другом приложении и выберите BKRS или отправьте его через «Поделиться».",
                            color = Color(0xFF65605B), fontSize = 14.sp)
                    }
                }
            }
        }
        if (settings) AlertDialog(
            onDismissRequest = { settings = false },
            title = { Text("Настройки") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Постоянное уведомление", Modifier.weight(1f))
                        Switch(enabled, toggle)
                    }
                    if (enabled && blocked) {
                        Text("Android блокирует уведомления.")
                        TextButton(onClick = systemSettings) { Text("Разрешить в системе") }
                    }
                    Text("Нажмите на уведомление, чтобы открыть поиск.")
                    Spacer(Modifier.height(18.dp))
                    Text("В редакторе быстрых настроек добавьте плитку BKRS. Виджеты доступны в меню главного экрана.")
                    Spacer(Modifier.height(18.dp))
                    Text("Фото распознаются на устройстве. Текст запроса отправляется на bkrs.info.")
                }
            },
            confirmButton = { TextButton(onClick = { settings = false }) { Text("Готово") } }
        )
    }
}

@Suppress("SetJavaScriptEnabled")
@Composable
private fun Article(word: String) {
    val context = LocalContext.current
    val url = "https://bkrs.info/slovo.php?ch=" + Uri.encode(word)
    val isolate = remember { context.assets.open("article.js").bufferedReader().use { it.readText() } }
    var loading by remember { mutableStateOf(true) }
    var failed by remember { mutableStateOf(false) }
    var back by remember { mutableStateOf(false) }
    var browser by remember { mutableStateOf<WebView?>(null) }
    BackHandler(back) { browser?.goBack() }
    Box(Modifier.fillMaxSize()) {
        AndroidView(modifier = Modifier.fillMaxSize(), factory = { ctx ->
            WebView(ctx).apply {
                browser = this
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.allowFileAccess = false
                settings.allowContentAccess = false
                settings.useWideViewPort = true
                settings.builtInZoomControls = true
                settings.displayZoomControls = false
                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                        val uri = request.url
                        if (!request.isForMainFrame || (uri.scheme == "https" &&
                            (uri.host == "bkrs.info" || uri.host?.endsWith(".bkrs.info") == true))) return false
                        if (uri.scheme in listOf("https", "http")) {
                            runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, uri)) }
                        }
                        return true
                    }

                    override fun onPageStarted(view: WebView, url: String, icon: android.graphics.Bitmap?) {
                        loading = true
                        failed = false
                    }

                    override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
                        if (request.isForMainFrame) failed = true
                    }

                    override fun onPageFinished(view: WebView, url: String) {
                        view.evaluateJavascript(isolate, null)
                        loading = false
                        back = view.canGoBack()
                    }
                }
                loadUrl(url)
            }
        }, onRelease = { it.destroy() })
        if (loading) LinearProgressIndicator(Modifier.fillMaxWidth())
        if (failed) Column(Modifier.fillMaxSize().background(paper).padding(24.dp)) {
            Text("Не удалось загрузить статью. Проверьте подключение к интернету.")
            TextButton(onClick = { browser?.loadUrl(url) }) { Text("Повторить") }
        }
    }
}
