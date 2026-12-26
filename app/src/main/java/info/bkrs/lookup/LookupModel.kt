package info.bkrs.lookup

import android.app.Application
import android.net.Uri
import androidx.compose.runtime.*
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.chinese.ChineseTextRecognizerOptions
import kotlinx.coroutines.*
import java.io.File

class LookupModel(app: Application) : AndroidViewModel(app) {
    var field by mutableStateOf(TextFieldValue())
    var result by mutableStateOf("")
    var message by mutableStateOf("")
    var busy by mutableStateOf(false)
    var focus by mutableIntStateOf(0)
    private var generation = 0

    fun edit(value: TextFieldValue) {
        field = value
        message = ""
    }

    fun reset(text: String = "") {
        generation++
        busy = false
        result = ""
        edit(TextFieldValue(text, TextRange(text.length)))
    }

    fun submit() {
        val word = query(field.text, field.selection.start, field.selection.end)
        when {
            word.isBlank() -> message = "Введите слово"
            word.tooLong() -> message = "Выделите фрагмент до $MAX_QUERY знаков"
            else -> {
                result = word
                message = ""
            }
        }
    }

    fun recognize(uri: Uri, photo: File? = null) {
        reset()
        busy = true
        val id = generation
        viewModelScope.launch {
            try {
                val image = withContext(Dispatchers.IO) {
                    InputImage.fromFilePath(getApplication(), uri)
                }
                val reader = TextRecognition.getClient(ChineseTextRecognizerOptions.Builder().build())
                try {
                    val text = withContext(Dispatchers.IO) {
                        hanOnly(com.google.android.gms.tasks.Tasks.await(reader.process(image)).text)
                    }
                    if (generation == id) {
                        edit(TextFieldValue(text, TextRange(text.length)))
                        message = when {
                            text.isEmpty() -> "Иероглифы не найдены. Попробуйте другое фото."
                            text.tooLong() -> "Выделите фрагмент до $MAX_QUERY знаков"
                            else -> "Проверьте текст и нажмите на лупу"
                        }
                    }
                } finally {
                    reader.close()
                }
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                if (generation == id) message = "Не удалось прочитать изображение"
            } finally {
                photo?.delete()
                if (generation == id) busy = false
            }
        }
    }
}
