package com.example.sabormundo.viewmodel

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser

class AuthViewModel : ViewModel() {
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()

    // LiveData para comunicar el resultado a la Activity
    val userLiveData = MutableLiveData<FirebaseUser?>()
    val errorLiveData = MutableLiveData<String>()

    fun register(email: String, pass: String) {
        auth.createUserWithEmailAndPassword(email, pass)
            .addOnSuccessListener {
                userLiveData.value = it.user
            }
            .addOnFailureListener {
                errorLiveData.value = it.message
            }
    }

    fun login(email: String, pass: String) {
        auth.signInWithEmailAndPassword(email, pass)
            .addOnSuccessListener {
                userLiveData.value = it.user
            }
            .addOnFailureListener {
                errorLiveData.value = it.message
            }
    }
}