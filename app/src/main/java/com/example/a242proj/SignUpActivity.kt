package com.example.a242proj

import android.content.Intent
import android.os.Bundle
import android.text.InputType
import android.view.Menu
import android.view.MenuItem
import android.widget.CheckBox
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.firebase.auth.FirebaseAuth

class SignUpActivity : AppCompatActivity() {
    private lateinit var auth: FirebaseAuth
    lateinit var etEmail: EditText
    lateinit var etPassword: EditText
    lateinit var etConfirmPassword: EditText
    lateinit var cbShowPassword: CheckBox

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        supportActionBar?.hide()
        enableEdgeToEdge()
        setContentView(R.layout.activity_sign_up)

        auth = FirebaseAuth.getInstance()

        etEmail = findViewById(R.id.etEmail)
        etPassword = findViewById(R.id.etPass)
        etConfirmPassword = findViewById(R.id.etConfirmPass)
        cbShowPassword = findViewById(R.id.cbShowPassword)

        // Ensure password is hidden by default
        etPassword.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        etConfirmPassword.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD

        // Set the listener for the show password checkbox
        cbShowPassword.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) {
                // Show the password
                etPassword.inputType = InputType.TYPE_CLASS_TEXT
                etConfirmPassword.inputType = InputType.TYPE_CLASS_TEXT
            } else {
                // Hide the password
                etPassword.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
                etConfirmPassword.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            }

            // Move the cursor to the end of the text after changing input type
            etPassword.setSelection(etPassword.text.length)
            etConfirmPassword.setSelection(etConfirmPassword.text.length)
        }

        findViewById<TextView>(R.id.tvAccLog).setOnClickListener {
            val intent = Intent(this, LoginActivity::class.java)
            startActivity(intent)
        }

        findViewById<TextView>(R.id.btnSignup2).setOnClickListener {
            val email = etEmail.text.toString().trim()
            val password = etPassword.text.toString().trim()
            val confirmPassword = etConfirmPassword.text.toString().trim()

            var valid = true

            // Validate email format
            if (email.isNotEmpty()) {
                if (!email.matches(Regex("^[a-zA-Z0-9._-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,4}$"))) {
                    findViewById<TextView>(R.id.tvError2).text = "Invalid email format. Please enter a valid email (e.g., example@domain.com)."
                    valid = false
                } else {
                    findViewById<TextView>(R.id.tvError2).text = ""
                }
            }

            // Validate password format
            if (password.isNotEmpty()) {
                if (!password.matches(Regex("^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[!@#\$%^&*])[A-Za-z\\d!@#\$%^&*]{8,16}\$"))) {
                    findViewById<TextView>(R.id.tvError3).text = "Password must be 8–16 characters, include one uppercase letter, one number, and one special character."
                    valid = false
                } else {
                    findViewById<TextView>(R.id.tvError3).text = ""
                }
            }

            // Validate password confirmation
            if (confirmPassword.isNotEmpty()) {
                if (password != confirmPassword) {
                    findViewById<TextView>(R.id.tvError4).text = "Please ensure both passwords are identical."
                    valid = false
                } else {
                    findViewById<TextView>(R.id.tvError4).text = ""
                }
            }

            // If any field is empty, show a general warning
            if (email.isEmpty() || password.isEmpty() || confirmPassword.isEmpty()) {
                Toast.makeText(this, "Please fill in all the fields.", Toast.LENGTH_SHORT).show()
            }

            // If all validations pass, register the user with Firebase
            if (valid && email.isNotEmpty() && password.isNotEmpty() && confirmPassword.isNotEmpty()) {
                registerUser(email, password)
            }
        }

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }
    }

    private fun registerUser(email: String, password: String) {
        auth.createUserWithEmailAndPassword(email, password)
            .addOnCompleteListener(this) { task ->
                if (task.isSuccessful) {
                    Toast.makeText(this, "User registered successfully", Toast.LENGTH_SHORT).show()
                    val intent = Intent(this, LoginActivity::class.java)
                    startActivity(intent)
                    finish()
                } else {
                    Toast.makeText(this, "Registration failed: ${task.exception?.message}", Toast.LENGTH_LONG).show()
                }
            }
    }

    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        menuInflater.inflate(R.menu.main_menu, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            R.id.reset -> {
                etEmail.setText("")
                etPassword.setText("")
                etConfirmPassword.setText("")

                findViewById<TextView>(R.id.tvError2).text = ""
                findViewById<TextView>(R.id.tvError3).text = ""
                findViewById<TextView>(R.id.tvError4).text = ""

                Toast.makeText(this, "Fields reset", Toast.LENGTH_SHORT).show()
            }
            R.id.close -> {
                Toast.makeText(this, "Exiting app...", Toast.LENGTH_SHORT).show()
                finishAffinity()
            }
        }
        return super.onOptionsItemSelected(item)
    }
}