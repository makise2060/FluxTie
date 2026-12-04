package com.dawn.aurora.arch

interface PartialChange<State : UiState> {
    fun reduce(oldState: State): State
}