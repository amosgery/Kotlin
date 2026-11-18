package com.example.visualtaskmgr.service

import com.example.visualtaskmgr.BuildConfig
import com.google.ai.client.generativeai.GenerativeModel
import kotlinx.coroutines.runBlocking

class GeminiService {

    /**
     * Generates a list of actionable subtasks for a given task title and description using Gemini AI.
     */
    fun generateSubtasks(
        taskTitle: String,
        taskDescription: String,
        onSuccess: (List<String>) -> Unit,
        onError: (String) -> Unit
    ) {
        Thread {
            try {
                val model = GenerativeModel(
                    modelName = "gemini-2.5-flash",
                    apiKey = BuildConfig.GEMINI_API_KEY
                )

                val prompt = """
                    אנא פרק את המשימה המורכבת הבאה ל-3 עד 5 משימות משנה קצרות, ברורות ומעשיות בעברית.
                    
                    שם המשימה: "$taskTitle"
                    תיאור המשימה: "$taskDescription"
                    
                    החזר אך ורק שורה עבור כל משימת משנה, ללא מספרים, ללא בולטים וללא כותרות נוספות.
                """.trimIndent()

                val response = runBlocking { model.generateContent(prompt) }
                val text = response.text ?: ""

                val subtasks = text.lines()
                    .map { it.replace(Regex("^[-*•\\d.\\s]+"), "").trim() }
                    .filter { it.isNotBlank() }

                if (subtasks.isNotEmpty()) {
                    onSuccess(subtasks)
                } else {
                    onError("לא התקבלו משימות משנה מ-Gemini")
                }
            } catch (e: Exception) {
                onError(e.localizedMessage ?: "שגיאה בתקשורת מול Gemini")
            }
        }.start()
    }
}
