package com.example.edgeassistant

import java.io.File

object ModelFileChecker {
    private const val MODEL_PATH = "/data/local/tmp/llm/model.litertlm"

    fun isModelPresent(): Boolean {
        return File(MODEL_PATH).exists()
    }
}