package br.com.leobasilio.ptzapp

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import br.com.leobasilio.ptzapp.data.Camera
import br.com.leobasilio.ptzapp.data.CameraRepository
import br.com.leobasilio.ptzapp.onvif.OnvifClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = CameraRepository(application)

    private val _cameras = MutableStateFlow(repository.getAll())
    val cameras: StateFlow<List<Camera>> = _cameras.asStateFlow()

    private val _selectedCamera = MutableStateFlow<Camera?>(null)
    val selectedCamera: StateFlow<Camera?> = _selectedCamera.asStateFlow()

    private val _rtspUrl = MutableStateFlow<String?>(null)
    val rtspUrl: StateFlow<String?> = _rtspUrl.asStateFlow()

    fun addCamera(label: String, ip: String) {
        repository.add(Camera(label = label, ip = ip))
        _cameras.value = repository.getAll()
    }

    fun removeCamera(id: String) {
        repository.remove(id)
        _cameras.value = repository.getAll()
        if (_selectedCamera.value?.id == id) {
            _selectedCamera.value = null
            _rtspUrl.value = null
        }
    }

    fun selectCamera(camera: Camera) {
        _selectedCamera.value = camera
        _rtspUrl.value = null
        viewModelScope.launch {
            _rtspUrl.value = OnvifClient.getStreamUri(camera.ip)
                ?: "rtsp://admin:admin@${camera.ip}:554/stream1"
        }
    }
}
