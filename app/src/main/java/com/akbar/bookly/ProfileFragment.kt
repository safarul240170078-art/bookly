package com.akbar.bookly

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.fragment.app.Fragment
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class ProfileFragment : Fragment(R.layout.fragment_profile) {

    private lateinit var ivAvatar: ImageView
    private lateinit var tvNama: TextView
    private lateinit var tvWa: TextView
    private lateinit var tvLokasi: TextView

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        ivAvatar = view.findViewById(R.id.ivAvatar)
        tvNama = view.findViewById(R.id.tvNama)
        tvWa = view.findViewById(R.id.tvWa)
        tvLokasi = view.findViewById(R.id.tvLokasiProfil)
        val tvEmail = view.findViewById<TextView>(R.id.tvEmail)
        val btnEdit = view.findViewById<MaterialButton>(R.id.btnEditProfil)
        val btnLogout = view.findViewById<MaterialButton>(R.id.btnLogout)

        tvEmail.text = FirebaseAuth.getInstance().currentUser?.email.orEmpty()
        ivAvatar.loadAvatar(null)

        btnEdit.setOnClickListener {
            startActivity(Intent(requireContext(), EditProfileActivity::class.java))
        }

        btnLogout.setOnClickListener {
            MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.dialog_logout_title)
                .setMessage(R.string.dialog_logout_message)
                .setNegativeButton(R.string.btn_batal, null)
                .setPositiveButton(R.string.btn_logout) { _, _ ->
                    FirebaseAuth.getInstance().signOut()
                    val intent = Intent(requireContext(), LoginActivity::class.java)
                    intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    startActivity(intent)
                }
                .show()
        }
    }

    // Muat ulang tiap kali kembali ke layar ini (misalnya setelah Edit Profil)
    override fun onResume() {
        super.onResume()
        val user = FirebaseAuth.getInstance().currentUser ?: return
        FirebaseFirestore.getInstance().collection("users").document(user.uid).get()
            .addOnSuccessListener { doc ->
                if (!isAdded) return@addOnSuccessListener
                tvNama.text = doc.getString("nama").orEmpty()
                tvWa.text = doc.getString("noWhatsApp").orEmpty()
                tvLokasi.text = doc.getString("lokasi").orEmpty()
                    .ifBlank { getString(R.string.lokasi_belum_diisi) }
                ivAvatar.loadAvatar(doc.getString("fotoUrl"))
            }
    }
}