package com.bloodhound.bloodpressure

import android.graphics.Color
import android.os.Bundle
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.bloodhound.bloodpressure.data.AppDatabase
import com.bloodhound.bloodpressure.data.BloodPressureReading
import com.bloodhound.bloodpressure.data.BloodPressureRepository
import com.bloodhound.bloodpressure.databinding.ActivityChartBinding
import com.bloodhound.bloodpressure.ui.ChartViewModel
import com.bloodhound.bloodpressure.ui.ChartViewModelFactory
import com.github.mikephil.charting.components.Legend
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.formatter.ValueFormatter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ChartActivity : AppCompatActivity() {

    private lateinit var binding: ActivityChartBinding

    private val viewModel: ChartViewModel by viewModels {
        val db = AppDatabase.getInstance(applicationContext)
        val repo = BloodPressureRepository(db.bloodPressureDao())
        ChartViewModelFactory(repo)
    }

    private val axisDateFormat =
        SimpleDateFormat("M/d HH:mm", Locale.getDefault())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityChartBinding.inflate(layoutInflater)
        setContentView(binding.root)

        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = getString(R.string.chart_title)

        binding.chartReadings.description.isEnabled = false
        binding.chartReadings.legend.verticalAlignment = Legend.LegendVerticalAlignment.TOP
        binding.chartReadings.legend.horizontalAlignment = Legend.LegendHorizontalAlignment.CENTER
        binding.chartReadings.legend.orientation = Legend.LegendOrientation.HORIZONTAL
        binding.chartReadings.legend.setDrawInside(false)
        binding.chartReadings.axisRight.isEnabled = false
        binding.chartReadings.setTouchEnabled(true)
        binding.chartReadings.isDragEnabled = true
        binding.chartReadings.setScaleEnabled(true)
        binding.chartReadings.setPinchZoom(true)

        val xAxis: XAxis = binding.chartReadings.xAxis
        xAxis.position = XAxis.XAxisPosition.BOTTOM
        xAxis.setDrawGridLines(false)
        xAxis.granularity = 1f
        xAxis.isGranularityEnabled = true

        binding.chartReadings.axisLeft.setDrawGridLines(true)
        binding.chartReadings.axisLeft.axisMinimum = 40f
        binding.chartReadings.axisLeft.axisMaximum = 200f

        viewModel.readings.observe(this) { readings ->
            if (readings.isNullOrEmpty()) {
                binding.textChartEmpty.visibility = android.view.View.VISIBLE
                binding.chartReadings.visibility = android.view.View.GONE
                binding.chartReadings.clear()
                return@observe
            }

            binding.textChartEmpty.visibility = android.view.View.GONE
            binding.chartReadings.visibility = android.view.View.VISIBLE

            val sorted = readings.sortedBy { it.recordedAtMillis }
            renderChart(sorted)
        }
    }

    private fun renderChart(sorted: List<BloodPressureReading>) {
        val sysEntries = sorted.mapIndexed { index, reading ->
            Entry(index.toFloat(), reading.systolic.toFloat())
        }
        val diaEntries = sorted.mapIndexed { index, reading ->
            Entry(index.toFloat(), reading.diastolic.toFloat())
        }

        val sysColor = ContextCompat.getColor(this, R.color.purple_500)
        val diaColor = ContextCompat.getColor(this, R.color.teal_700)

        val sysSet = LineDataSet(sysEntries, getString(R.string.legend_systolic)).apply {
            color = sysColor
            setCircleColor(sysColor)
            lineWidth = 2.5f
            circleRadius = 3.5f
            setDrawCircleHole(false)
            valueTextColor = Color.DKGRAY
            valueTextSize = 9f
            setDrawValues(false)
            mode = LineDataSet.Mode.CUBIC_BEZIER
        }

        val diaSet = LineDataSet(diaEntries, getString(R.string.legend_diastolic)).apply {
            color = diaColor
            setCircleColor(diaColor)
            lineWidth = 2.5f
            circleRadius = 3.5f
            setDrawCircleHole(false)
            valueTextColor = Color.DKGRAY
            valueTextSize = 9f
            setDrawValues(false)
            mode = LineDataSet.Mode.CUBIC_BEZIER
        }

        val minY = sorted.minOf { minOf(it.systolic, it.diastolic) }.toFloat()
        val maxY = sorted.maxOf { maxOf(it.systolic, it.diastolic) }.toFloat()
        binding.chartReadings.axisLeft.axisMinimum = (minY - 10f).coerceAtLeast(40f)
        binding.chartReadings.axisLeft.axisMaximum = (maxY + 15f).coerceAtMost(260f)

        binding.chartReadings.xAxis.valueFormatter = object : ValueFormatter() {
            override fun getFormattedValue(value: Float): String {
                if (sorted.isEmpty()) return ""
                val index = value.toInt().coerceIn(0, sorted.lastIndex)
                return axisDateFormat.format(Date(sorted[index].recordedAtMillis))
            }
        }

        binding.chartReadings.data = LineData(sysSet, diaSet)
        binding.chartReadings.invalidate()
        binding.chartReadings.animateX(250)
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}
