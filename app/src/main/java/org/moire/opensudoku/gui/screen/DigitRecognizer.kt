/*
 * This file is part of Open Sudoku - an open-source Sudoku game.
 * Copyright (C) 2026 by Open Sudoku authors.
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the
 * Free Software Foundation, either version 3 of the License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or
 * FITNESS FOR A PARTICULAR PURPOSE.  See the GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package org.moire.opensudoku.gui.screen

import android.content.Context
import org.opencv.core.Mat
import org.opencv.core.Size
import org.opencv.imgproc.Imgproc
import org.tensorflow.lite.Interpreter
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.MappedByteBuffer
import java.nio.channels.FileChannel

/**
 * Recognizes digits in a Sudoku cell using a TensorFlow Lite MNIST model.
 */
class DigitRecognizer(context: Context) {
    private val interpreter: Interpreter

    init {
        val modelFile = loadModelFile(context, "mnist.tflite")
        val options = Interpreter.Options()
        interpreter = Interpreter(modelFile, options)

        // Debug logging
        val inputShape = interpreter.getInputTensor(0).shape()
        val outputShape = interpreter.getOutputTensor(0).shape()
        android.util.Log.d("DigitRecognizer", "Input shape: ${inputShape.contentToString()}")
        android.util.Log.d("DigitRecognizer", "Output shape: ${outputShape.contentToString()}")
    }

    private fun loadModelFile(context: Context, modelName: String): MappedByteBuffer {
        context.assets.openFd(modelName).use { fileDescriptor ->
            val inputStream = FileInputStream(fileDescriptor.fileDescriptor)
            val fileChannel = inputStream.channel
            val startOffset = fileDescriptor.startOffset
            val declaredLength = fileDescriptor.declaredLength
            return fileChannel.map(FileChannel.MapMode.READ_ONLY, startOffset, declaredLength)
        }
    }

    /**
     * Classifies a digit from an image of a single Sudoku cell.
     *
     * @param cellMat The image of the cell (grayscale, already thresholded and inverted).
     * @return The recognized digit (1-9) or 0 if it's considered empty or not a digit.
     */
    fun classify(cellMat: Mat): Int {
        // 1. Pre-process: Resize to model expected size
        val inputTensor = interpreter.getInputTensor(0)
        val shape = inputTensor.shape() // Typically [1, 28, 28, 1] for MNIST
        val h = shape[1]
        val w = shape[2]

        val resized = Mat()
        Imgproc.resize(cellMat, resized, Size(w.toDouble(), h.toDouble()))

        // 2. Prepare input buffer (4 bytes per float)
        val inputBuffer = ByteBuffer.allocateDirect(4 * h * w)
        inputBuffer.order(ByteOrder.nativeOrder())

        // 3. Normalize pixel values to [0, 1]
        // Some models expect black background, white digit.
        // SudokuScanActivity already does Imgproc.THRESH_BINARY_INV + Imgproc.THRESH_OTSU
        // so it should be white digit on black background.
        for (row in 0 until h) {
            for (col in 0 until w) {
                val pixelValue = resized.get(row, col)[0]
                inputBuffer.putFloat(pixelValue.toFloat() / 255.0f)
            }
        }

        // 4. Run inference
        val outputTensor = interpreter.getOutputTensor(0)
        val outputShape = outputTensor.shape()
        // For MNIST it's typically [1, 10]
        val numClasses = outputShape[outputShape.size - 1]
        
        val output = Array(1) { FloatArray(numClasses) }
        interpreter.run(inputBuffer, output)

        // 5. Get prediction
        val probabilities = output[0]
        val maxIndex = probabilities.indices.maxByOrNull { probabilities[it] } ?: 0
        val maxProbability = probabilities[maxIndex]

        if (maxProbability > 0.1) {
            android.util.Log.d("DigitRecognizer", "Predicted: $maxIndex, prob: $maxProbability")
        }

        // MNIST: index 0 is digit '0', index 1 is digit '1', etc.
        // We only care about 1-9 for Sudoku.
        return if (maxIndex in 1..9 && maxProbability > 0.5) {
            maxIndex
        } else {
            0
        }
    }

    fun close() {
        interpreter.close()
    }
}
