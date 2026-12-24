package com.itsaky.androidide.fragments

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.RecyclerView
import com.itsaky.androidide.R
import com.itsaky.androidide.adapters.MainActionsListAdapter
import com.itsaky.androidide.editor.EditorActivity
import com.itsaky.androidide.models.MainScreenAction

class MainFragment : Fragment() {

  override fun onCreateView(
    inflater: LayoutInflater,
    container: ViewGroup?,
    savedInstanceState: Bundle?,
  ): View = inflater.inflate(R.layout.fragment_main, container, false)

  override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
    super.onViewCreated(view, savedInstanceState)
    val actions = MainScreenAction.all()
    actions.forEach { action ->
      action.onClick = { _, _ -> handleAction(action) }
    }
    view.findViewById<RecyclerView>(R.id.actions).adapter = MainActionsListAdapter(actions)
  }

  private fun handleAction(action: MainScreenAction) {
    when (action.id) {
      MainScreenAction.ACTION_CREATE_PROJECT,
      MainScreenAction.ACTION_OPEN_PROJECT -> startActivity(Intent(requireContext(), EditorActivity::class.java))

      MainScreenAction.ACTION_DOCS -> openUrl("https://docs.androidide.com/")
      MainScreenAction.ACTION_DONATE -> openUrl("https://opencollective.com/androidide")

      else -> Toast.makeText(requireContext(), action.text, Toast.LENGTH_SHORT).show()
    }
  }

  private fun openUrl(url: String) {
    runCatching {
      startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }.onFailure {
      Toast.makeText(requireContext(), url, Toast.LENGTH_SHORT).show()
    }
  }
}
