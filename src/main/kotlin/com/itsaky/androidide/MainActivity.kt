package com.itsaky.androidide

import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    setContentView(R.layout.activity_main)
    findViewById<View>(R.id.template_list).visibility = View.GONE
    findViewById<View>(R.id.template_details).visibility = View.GONE
  }
}
