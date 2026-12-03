package com.echo.accessibility.audio

import android.content.res.AssetManager
import org.tensorflow.lite.DataType
import org.tensorflow.lite.Interpreter
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.channels.FileChannel

internal class YamnetClassifier private constructor(
    private val interpreter: Interpreter,
    private val labelIndices: Map<SoundCategory, List<Int>>,
    labelCount: Int,
) : AutoCloseable {
    private val input = ByteBuffer.allocateDirect(WINDOW_SAMPLES * Float.SIZE_BYTES)
        .order(ByteOrder.nativeOrder())
    private val inputFloats = input.asFloatBuffer()
    private val output = ByteBuffer.allocateDirect(labelCount * Float.SIZE_BYTES)
        .order(ByteOrder.nativeOrder())
    private val outputFloats = output.asFloatBuffer()

    fun classify(pcm: ShortArray): Map<SoundCategory, Float> {
        for (index in pcm.indices) inputFloats.put(index, pcm[index] / 32768f)
        input.rewind()
        output.rewind()
        interpreter.run(input, output)
        return labelIndices.mapValues { (_, indices) ->
            indices.maxOf { outputFloats.get(it) }
        }
    }

    override fun close() = interpreter.close()

    companion object {
        const val SAMPLE_RATE = 16_000
        const val WINDOW_SAMPLES = 15_600
        const val HOP_SAMPLES = 7_680

        private val labelsByCategory = mapOf(
            SoundCategory.DOORBELL to listOf("Doorbell", "Ding-dong"),
            SoundCategory.HORN to listOf("Vehicle horn, car horn, honking", "Air horn, truck horn"),
            SoundCategory.ALARM to listOf("Alarm clock", "Ringtone"),
        )

        fun open(assets: AssetManager): YamnetClassifier {
            val labels = assets.open("yamnet/labels.txt").bufferedReader().use { it.readLines() }
            val indices = labelsByCategory.mapValues { (_, names) ->
                names.map { name -> labels.indexOf(name).also { check(it >= 0) } }
            }
            val model = assets.openFd("yamnet/yamnet.tflite").use { asset ->
                FileInputStream(asset.fileDescriptor).channel.use { channel ->
                    channel.map(FileChannel.MapMode.READ_ONLY, asset.startOffset, asset.length)
                }
            }
            val interpreter = Interpreter(model, Interpreter.Options().setNumThreads(2))
            try {
                check(interpreter.inputTensorCount == 1 && interpreter.outputTensorCount == 1)
                val input = interpreter.getInputTensor(0)
                val output = interpreter.getOutputTensor(0)
                check(input.dataType() == DataType.FLOAT32 && input.shape().contentEquals(intArrayOf(WINDOW_SAMPLES)))
                check(output.dataType() == DataType.FLOAT32 && output.shape().contentEquals(intArrayOf(1, labels.size)))
                return YamnetClassifier(interpreter, indices, labels.size)
            } catch (error: Exception) {
                interpreter.close()
                throw error
            }
        }
    }
}
