package com.example.signlanguageapp.ui.activity

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.signlanguageapp.R
import com.example.signlanguageapp.databinding.ActivityLearningBinding
import com.example.signlanguageapp.databinding.ItemSignReferenceBinding

class LearningActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLearningBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLearningBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupToolbar()
        setupRecyclerView()
    }

    private fun setupToolbar() {
        binding.toolbar.setNavigationOnClickListener {
            finish()
        }
    }

    private fun setupRecyclerView() {
        val signs = ('A'..'Z').map { letter ->
            SignReference(
                letter = letter.toString(),
                description = getSignDescription(letter),
                tips = getSignTips(letter)
            )
        }

        binding.recyclerView.apply {
            layoutManager = GridLayoutManager(this@LearningActivity, 2)
            adapter = SignReferenceAdapter(signs)
            // Prevent recycler view from recycling views that are expanded or in animation
            itemAnimator = null 
        }
    }

    private fun getSignDescription(letter: Char): String {
        return when (letter) {
            'A' -> "Closed fist with thumb to the side"
            'B' -> "Flat hand with fingers together, thumb across palm"
            'C' -> "Curved hand forming letter C"
            'D' -> "Index finger up, other fingers touching thumb"
            'E' -> "Fingers curled over thumb"
            'F' -> "Thumb and index touch, other fingers extended"
            'G' -> "Index and thumb pointing horizontally"
            'H' -> "Index and middle fingers pointing horizontally"
            'I' -> "Pinky finger extended, others folded"
            'J' -> "Pinky finger traces letter J"
            'K' -> "Index and middle up, thumb between them"
            'L' -> "Thumb and index form letter L"
            'M' -> "Thumb under first three fingers"
            'N' -> "Thumb under first two fingers"
            'O' -> "Fingers curved touching thumb, forming O"
            'P' -> "Like K but pointing down"
            'Q' -> "Like G but pointing down"
            'R' -> "Index and middle crossed"
            'S' -> "Closed fist with thumb across fingers"
            'T' -> "Thumb between index and middle"
            'U' -> "Index and middle fingers together, up"
            'V' -> "Index and middle fingers apart, up"
            'W' -> "Three fingers extended"
            'X' -> "Index finger curved"
            'Y' -> "Thumb and pinky extended"
            'Z' -> "Index finger traces letter Z"
            else -> "Sign for letter $letter"
        }
    }

    private fun getSignTips(letter: Char): String {
        return when (letter) {
            'A' -> "Keep thumb to the side, not on top"
            'B' -> "Fingers should be straight and together"
            'C' -> "Make sure curve is clear and visible"
            'D' -> "Keep index finger straight"
            'J', 'Z' -> "Trace the letter clearly in the air"
            else -> "Practice slow, deliberate movements"
        }
    }

    data class SignReference(
        val letter: String,
        val description: String,
        val tips: String,
        var isExpanded: Boolean = false
    )

    inner class SignReferenceAdapter(private val signs: List<SignReference>) :
        RecyclerView.Adapter<SignReferenceAdapter.ViewHolder>() {

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val binding = ItemSignReferenceBinding.inflate(
                LayoutInflater.from(parent.context),
                parent,
                false
            )
            return ViewHolder(binding)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            holder.bind(signs[position])
        }

        override fun getItemCount() = signs.size

        inner class ViewHolder(private val binding: ItemSignReferenceBinding) :
            RecyclerView.ViewHolder(binding.root) {

            fun bind(sign: SignReference) {
                binding.tvLetter.text = sign.letter
                binding.tvDescription.text = sign.description
                binding.tvTips.text = "💡 ${sign.tips}"
                
                // Set visibility based on the state in the data object
                binding.expandedContent.visibility = if (sign.isExpanded) View.VISIBLE else View.GONE
                binding.tvTapHint.visibility = if (sign.isExpanded) View.GONE else View.VISIBLE

                binding.root.setOnClickListener {
                    val position = adapterPosition
                    if (position != RecyclerView.NO_POSITION) {
                        // Toggle the expanded state in the data object
                        signs[position].isExpanded = !signs[position].isExpanded
                        
                        // Notify that this item has changed so it re-binds
                        notifyItemChanged(position)
                    }
                }
            }
        }
    }
}