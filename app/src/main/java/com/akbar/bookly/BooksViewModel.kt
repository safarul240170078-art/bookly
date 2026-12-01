package com.akbar.bookly

import android.os.Handler
import android.os.Looper
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration

class BooksViewModel : ViewModel() {

    private val _books = MutableLiveData<List<Book>>()
    val books: LiveData<List<Book>> = _books

    private val _loading = MutableLiveData(true)
    val loading: LiveData<Boolean> = _loading

    private val _error = MutableLiveData<String?>()
    val error: LiveData<String?> = _error

    // true kalau data belum pernah berhasil dimuat setelah 10 detik
    private val _tidakTerhubung = MutableLiveData(false)
    val tidakTerhubung: LiveData<Boolean> = _tidakTerhubung

    private val handler = Handler(Looper.getMainLooper())
    private val timeoutTask = Runnable {
        if (_books.value == null) {
            _loading.value = false
            _tidakTerhubung.value = true
        }
    }

    private var listener: ListenerRegistration? = null

    init {
        handler.postDelayed(timeoutTask, 10_000)

        listener = FirebaseFirestore.getInstance().collection("books")
            .addSnapshotListener { snapshot, e ->
                if (e != null) {
                    handler.removeCallbacks(timeoutTask)
                    _loading.value = false
                    _error.value = e.message
                    return@addSnapshotListener
                }
                if (snapshot == null) return@addSnapshotListener

                // Cache kosong saat offline bukan berarti "belum ada buku": tunggu server
                if (snapshot.metadata.isFromCache && snapshot.isEmpty) return@addSnapshotListener

                handler.removeCallbacks(timeoutTask)
                _loading.value = false
                _tidakTerhubung.value = false
                _books.value = snapshot.toObjects(Book::class.java)
                    .sortedByDescending { it.createdAt?.seconds ?: Long.MAX_VALUE }
            }
    }

    override fun onCleared() {
        handler.removeCallbacks(timeoutTask)
        listener?.remove()
        super.onCleared()
    }
}