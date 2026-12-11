package com.scrollguard.app

import androidx.annotation.OptIn
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.label.ImageLabeling
import com.google.mlkit.vision.label.defaults.ImageLabelerOptions
import kotlin.math.abs

class JaiNamazAnalyzer(
    private val onFeedback: (String) -> Unit,
    private val onVerified: () -> Unit
) : ImageAnalysis.Analyzer {

    private val labeler = ImageLabeling.getClient(
        ImageLabelerOptions.Builder().setConfidenceThreshold(0.50f).build()
    )
    private var consecutiveHits = 0
    private var lastProcessedMs = 0L
    private var completed = false

    private val MAT_LABELS = setOf(
        "rug", "carpet", "mat", "textile", "fabric", "pattern",
        "woven", "tapestry", "blanket", "linens", "prayer"
    )
    private val REJECT_ONLY_LABELS = setOf("floor", "flooring", "tile", "hardwood", "wall", "concrete")

    @OptIn(ExperimentalGetImage::class)
    override fun analyze(imageProxy: ImageProxy) {
        val now = System.currentTimeMillis()
        if (completed || now - lastProcessedMs < 450L) {
            imageProxy.close()
            return
        }
        lastProcessedMs = now

        val mediaImage = imageProxy.image
        if (mediaImage == null) {
            imageProxy.close()
            return
        }

        val textureScore = estimateTextureVariance(imageProxy)
        if (textureScore < 14.0) {
            consecutiveHits = 0
            onFeedback("Plain surface detected — point directly at your Jai Namaz.")
            imageProxy.close()
            return
        }

        val inputImage = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
        labeler.process(inputImage)
            .addOnSuccessListener { labels ->
                val names = labels.map { it.text.lowercase() }
                val hasMatLabel = names.any { label -> MAT_LABELS.any { kw -> label.contains(kw) } }
                val onlyFloor = names.isNotEmpty() && !hasMatLabel &&
                    names.any { label -> REJECT_ONLY_LABELS.any { kw -> label.contains(kw) } }

                if (hasMatLabel) {
                    consecutiveHits++
                    onFeedback("Jai Namaz detected ($consecutiveHits/3) — hold steady...")
                    if (consecutiveHits >= 3 && !completed) {
                        completed = true
                        onVerified()
                    }
                } else {
                    consecutiveHits = 0
                    val msg = if (onlyFloor) {
                        "Floor detected, not a Jai Namaz. Aim at the prayer mat."
                    } else {
                        "No Jai Namaz detected yet (${names.take(2).joinToString()})."
                    }
                    onFeedback(msg)
                }
            }
            .addOnCompleteListener {
                imageProxy.close()
            }
    }

    private fun estimateTextureVariance(imageProxy: ImageProxy): Double {
        val plane = imageProxy.planes.firstOrNull() ?: return 0.0
        val buffer = plane.buffer
        val step = 16
        var prev = -1
        var diffSum = 0L
        var count = 0
        var i = 0
        val limit = buffer.remaining()
        while (i < limit) {
            val v = buffer.get(i).toInt() and 0xFF
            if (prev >= 0) {
                diffSum += abs(v - prev)
                count++
            }
            prev = v
            i += step
        }
        return if (count == 0) 0.0 else diffSum.toDouble() / count
    }
}
