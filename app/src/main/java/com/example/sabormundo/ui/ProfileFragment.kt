package com.example.sabormundo.ui

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView // Import TextView
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels // Si usas ViewModel aquí (aunque no es estrictamente necesario solo para logout)
import com.example.sabormundo.R
import com.example.sabormundo.viewmodel.ProfileViewModel // Importa el ViewModel
import com.google.firebase.auth.FirebaseAuth // Import FirebaseAuth

class ProfileFragment : Fragment() {

    // ViewModel para manejar el logout
    private val profileViewModel: ProfileViewModel by viewModels()
    private val auth = FirebaseAuth.getInstance() // Instancia de FirebaseAuth

    // Referencias a las vistas
    private lateinit var userEmailTextView: TextView
    private lateinit var logoutButton: Button

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        // Infla el layout
        return inflater.inflate(R.layout.fragment_profile, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Vincula las vistas
        userEmailTextView = view.findViewById(R.id.userEmailTextView)
        logoutButton = view.findViewById(R.id.logoutButton)

        // Obtiene el usuario actual
        val currentUser = auth.currentUser

        // Muestra el correo si el usuario está logueado
        if (currentUser != null) {
            userEmailTextView.text = currentUser.email ?: "Correo no disponible"
        } else {
            // Caso improbable si llega aquí sin estar logueado, pero por seguridad:
            userEmailTextView.text = "Modo Invitado"
            // Podrías deshabilitar el botón de logout o cambiar su texto
            logoutButton.isEnabled = false
            logoutButton.text = "Iniciar Sesión"
            logoutButton.setOnClickListener {
                // Redirigir a Login si se presiona en modo invitado
                val intent = Intent(requireContext(), LoginActivity::class.java)
                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                startActivity(intent)
            }
            return // Salir si es invitado, no configurar el listener de logout normal
        }


        // Configura el botón de Cerrar Sesión (solo si está logueado)
        logoutButton.setOnClickListener {
            profileViewModel.logout() // Llama al ViewModel para cerrar sesión

            // Navega a LoginActivity y limpia el historial
            val intent = Intent(requireContext(), LoginActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            requireActivity().finish() // Cierra MainActivity
        }
    }
}