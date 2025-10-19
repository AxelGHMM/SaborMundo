package com.example.sabormundo.ui

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import com.example.sabormundo.MainActivity
import com.example.sabormundo.R
import com.example.sabormundo.viewmodel.AuthViewModel
import com.google.android.material.textfield.TextInputEditText

class RegisterActivity : AppCompatActivity() {

    private val authViewModel: AuthViewModel by viewModels()
    private lateinit var emailEditText: TextInputEditText
    private lateinit var passwordEditText: TextInputEditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register)

        emailEditText = findViewById(R.id.emailEditText)
        passwordEditText = findViewById(R.id.passwordEditText)
        val registerBtn = findViewById<Button>(R.id.registerButton)

        // Asignamos la lógica de registro a este botón
        registerBtn.setOnClickListener {
            val email = emailEditText.text.toString().trim()
            val pass = passwordEditText.text.toString()

            if (email.isEmpty() || pass.isEmpty()) {
                Toast.makeText(this, "Por favor, llena todos los campos", Toast.LENGTH_SHORT).show()
            } else {
                authViewModel.register(email, pass)
            }
        }

        // Observamos los resultados del ViewModel
        authViewModel.userLiveData.observe(this) { user ->
            if (user != null) {
                // Éxito: Ir a la pantalla principal
                Toast.makeText(this, "¡Registro exitoso!", Toast.LENGTH_SHORT).show()
                val intent = Intent(this, MainActivity::class.java)
                // Limpiamos el historial para que no pueda "volver" al registro
                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                startActivity(intent)
                finish()
            }
        }

        authViewModel.errorLiveData.observe(this) { error ->
            // Muestra el error de Firebase (ej. "contraseña débil", "email ya en uso")
            Toast.makeText(this, error, Toast.LENGTH_LONG).show()
        }
    }
}