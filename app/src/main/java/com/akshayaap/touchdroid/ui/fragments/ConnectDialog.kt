package com.akshayaap.touchdroid.ui.fragments

import android.app.Dialog
import android.os.Bundle
import android.system.Os
import android.system.OsConstants
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.Toast
import androidx.core.view.isVisible
import androidx.fragment.app.DialogFragment
import com.akshayaap.touchdroid.R
import com.akshayaap.touchdroid.abstractfactory.GlobalFactory
import com.akshayaap.touchdroid.databinding.DialogConnectBinding
import com.akshayaap.touchdroid.ui.activities.MasterActivity
import com.akshayaap.touchdroid.util.Server
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import java.net.InetAddress

class ConnectDialog : DialogFragment() {
    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val binding = DialogConnectBinding.inflate(layoutInflater)
        val address = arguments?.getByteArray("address")?.let(InetAddress::getByAddress)
        val name = arguments?.getString("name")
        if (address != null) {
            binding.title.text = name
            binding.deviceAddress.text = address.hostAddress
            binding.deviceAddress.isVisible = true
            binding.ipField.isVisible = false
        }

        binding.ipAddress.setOnEditorActionListener { _, action, _ ->
            action == EditorInfo.IME_ACTION_DONE && binding.connect.performClick()
        }
        binding.connect.setOnClickListener {
            val ip = address ?: Os.inet_pton(OsConstants.AF_INET, binding.ipAddress.text.toString())
            if (ip == null) {
                binding.ipField.error = getString(R.string.invalid_ip)
                return@setOnClickListener
            }
            val server = Server(ip, name ?: getString(R.string.computer))
            if (GlobalFactory.getFactory().connect(server)) {
                dismiss()
                (requireActivity() as MasterActivity).openTouchpad()
            } else {
                Toast.makeText(requireContext(), R.string.connect_error, Toast.LENGTH_SHORT).show()
            }
        }
        return MaterialAlertDialogBuilder(requireContext())
            .setBackgroundInsetStart(0)
            .setBackgroundInsetEnd(0)
            .setView(binding.root)
            .create()
    }

    override fun onStart() {
        super.onStart()
        val metrics = resources.displayMetrics
        val width = minOf(metrics.widthPixels * 0.86f, metrics.density * 340)
        dialog?.window?.setLayout(width.toInt(), ViewGroup.LayoutParams.WRAP_CONTENT)
    }

    companion object {
        fun newInstance(server: Server?) = ConnectDialog().apply {
            arguments = Bundle().apply {
                putByteArray("address", server?.ip?.address)
                putString("name", server?.name)
            }
        }
    }
}
