package com.example.androidapp

import android.content.Context
import android.view.LayoutInflater
import com.example.androidapp.databinding.DialogConfirmBinding
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.google.android.material.dialog.MaterialAlertDialogBuilder

// Author: Imran
internal fun BottomSheetDialogFragment.expandSheet() {
    val sheet = requireDialog() as BottomSheetDialog
    sheet.behavior.skipCollapsed = true
    sheet.behavior.state = BottomSheetBehavior.STATE_EXPANDED
}

// Author: Imran
internal fun Context.confirmAction(
    title: Int, message: String, action: Int, destructive: Boolean = false, onConfirm: () -> Unit
) {
    val ui = DialogConfirmBinding.inflate(LayoutInflater.from(this))
    val dialog = MaterialAlertDialogBuilder(this).setView(ui.root).create()
    ui.title.setText(title)
    ui.message.text = message
    ui.confirm.setText(action)
    if (destructive) ui.confirm.setBackgroundColor(getColor(R.color.error))
    ui.cancel.setOnClickListener { dialog.dismiss() }
    ui.confirm.setOnClickListener {
        dialog.dismiss()
        onConfirm()
    }
    dialog.show()
}
