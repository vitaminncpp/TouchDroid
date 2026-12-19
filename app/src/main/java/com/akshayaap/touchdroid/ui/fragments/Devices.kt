package com.akshayaap.touchdroid.ui.fragments

import android.Manifest
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiInfo
import android.net.wifi.WifiManager
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import androidx.core.view.updatePadding
import androidx.fragment.app.Fragment
import com.akshayaap.touchdroid.R
import com.akshayaap.touchdroid.abstractfactory.GlobalFactory
import com.akshayaap.touchdroid.config.Config
import com.akshayaap.touchdroid.databinding.DeviceRowBinding
import com.akshayaap.touchdroid.databinding.FragmentDevicesBinding
import com.akshayaap.touchdroid.network.UDPReceiver
import com.akshayaap.touchdroid.ui.activities.MasterActivity
import com.akshayaap.touchdroid.util.Server
import java.io.IOException
import kotlin.math.roundToInt

class Devices : Fragment(R.layout.fragment_devices) {
    private val factory = GlobalFactory.getFactory()
    private var receiver: UDPReceiver? = null
    private var pendingAdd = false
    private val permission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            scan()
            if (pendingAdd) showConnectDialog()
        }
        pendingAdd = false
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val binding = FragmentDevicesBinding.bind(view)
        binding.applyScreenSize()
        factory.connectedServer?.let { server ->
            with(binding.connection) {
                connected.isVisible = true
                arrow.isVisible = true
                deviceName.text = server.name
                deviceAddress.text = server.ip.hostAddress
                root.isFocusable = true
                root.setOnClickListener { (requireActivity() as MasterActivity).openTouchpad() }
            }
        }
        binding.scanAgain.setOnClickListener {
            if (hasPermission()) scan() else requestAccess()
        }
        binding.addByIp.setOnClickListener {
            if (hasPermission()) showConnectDialog() else requestAccess(addByIp = true)
        }
        if (savedInstanceState == null && !hasPermission() &&
            !shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_LOCAL_NETWORK)
        ) {
            requestAccess()
        }
    }

    override fun onStart() {
        super.onStart()
        scan()
    }

    override fun onStop() {
        receiver?.close()
        receiver = null
        super.onStop()
    }

    private fun hasPermission() = Build.VERSION.SDK_INT < 37 ||
        requireContext().checkSelfPermission(Manifest.permission.ACCESS_LOCAL_NETWORK) == PackageManager.PERMISSION_GRANTED

    private fun requestAccess(addByIp: Boolean = false) {
        if (Build.VERSION.SDK_INT < 37) return
        pendingAdd = addByIp
        permission.launch(Manifest.permission.ACCESS_LOCAL_NETWORK)
    }

    private fun scan() {
        val binding = FragmentDevicesBinding.bind(requireView())
        receiver?.close()
        receiver = null
        binding.networkName.text = networkName()
        binding.nearbyDevices.removeAllViews()
        binding.scanStatus.isVisible = true
        if (!hasPermission()) {
            binding.scanStatus.setText(R.string.local_permission)
            return
        }

        binding.scanStatus.setText(R.string.searching)
        val listener = try {
            UDPReceiver(Config.ECHO_PORT)
        } catch (error: IOException) {
            binding.scanStatus.setText(R.string.scan_error)
            return
        }
        receiver = listener
        listener.listen(
            onServer = { server ->
                binding.root.post {
                    if (receiver === listener && server.ip != factory.connectedServer?.ip) {
                        binding.addRow(server)
                    }
                }
            },
            onError = {
                binding.root.post {
                    if (receiver === listener) {
                        binding.scanStatus.isVisible = true
                        binding.scanStatus.setText(R.string.scan_error)
                    }
                }
            }
        )
    }

    private fun networkName(): String {
        val manager = requireContext().getSystemService(ConnectivityManager::class.java)
        val network = manager.getNetworkCapabilities(manager.activeNetwork)
        if (network?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) != true) {
            return getString(R.string.no_wifi)
        }
        if (Build.VERSION.SDK_INT < 30) return getString(R.string.wifi)
        val info = network.transportInfo as? WifiInfo
        return info?.ssid?.takeUnless { it == WifiManager.UNKNOWN_SSID }?.trim('"')
            ?: getString(R.string.wifi)
    }

    private fun FragmentDevicesBinding.addRow(server: Server) {
        scanStatus.isVisible = false
        val row = DeviceRowBinding.inflate(layoutInflater, nearbyDevices, true)
        val name = server.name.takeUnless { it == server.ip.hostAddress } ?: getString(R.string.computer)
        row.deviceName.text = name
        row.deviceAddress.text = server.ip.hostAddress
        if (name.contains("laptop", ignoreCase = true) || name.contains("notebook", ignoreCase = true)) {
            row.deviceIcon.setImageResource(R.drawable.ic_laptop)
        }
        val padding = dp((resources.configuration.screenHeightDp * 0.0165f).coerceIn(10f, 16f))
        row.content.updatePadding(top = padding, bottom = padding)
        row.root.setOnClickListener { showConnectDialog(server.copy(name = name)) }
    }

    private fun showConnectDialog(server: Server? = null) {
        ConnectDialog.newInstance(server).show(childFragmentManager, "connect")
    }

    // Match the viewport-relative spacing and illustration size in docs/design/app.css.
    private fun FragmentDevicesBinding.applyScreenSize() {
        val height = resources.configuration.screenHeightDp
        val gap = dp((resources.configuration.screenWidthDp * 0.05f).coerceIn(14f, 22f))
        content.updatePadding(left = gap, right = gap)
        header.minimumHeight = dp(if (height <= 680) 74f else (height * 0.12f).coerceIn(80f, 104f))
        nearbyTitle.updateLayoutParams<ViewGroup.MarginLayoutParams> {
            topMargin = dp((height * 0.03f).coerceIn(16f, 28f))
        }
        connection.illustration.updateLayoutParams<ViewGroup.MarginLayoutParams> {
            this.height = dp((height - 585).coerceIn(86, 168).toFloat())
            if (height <= 680) bottomMargin = dp(2f)
        }
        if (height <= 680) connection.cardContent.updatePadding(top = dp(10f), bottom = dp(14f))
    }

    private fun dp(value: Float) = (resources.displayMetrics.density * value).roundToInt()
}
