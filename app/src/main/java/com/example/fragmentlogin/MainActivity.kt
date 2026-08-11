package com.example.fragmentlogin

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.navigation.NavController
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.setupWithNavController
import com.google.android.material.bottomnavigation.BottomNavigationView

class MainActivity : AppCompatActivity() {

    private lateinit var navController: NavController
    private var isLoggedIn = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val navHostFragment = supportFragmentManager.findFragmentById(R.id.nav_host_fragment) as NavHostFragment
        navController = navHostFragment.navController
        val bottomNav = findViewById<BottomNavigationView>(R.id.bottom_navigation)
        bottomNav.setupWithNavController(navController)

        bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_back -> {
                    if (!navController.navigateUp()) {
                        finish()
                    }
                    true
                }
                R.id.nav_login -> {
                    isLoggedIn = false
                    navController.navigate(R.id.loginFragment)
                    true
                }
                R.id.nav_dashboard -> {
                    if (isLoggedIn) {
                        navController.navigate(R.id.dashboardFragment)
                        true
                    } else {
                        Toast.makeText(this, "Please login first", Toast.LENGTH_SHORT).show()
                        false
                    }
                }
                else -> false
            }
        }
    }

    fun navigateToDashboard() {
        isLoggedIn = true
        navController.navigate(R.id.dashboardFragment)
    }

    fun navigateToLab() {
        if (isLoggedIn) {
            navController.navigate(R.id.fragmentLab)
        }
    }
}
