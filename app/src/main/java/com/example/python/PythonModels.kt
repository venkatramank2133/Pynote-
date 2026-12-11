package com.example.python

sealed interface PythonEngineState {
  data object Loading : PythonEngineState
  data object Ready : PythonEngineState
  data class Error(val message: String) : PythonEngineState
}

data class PythonExecutionResult(
  val output: String,
  val isError: Boolean,
  val durationMs: Long,
)
