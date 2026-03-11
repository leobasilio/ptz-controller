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
import kotlin.math.abs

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

    // PTZ gesture control — all velocities in [-1, 1]
    private var lastPan = 0f
    private var lastTilt = 0f
    private var lastZoom = 0f

    fun onPtzCommand(pan: Float, tilt: Float, zoom: Float) {
        // Skip if nothing changed meaningfully (avoids flooding the camera)
        if (abs(pan - lastPan) < 0.05f && abs(tilt - lastTilt) < 0.05f && abs(zoom - lastZoom) < 0.05f) return
        lastPan = pan; lastTilt = tilt; lastZoom = zoom
        val ip = _selectedCamera.value?.ip ?: return
        viewModelScope.launch { OnvifClient.continuousMove(ip, pan, tilt, zoom) }
    }

    fun onPtzStop() {
        lastPan = 0f; lastTilt = 0f; lastZoom = 0f
        val ip = _selectedCamera.value?.ip ?: return
        viewModelScope.launch { OnvifClient.stopMove(ip) }
    }

    fun selectCamera(camera: Camera) {
        _selectedCamera.value = camera
        _rtspUrl.value = null
        viewModelScope.launch {
            _rtspUrl.value = OnvifClient.getStreamUri(camera.ip)
                ?: "rtsp://admin:admin@${camera.ip}:554"
        }
    }
}
