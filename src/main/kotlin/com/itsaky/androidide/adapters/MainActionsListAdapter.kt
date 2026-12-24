package com.itsaky.androidide.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton
import com.itsaky.androidide.R
import com.itsaky.androidide.models.MainScreenAction

class MainActionsListAdapter(private val actions: List<MainScreenAction>) :
  RecyclerView.Adapter<MainActionsListAdapter.VH>() {

  class VH(val button: MaterialButton) : RecyclerView.ViewHolder(button)

  override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
    val button = LayoutInflater.from(parent.context)
      .inflate(R.layout.layout_main_action_item, parent, false) as MaterialButton
    return VH(button)
  }

  override fun onBindViewHolder(holder: VH, position: Int) {
    val action = actions[position]
    holder.button.apply {
      setText(action.text)
      setIconResource(action.icon)
      setOnClickListener { action.onClick?.invoke(action, this) }
      setOnLongClickListener { action.onLongClick?.invoke(action, this) ?: false }
    }
  }

  override fun getItemCount(): Int = actions.size
}
