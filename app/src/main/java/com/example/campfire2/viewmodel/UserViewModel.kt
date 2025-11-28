package com.example.campfire2.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.campfire2.data.User
import com.example.campfire2.repository.UserRepository
import com.example.campfire2.utils.PasswordUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class UserViewModel : ViewModel() {
    private val userRepository = UserRepository()
    
    private val _users = MutableStateFlow<List<User>>(emptyList())
    val users: StateFlow<List<User>> = _users.asStateFlow()
    
    private val _currentUser = MutableStateFlow<User?>(null)
    val currentUser: StateFlow<User?> = _currentUser.asStateFlow()
    
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()
    
    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _successMessage = MutableStateFlow<String?>(null)
    val successMessage: StateFlow<String?> = _successMessage.asStateFlow()

    init {
        fetchUsers()
    }

    fun addUser(username: String, email: String, password: String) {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null

            // Validate password strength before creating user
            val passwordErrors = PasswordUtils.validatePasswordStrength(password)
            if (passwordErrors.isNotEmpty()) {
                _errorMessage.value = "Password requirements not met:\n• ${passwordErrors.joinToString("\n• ")}"
                _isLoading.value = false
                return@launch
            }

            val user = User(
                username = username,
                email = email,
                password = password, // Will be hashed in repository
                createdAt = System.currentTimeMillis()
            )
            
            val result = userRepository.registerUser(user)
            result.onSuccess {
                _successMessage.value = "Account created successfully with secure password"
            }.onFailure { exception ->
                _errorMessage.value = "Failed to register user: ${exception.message}"
            }
            _isLoading.value = false
        }
    }

    fun fetchUsers() {
        userRepository.getUsers { usersList ->
            _users.value = usersList
        }
    }

    fun updateUser(user: User) {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null

            val result = userRepository.updateUser(user)
            result.onSuccess {
                _currentUser.value = user
                _successMessage.value = "Profile updated successfully"
            }.onFailure { exception ->
                _errorMessage.value = "Failed to update user: ${exception.message}"
            }
            _isLoading.value = false
        }
    }

    fun deleteUser(userId: String) {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null

            val result = userRepository.deleteUser(userId)
            result.onSuccess {
                _currentUser.value = null
                _successMessage.value = "Account deleted successfully"
            }.onFailure { exception ->
                _errorMessage.value = "Failed to delete user: ${exception.message}"
            }
            _isLoading.value = false
        }
    }

    fun loginUser(email: String, password: String, onResult: (Boolean, String?) -> Unit) {
        viewModelScope.launch {
            _isLoading.value = true
            val result = userRepository.loginUser(email, password)
            
            result.onSuccess { user ->
                if (user != null) {
                    _currentUser.value = user
                    onResult(true, null)
                } else {
                    onResult(false, "Invalid email or password")
                }
            }.onFailure { exception ->
                onResult(false, "Login failed: ${exception.message}")
            }
            _isLoading.value = false
        }
    }

    fun clearError() {
        _errorMessage.value = null
    }
    
    fun clearSuccess() {
        _successMessage.value = null
    }

    fun logout() {
        _currentUser.value = null
        _successMessage.value = null
        _errorMessage.value = null
    }

    /**
     * Validate password strength in real-time
     * @param password The password to validate
     * @return List of validation errors, empty if password is strong
     */
    fun validatePassword(password: String): List<String> {
        return PasswordUtils.validatePasswordStrength(password)
    }
}