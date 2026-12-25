package com.example.signlanguageapp.ui.activity

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.animation.AccelerateDecelerateInterpolator
import androidx.appcompat.app.AppCompatActivity
import com.example.signlanguageapp.R
import com.example.signlanguageapp.databinding.ActivityHomeBinding

class HomeActivity : AppCompatActivity() {

    private lateinit var binding: ActivityHomeBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityHomeBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupAnimations()
        setupClickListeners()
    }

    private fun setupAnimations() {
        // Fade in and slide up animation for cards
        val cards = listOf(
            binding.cardLiveCamera,
            binding.cardUploadImage,
            binding.cardLearning,
            binding.cardHistory
        )

        cards.forEachIndexed { index, card ->
            card.apply {
                alpha = 0f
                translationY = 100f

                animate()
                    .alpha(1f)
                    .translationY(0f)
                    .setDuration(500)
                    .setStartDelay((index * 100).toLong())
                    .setInterpolator(AccelerateDecelerateInterpolator())
                    .start()
            }
        }

        // Title animation
        binding.tvTitle.apply {
            alpha = 0f
            translationY = -50f
            animate()
                .alpha(1f)
                .translationY(0f)
                .setDuration(600)
                .setInterpolator(AccelerateDecelerateInterpolator())
                .start()
        }

        binding.tvSubtitle.apply {
            alpha = 0f
            animate()
                .alpha(1f)
                .setDuration(800)
                .setStartDelay(200)
                .start()
        }
    }

    private fun setupClickListeners() {
        binding.cardLiveCamera.setOnClickListener {
            animateCardClick(it) {
                navigateToMain("LIVE_CAMERA")
            }
        }

        binding.cardUploadImage.setOnClickListener {
            animateCardClick(it) {
                navigateToMain("UPLOAD_IMAGE")
            }
        }

        binding.cardLearning.setOnClickListener {
            animateCardClick(it) {
                startActivity(Intent(this, LearningActivity::class.java))
                overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left)
            }
        }

        binding.cardHistory.setOnClickListener {
            animateCardClick(it) {
                startActivity(Intent(this, HistoryActivity::class.java))
                overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left)
            }
        }
    }

    private fun animateCardClick(view: View, action: () -> Unit) {
        view.animate()
            .scaleX(0.95f)
            .scaleY(0.95f)
            .setDuration(100)
            .withEndAction {
                view.animate()
                    .scaleX(1f)
                    .scaleY(1f)
                    .setDuration(100)
                    .withEndAction(action)
                    .start()
            }
            .start()
    }

    private fun navigateToMain(mode: String) {
        val intent = Intent(this, MainActivity::class.java).apply {
            putExtra("MODE", mode)
        }
        startActivity(intent)
        overridePendingTransition(R.anim.fade_in, R.anim.fade_out)
    }
}