package com.akshayaap.touchdroid.ui.activities

import android.os.Bundle
import android.view.View
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.akshayaap.touchdroid.R
import com.akshayaap.touchdroid.ui.fragments.Devices
import com.akshayaap.touchdroid.ui.fragments.Keyboard
import com.akshayaap.touchdroid.ui.fragments.Settings
import com.akshayaap.touchdroid.ui.fragments.Touchpad
import com.google.android.material.bottomnavigation.BottomNavigationView

class MasterActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_master)

        // BottomNavigationView applies its own navigation bar insets.
        ViewCompat.setOnApplyWindowInsetsListener(findViewById<View>(R.id.fragment_container)) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            view.setPadding(bars.left, bars.top, bars.right, 0)
            insets
        }

        val navigation = findViewById<BottomNavigationView>(R.id.bottomNavigation)
        navigation.setOnItemReselectedListener { }
        navigation.setOnItemSelectedListener { item ->
            val fragment = when (item.itemId) {
                R.id.nav_devices -> Devices()
                R.id.nav_touchpad -> Touchpad()
                R.id.nav_keyboard -> Keyboard()
                R.id.nav_settings -> Settings()
                else -> return@setOnItemSelectedListener false
            }
            supportFragmentManager.beginTransaction()
                .replace(R.id.fragment_container, fragment)
                .commit()
            true
        }

        if (savedInstanceState == null) {
            supportFragmentManager.beginTransaction()
                .replace(R.id.fragment_container, Devices())
                .commit()
        }
    }

    fun openTouchpad() {
        findViewById<BottomNavigationView>(R.id.bottomNavigation).selectedItemId = R.id.nav_touchpad
    }
}
