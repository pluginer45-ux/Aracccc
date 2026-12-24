package com.arac.launcher

import android.app.Activity
import android.os.Bundle
import android.widget.Button
import android.widget.Toast

class MainActivity : Activity() {
    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        val button = Button(this)
        button.text = "ÇALIŞIYOR"
        button.textSize = 48f
        button.setOnClickListener {
            Toast.makeText(this, "Buton tamam", Toast.LENGTH_SHORT).show()
        }
        setContentView(button)
    }
}
