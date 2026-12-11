package com.scrollguard.app

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class LockoutActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_lockout)

        val reason = intent.getStringExtra("reason") ?: "Your daily limit is reached."
        findViewById<TextView>(R.id.tv_lockout_reason).text =
            "$reason Come back tomorrow or verify a remaining Namaz for +25 Shorts."

        findViewById<Button>(R.id.btn_lockout_verify_namaz).setOnClickListener {
            startActivity(Intent(this, CameraVerifyActivity::class.java).putExtra("prayer_name", "Namaz"))
            finish()
        }

        findViewById<Button>(R.id.btn_lockout_home).setOnClickListener {
            val home = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_HOME)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            startActivity(home)
            finish()
        }
    }
}
