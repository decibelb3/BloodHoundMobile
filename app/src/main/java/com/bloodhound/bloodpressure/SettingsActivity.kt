package com.bloodhound.bloodpressure

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.bloodhound.bloodpressure.databinding.ActivitySettingsBinding
import com.bloodhound.bloodpressure.reminder.ReminderSettingsActivity

class SettingsActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySettingsBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = getString(R.string.settings_title)

        binding.buttonReminders.setOnClickListener {
            startActivity(Intent(this, ReminderSettingsActivity::class.java))
        }

        binding.buttonCharts.setOnClickListener {
            startActivity(Intent(this, ChartActivity::class.java))
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}
