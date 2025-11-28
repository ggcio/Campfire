package com.example.campfire2

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Modifier
import com.example.campfire2.navigation.NavGraph
import com.example.campfire2.ui.theme.Campfire2Theme
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Initialize Firestore
        val db = FirebaseFirestore.getInstance()
        db.collection("test").add(hashMapOf("hello" to "world"))
            .addOnSuccessListener { Log.d("Firestore", "Success!") }
            .addOnFailureListener { e -> Log.d("Firestore", "Error", e) }

        setContent {
            Campfire2Theme {
                Scaffold(modifier = Modifier.fillMaxSize()) {
                    // Use the new integrated navigation graph
                    NavGraph()
                }
            }
        }
    }
}
