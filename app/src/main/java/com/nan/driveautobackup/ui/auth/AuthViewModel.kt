package com.nan.driveautobackup.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.android.gms.auth.api.signin.GoogleSignInAccount
import com.nan.driveautobackup.data.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _user = MutableStateFlow<GoogleSignInAccount?>(null)
    val user: StateFlow<GoogleSignInAccount?> = _user.asStateFlow()

    init {
        checkLoginStatus()
    }

    fun checkLoginStatus() {
        _user.value = authRepository.getSignedInAccount()
    }

    fun handleSignInResult(account: GoogleSignInAccount?) {
        _user.value = account
    }

    fun signOut() {
        viewModelScope.launch {
            authRepository.signOut()
            _user.value = null
        }
    }
}
