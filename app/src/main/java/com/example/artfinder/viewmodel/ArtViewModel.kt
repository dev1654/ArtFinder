package com.example.artfinder.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.artfinder.data.Artwork
import kotlinx.coroutines.launch

class ArtViewModel : ViewModel() {
    private val repository = ArtRepository()

    // ADD THESE TWO LINES:
    private val _loading = MutableLiveData<Boolean>()
    val loading: LiveData<Boolean> = _loading

    private val _artList = MutableLiveData<List<Artwork>>()
    val artList: LiveData<List<Artwork>> = _artList

    private val _imageUrlBase = MutableLiveData<String>()
    val imageUrlBase: LiveData<String> = _imageUrlBase

    private var currentPage = 1
    private var isFetching = false

    fun fetchArt() {
        if (isFetching) return // Prevent duplicate calls
        isFetching = true
        _loading.value = true

        viewModelScope.launch {
            val result = repository.getArtworks(currentPage)
            result.onSuccess { response ->
                _imageUrlBase.value = response.config.iiifUrl

                // Append new data to existing list
                val currentList = _artList.value ?: emptyList()
                _artList.value = currentList + response.data

                currentPage++ // Ready for next scroll
                isFetching = false
                _loading.value = false
            }
            result.onFailure {
                isFetching = false
                _loading.value = false
            }
        }
    }

    fun searchArt(query: String) {
        if (query.isEmpty()) {
            currentPage = 1
            _artList.value = emptyList() // Clear list
            fetchArt()
            return
        }

        _loading.value = true
        viewModelScope.launch {
            val result = repository.searchArtworks(query)
            result.onSuccess { response ->
                // The API search endpoint sometimes omits the config, so we provide a fallback URL
                _imageUrlBase.value = response.config?.iiifUrl ?: "https://www.artic.edu/iiif/2"
                _artList.value = response.data // Replace the whole list with search results
                _loading.value = false
            }
            result.onFailure {
                _loading.value = false
            }
        }
    }
}