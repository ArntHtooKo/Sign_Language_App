package com.example.signlanguageapp.ui.activity

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.signlanguageapp.R
import com.example.signlanguageapp.data.local.AppDatabase
import com.example.signlanguageapp.data.local.PredictionEntity
import com.example.signlanguageapp.data.repository.SignLanguageRepository
import com.example.signlanguageapp.databinding.ActivityHistoryBinding
import com.example.signlanguageapp.databinding.ItemHistoryBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class HistoryActivity : AppCompatActivity() {

    private lateinit var binding: ActivityHistoryBinding
    private lateinit var repository: SignLanguageRepository
    private lateinit var adapter: HistoryAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityHistoryBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupRepository()
        setupRecyclerView()
        setupToolbar()
        loadHistory()
        loadStats()
    }

    private fun setupRepository() {
        val database = AppDatabase.getDatabase(this)
        repository = SignLanguageRepository(database)
    }

    private fun setupRecyclerView() {
        adapter = HistoryAdapter()
        binding.recyclerView.apply {
            layoutManager = LinearLayoutManager(this@HistoryActivity)
            adapter = this@HistoryActivity.adapter
        }
    }

    private fun setupToolbar() {
        binding.toolbar.setNavigationOnClickListener {
            finish()
        }

        binding.btnClearHistory.setOnClickListener {
            showClearHistoryDialog()
        }
    }

    private fun loadHistory() {
        lifecycleScope.launch {
            repository.getRecentPredictions(100).collectLatest { predictions ->
                adapter.submitList(predictions)
                binding.emptyView.visibility =
                    if (predictions.isEmpty()) View.VISIBLE else View.GONE
            }
        }
    }

    private fun loadStats() {
        lifecycleScope.launch {
            val stats = repository.getUserStats()

            binding.tvTotalPredictions.text = stats.totalPredictions.toString()
            binding.tvAverageConfidence.text = String.format("%.1f%%", stats.averageConfidence)
            binding.tvMostCommon.text = stats.mostCommonSign.ifEmpty { "N/A" }
            binding.tvSignsLearned.text = "${stats.signsLearned.size}/26"
        }
    }

    private fun showClearHistoryDialog() {
        MaterialAlertDialogBuilder(this)
            .setTitle("Clear History")
            .setMessage("Are you sure you want to clear all prediction history?")
            .setPositiveButton("Clear") { _, _ ->
                lifecycleScope.launch {
                    repository.clearHistory()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    inner class HistoryAdapter : RecyclerView.Adapter<HistoryAdapter.ViewHolder>() {

        private var items = emptyList<PredictionEntity>()

        fun submitList(newItems: List<PredictionEntity>) {
            items = newItems
            notifyDataSetChanged()
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val binding = ItemHistoryBinding.inflate(
                LayoutInflater.from(parent.context),
                parent,
                false
            )
            return ViewHolder(binding)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            holder.bind(items[position])
        }

        override fun getItemCount() = items.size

        inner class ViewHolder(private val binding: ItemHistoryBinding) :
            RecyclerView.ViewHolder(binding.root) {

            private val dateFormat = SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.getDefault())

            fun bind(prediction: PredictionEntity) {
                binding.tvLetter.text = prediction.label
                binding.tvConfidence.text = String.format("%.1f%%", prediction.confidence)
                binding.tvTimestamp.text = dateFormat.format(Date(prediction.timestamp))
                binding.tvMode.text = if (prediction.mode == "LIVE_CAMERA") "Live" else "Upload"

                // Color based on confidence
                val color = when {
                    prediction.confidence >= 80 -> R.color.confidence_high
                    prediction.confidence >= 50 -> R.color.confidence_medium
                    else -> R.color.confidence_low
                }
                binding.confidenceBar.setBackgroundResource(color)
            }
        }
    }
}