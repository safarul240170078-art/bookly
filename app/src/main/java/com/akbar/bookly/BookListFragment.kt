
package com.akbar.bookly

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.textfield.MaterialAutoCompleteTextView
import com.google.android.material.textfield.TextInputEditText
import com.google.firebase.auth.FirebaseAuth

class BookListFragment : Fragment(R.layout.fragment_book_list) {

    private val onlyMine: Boolean
        get() = requireArguments().getBoolean(ARG_MINE, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Data buku dipakai bersama; filter dimiliki masing-masing tab
        val vm = ViewModelProvider(requireActivity())[BooksViewModel::class.java]
        val fvm = ViewModelProvider(this)[FilterViewModel::class.java]

        val rv = view.findViewById<RecyclerView>(R.id.rvBooks)
        val progress = view.findViewById<ProgressBar>(R.id.progress)
        val tvEmpty = view.findViewById<TextView>(R.id.tvEmpty)
        val tvTitle = view.findViewById<TextView>(R.id.tvTitle)
        val fab = view.findViewById<FloatingActionButton>(R.id.fabAdd)
        val etSearch = view.findViewById<TextInputEditText>(R.id.etSearch)
        val btnFilter = view.findViewById<MaterialButton>(R.id.btnFilter)

        tvTitle.setText(
            if (onlyMine) R.string.title_buku_saya
            else R.string.title_katalog
        )

        val adapter = BookAdapter { book ->
            val intent = Intent(
                requireContext(),
                BookDetailActivity::class.java
            )
            intent.putExtra(BookDetailActivity.EXTRA_BOOK_ID, book.id)
            startActivity(intent)
        }

        rv.layoutManager = LinearLayoutManager(requireContext())
        rv.adapter = adapter

        fab.setOnClickListener {
            startActivity(
                Intent(requireContext(), BookFormActivity::class.java)
            )
        }

        val uid = FirebaseAuth.getInstance().currentUser?.uid

        // Gabungkan data buku + kata kunci + filter
        fun render() {
            val all = vm.books.value ?: return

            val base = if (onlyMine) {
                all.filter { it.sellerId == uid }
            } else {
                all
            }

            val f = fvm.filter.value ?: BookFilter()
            val hasil = base.filter { f.matches(it) }

            adapter.submitList(hasil)

            tvEmpty.setText(
                when {
                    base.isNotEmpty() -> R.string.empty_hasil_filter
                    onlyMine -> R.string.empty_buku_saya
                    else -> R.string.empty_katalog
                }
            )

            tvEmpty.visibility =
                if (hasil.isEmpty()) View.VISIBLE else View.GONE

            btnFilter.text =
                if (f.activeCount > 0) {
                    getString(R.string.btn_filter_aktif_format, f.activeCount)
                } else {
                    getString(R.string.btn_filter)
                }
        }

        // Kembalikan kata kunci, baru pasang pendengar
        etSearch.setText(fvm.filter.value?.query.orEmpty())

        etSearch.doAfterTextChanged {
            fvm.setQuery(it?.toString().orEmpty())
        }

        // Tombol filter dengan saran lokasi dari data buku
        btnFilter.setOnClickListener {
            tampilkanDialogFilter(
                fvm,
                LokasiUtils.fromBooks(vm.books.value.orEmpty())
            )
        }

        vm.loading.observe(viewLifecycleOwner) { loading ->
            progress.visibility =
                if (loading) View.VISIBLE else View.GONE
        }

        vm.books.observe(viewLifecycleOwner) {
            render()
        }

        fvm.filter.observe(viewLifecycleOwner) {
            render()
        }

        vm.error.observe(viewLifecycleOwner) { msg ->
            if (msg != null) {
                Toast.makeText(
                    requireContext(),
                    getString(R.string.error_muat_buku, msg),
                    Toast.LENGTH_LONG
                ).show()
            }
        }

        vm.tidakTerhubung.observe(viewLifecycleOwner) { putus ->
            if (putus && vm.books.value == null) {
                tvEmpty.setText(R.string.error_jaringan_muat)
                tvEmpty.visibility = View.VISIBLE
            }
        }
    }

    private fun tampilkanDialogFilter(
        fvm: FilterViewModel,
        saranLokasi: List<String>
    ) {
        val dialogView = layoutInflater.inflate(
            R.layout.dialog_filter,
            null
        )

        val etKategori = dialogView.findViewById<MaterialAutoCompleteTextView>(
            R.id.etFilterKategori
        )

        val etLokasi = dialogView.findViewById<MaterialAutoCompleteTextView>(
            R.id.etFilterLokasi
        )

        val etMin = dialogView.findViewById<TextInputEditText>(
            R.id.etMinHarga
        )

        val etMax = dialogView.findViewById<TextInputEditText>(
            R.id.etMaxHarga
        )

        val semuaKategori = getString(R.string.kategori_semua)

        val pilihanKategori = listOf(semuaKategori) +
                resources.getStringArray(R.array.kategori_list)

        etKategori.setAdapter(
            ArrayAdapter(
                requireContext(),
                android.R.layout.simple_dropdown_item_1line,
                pilihanKategori
            )
        )

        etLokasi.setAdapter(
            ArrayAdapter(
                requireContext(),
                android.R.layout.simple_dropdown_item_1line,
                saranLokasi
            )
        )

        // Isi dengan filter yang sedang aktif
        val cur = fvm.filter.value ?: BookFilter()

        etKategori.setText(cur.kategori ?: semuaKategori, false)
        etLokasi.setText(cur.lokasi.orEmpty(), false)

        cur.minHarga?.let {
            etMin.setText(it.toString())
        }

        cur.maxHarga?.let {
            etMax.setText(it.toString())
        }

        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.title_filter)
            .setView(dialogView)
            .setNegativeButton(R.string.btn_batal, null)
            .setNeutralButton(R.string.btn_reset) { _, _ ->
                fvm.setFilter(null, null, null, null)
            }
            .setPositiveButton(R.string.btn_terapkan) { _, _ ->

                val kategori = etKategori.text.toString().trim()
                    .takeIf {
                        it != semuaKategori && it.isNotEmpty()
                    }

                val lokasi = etLokasi.text.toString().trim()
                    .takeIf {
                        it.isNotEmpty()
                    }

                var min = etMin.text.toString()
                    .trim()
                    .toLongOrNull()

                var max = etMax.text.toString()
                    .trim()
                    .toLongOrNull()

                // Kalau terbalik (min lebih besar dari max), tukar saja
                if (min != null && max != null && min > max) {
                    val tmp = min
                    min = max
                    max = tmp
                }

                fvm.setFilter(kategori, lokasi, min, max)
            }
            .show()
    }

    companion object {
        private const val ARG_MINE = "mine"

        fun newInstance(onlyMine: Boolean) =
            BookListFragment().apply {
                arguments = Bundle().apply {
                    putBoolean(ARG_MINE, onlyMine)
                }
            }
    }
}
