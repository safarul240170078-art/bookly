package com.akbar.bookly

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.PopupMenu
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updateLayoutParams
import androidx.core.view.updatePadding
import androidx.fragment.app.Fragment
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.firebase.auth.FirebaseAuth

class MainActivity : AppCompatActivity() {

    private lateinit var nav: BottomNavigationView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Tanpa sesi login, kembali ke Login
        if (FirebaseAuth.getInstance().currentUser == null) {
            keLogin()
            return
        }

        setContentView(R.layout.activity_main)

        val toolbar = findViewById<MaterialToolbar>(R.id.toolbar)
        nav = findViewById(R.id.bottomNav)

        // Bar atas ikut menutupi area status bar; bottom nav mengatur jarak bawahnya sendiri
        val baseHeight = toolbar.layoutParams.height
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.root)) { _, insets ->
            val top = insets.getInsets(WindowInsetsCompat.Type.statusBars()).top
            toolbar.updatePadding(top = top)
            toolbar.updateLayoutParams { height = baseHeight + top }
            insets
        }

        // Ikon garis tiga di ujung kanan atas
        toolbar.inflateMenu(R.menu.menu_top)
        toolbar.setOnMenuItemClickListener { item ->
            if (item.itemId == R.id.action_menu) {
                tampilkanPopup(toolbar.findViewById(R.id.action_menu))
                true
            } else false
        }

        nav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> show(BookListFragment.newInstance(false))
                R.id.nav_mine -> show(BookListFragment.newInstance(true))
                R.id.nav_profile -> show(ProfileFragment())
            }
            true
        }

        // Pertama kali dibuka: tampilkan Beranda
        if (savedInstanceState == null) {
            nav.selectedItemId = R.id.nav_home
        }
    }

    private fun tampilkanPopup(anchor: View) {
        PopupMenu(this, anchor).apply {
            menuInflater.inflate(R.menu.menu_popup, menu)
            setOnMenuItemClickListener { item ->
                when (item.itemId) {
                    R.id.popup_profil -> { nav.selectedItemId = R.id.nav_profile; true }
                    R.id.popup_keluar -> { konfirmasiLogout(); true }
                    else -> false
                }
            }
            show()
        }
    }

    private fun konfirmasiLogout() {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.dialog_logout_title)
            .setMessage(R.string.dialog_logout_message)
            .setNegativeButton(R.string.btn_batal, null)
            .setPositiveButton(R.string.btn_logout) { _, _ ->
                FirebaseAuth.getInstance().signOut()
                keLogin()
            }
            .show()
    }

    private fun keLogin() {
        val intent = Intent(this, LoginActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }

    private fun show(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, fragment)
            .commit()
    }
}