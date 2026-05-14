package com.bloodhound.bloodpressure.ui

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bloodhound.bloodpressure.data.BloodPressureReading
import com.bloodhound.bloodpressure.databinding.ItemBloodPressureBinding
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class BloodPressureAdapter(
    private val onItemClick: (BloodPressureReading) -> Unit,
) : ListAdapter<BloodPressureReading, BloodPressureAdapter.VH>(Diff) {

    private val dateFormat =
        SimpleDateFormat("MMM d, yyyy h:mm a", Locale.US)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val inflater = LayoutInflater.from(parent.context)
        val binding = ItemBloodPressureBinding.inflate(inflater, parent, false)
        return VH(binding, onItemClick)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        holder.bind(getItem(position), dateFormat)
    }

    class VH(
        private val binding: ItemBloodPressureBinding,
        private val onItemClick: (BloodPressureReading) -> Unit,
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(reading: BloodPressureReading, dateFormat: SimpleDateFormat) {
            val hr = reading.heartRate
            val readingLine = buildString {
                append("${reading.systolic}/${reading.diastolic}")
                if (hr != null) append(" · HR $hr")
            }
            binding.textReading.text = readingLine
            binding.textTimestamp.text =
                dateFormat.format(Date(reading.recordedAtMillis))
            val meta = listOfNotNull(
                reading.timeOfDay.takeIf { it.isNotBlank() },
                StoredDayTimeCodec.displayLine(
                    binding.root.context,
                    reading.recordedAtMillis,
                    reading.medicationTiming,
                ).takeIf { it.isNotBlank() },
                StoredDayTimeCodec.displayLine(
                    binding.root.context,
                    reading.recordedAtMillis,
                    reading.activityTiming,
                ).takeIf { it.isNotBlank() },
            ).joinToString(" · ")
            binding.textMeta.text = meta
            binding.textMeta.visibility =
                if (meta.isEmpty()) android.view.View.GONE else android.view.View.VISIBLE
            binding.root.setOnClickListener { onItemClick(reading) }
        }
    }

    private object Diff : DiffUtil.ItemCallback<BloodPressureReading>() {
        override fun areItemsTheSame(
            oldItem: BloodPressureReading,
            newItem: BloodPressureReading,
        ): Boolean = oldItem.id == newItem.id

        override fun areContentsTheSame(
            oldItem: BloodPressureReading,
            newItem: BloodPressureReading,
        ): Boolean = oldItem == newItem
    }
}
