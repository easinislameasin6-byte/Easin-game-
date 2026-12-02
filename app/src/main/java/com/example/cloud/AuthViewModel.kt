package com.example.cloud

import android.app.Activity
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AuthUiState(
    val user: FirebaseUser? = null,
    val isLoading: Boolean = false,
    val autoSignInAttempted: Boolean = false,
    val errorMessageBn: String? = null
)

class AuthViewModel(application: Application) : AndroidViewModel(application) {
    private val authRepository = AuthRepository(application.applicationContext)

    private val _uiState = MutableStateFlow(
        AuthUiState(user = authRepository.currentUser())
    )
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            authRepository.observeAuthState().collect { firebaseUser ->
                _uiState.update { it.copy(user = firebaseUser) }
            }
        }
    }

    fun tryAutoSignIn(activity: Activity) {
        if (_uiState.value.autoSignInAttempted || _uiState.value.user != null) return
        _uiState.update { it.copy(autoSignInAttempted = true, isLoading = true, errorMessageBn = null) }
        viewModelScope.launch {
            when (val res = authRepository.attemptAutoSignIn(activity)) {
                is AuthResult.Success -> _uiState.update {
                    it.copy(user = res.user, isLoading = false, errorMessageBn = null)
                }
                AuthResult.NoSavedCredential, AuthResult.Cancelled -> _uiState.update {
                    it.copy(isLoading = false)
                }
                is AuthResult.Failure -> _uiState.update {
                    it.copy(isLoading = false, errorMessageBn = res.messageBn)
                }
            }
        }
    }

    fun signInWithGoogle(activity: Activity) {
        if (_uiState.value.isLoading) return
        _uiState.update { it.copy(isLoading = true, errorMessageBn = null) }
        viewModelScope.launch {
            when (val res = authRepository.signInWithGoogle(activity)) {
                is AuthResult.Success -> _uiState.update {
                    it.copy(user = res.user, isLoading = false, errorMessageBn = null)
                }
                AuthResult.NoSavedCredential, AuthResult.Cancelled -> _uiState.update {
                    it.copy(isLoading = false)
                }
                is AuthResult.Failure -> _uiState.update {
                    it.copy(isLoading = false, errorMessageBn = res.messageBn)
                }
            }
        }
    }

    fun signOut(onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            authRepository.signOut()
            _uiState.update { it.copy(user = null, errorMessageBn = null, isLoading = false) }
            onComplete()
        }
    }
}
