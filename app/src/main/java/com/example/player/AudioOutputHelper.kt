package com.example.player

import android.content.Context
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import com.example.model.AudioOutputDevice
import com.example.model.AudioOutputType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class AudioOutputHelper(private val context: Context) {

    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val _devices = MutableStateFlow<List<AudioOutputDevice>>(emptyList())
    val devices: StateFlow<List<AudioOutputDevice>> = _devices.asStateFlow()

    private val _selectedDeviceId = MutableStateFlow<Int?>(null)
    val selectedDeviceId: StateFlow<Int?> = _selectedDeviceId.asStateFlow()

    private val deviceCallback = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) {
            refreshDevices()
        }

        override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) {
            refreshDevices()
            val selId = _selectedDeviceId.value
            if (selId != null && _devices.value.none { it.id == selId }) {
                _selectedDeviceId.value = null
            }
        }
    }

    init {
        refreshDevices()
        audioManager.registerAudioDeviceCallback(deviceCallback, Handler(Looper.getMainLooper()))
    }

    fun refreshDevices() {
        val raw = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
        val result = mutableListOf(
            AudioOutputDevice(
                id = -1,
                name = "System Default",
                type = AudioOutputType.AUTO
            )
        )
        val seenKeys = mutableSetOf<String>()
        raw.forEach { info ->
            val mappedType = when (info.type) {
                AudioDeviceInfo.TYPE_BUILTIN_SPEAKER -> AudioOutputType.SPEAKER
                AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
                AudioDeviceInfo.TYPE_BLUETOOTH_SCO,
                AudioDeviceInfo.TYPE_BLE_HEADSET,
                AudioDeviceInfo.TYPE_BLE_SPEAKER,
                AudioDeviceInfo.TYPE_HEARING_AID -> AudioOutputType.BLUETOOTH
                AudioDeviceInfo.TYPE_WIRED_HEADSET,
                AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
                AudioDeviceInfo.TYPE_USB_HEADSET,
                AudioDeviceInfo.TYPE_USB_DEVICE -> AudioOutputType.WIRED
                else -> null
            } ?: return@forEach

            val product = info.productName?.toString()?.trim().orEmpty()
            val label = when (mappedType) {
                AudioOutputType.SPEAKER -> "Phone Speaker"
                AudioOutputType.BLUETOOTH -> product.ifEmpty { "Bluetooth Audio" }
                AudioOutputType.WIRED -> product.ifEmpty { "Wired Headphone" }
                AudioOutputType.AUTO -> "System Default"
            }
            val dedupeKey = "${mappedType.name}_$label"
            if (seenKeys.add(dedupeKey)) {
                result.add(AudioOutputDevice(id = info.id, name = label, type = mappedType))
            }
        }
        _devices.value = result
    }

    @OptIn(UnstableApi::class)
    fun selectDevice(device: AudioOutputDevice, exoPlayer: ExoPlayer? = null) {
        val targetId = if (device.type == AudioOutputType.AUTO || device.id <= 0) null else device.id
        _selectedDeviceId.value = targetId

        val info = targetId?.let { id ->
            audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS).firstOrNull { it.id == id }
        }

        runCatching {
            exoPlayer?.setPreferredAudioDevice(info)
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching {
                if (info == null) {
                    audioManager.clearCommunicationDevice()
                } else if (audioManager.availableCommunicationDevices.any { it.id == info.id }) {
                    audioManager.setCommunicationDevice(info)
                }
            }
        } else {
            @Suppress("DEPRECATION")
            runCatching {
                when (device.type) {
                    AudioOutputType.SPEAKER -> {
                        audioManager.isBluetoothScoOn = false
                        audioManager.isSpeakerphoneOn = true
                    }
                    AudioOutputType.BLUETOOTH -> {
                        audioManager.isSpeakerphoneOn = false
                        audioManager.startBluetoothSco()
                        audioManager.isBluetoothScoOn = true
                    }
                    AudioOutputType.WIRED, AudioOutputType.AUTO -> {
                        audioManager.isSpeakerphoneOn = false
                        audioManager.isBluetoothScoOn = false
                    }
                }
            }
        }
    }

    fun findAudioDeviceInfo(deviceId: Int?): AudioDeviceInfo? {
        if (deviceId == null || deviceId <= 0) return null
        return audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS).firstOrNull { it.id == deviceId }
    }

    fun release() {
        runCatching { audioManager.unregisterAudioDeviceCallback(deviceCallback) }
    }
}
