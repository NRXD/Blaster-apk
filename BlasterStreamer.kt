package com.blaster.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.camera2.*
import android.graphics.ImageFormat
import android.media.*
import android.os.Handler
import android.os.HandlerThread
import kotlinx.coroutines.*
import java.io.File
import java.nio.ByteBuffer

class BlasterStreamer(private val ctx: Context) {

    private val cacheDir = ctx.cacheDir

    fun recordMic(seconds: Int): File? = try {
        val out = File(cacheDir, "mic_${System.currentTimeMillis()}.mp4")
        val recorder = MediaRecorder().apply {
            setAudioSource(MediaRecorder.AudioSource.MIC)
            setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            setAudioSamplingRate(44100)
            setAudioEncodingBitRate(128000)
            setOutputFile(out.absolutePath)
            prepare()
        }
        recorder.start()
        Thread.sleep(seconds * 1000L)
        recorder.stop()
        recorder.release()
        out
    } catch (_: Exception) { null }

    fun takePhoto(useFront: Boolean): File? {
        val out = File(cacheDir, "photo_${System.currentTimeMillis()}.jpg")
        val thread = HandlerThread("cam_photo").also { it.start() }
        val handler = Handler(thread.looper)
        var captured = false
        try {
            val manager = ctx.getSystemService(Context.CAMERA_SERVICE) as CameraManager
            val cameraId = selectCamera(manager, useFront) ?: return null
            val reader = ImageReader.newInstance(1280, 720, ImageFormat.JPEG, 1)
            reader.setOnImageAvailableListener({ ir ->
                val image = ir.acquireLatestImage() ?: return@setOnImageAvailableListener
                val buf: ByteBuffer = image.planes[0].buffer
                val bytes = ByteArray(buf.remaining()).also { buf.get(it) }
                out.writeBytes(bytes)
                image.close()
                captured = true
            }, handler)

            manager.openCamera(cameraId, object : CameraDevice.StateCallback() {
                override fun onOpened(device: CameraDevice) {
                    device.createCaptureSession(listOf(reader.surface), object : CameraCaptureSession.StateCallback() {
                        override fun onConfigured(session: CameraCaptureSession) {
                            val req = device.createCaptureRequest(CameraDevice.TEMPLATE_STILL_CAPTURE).apply {
                                addTarget(reader.surface)
                                set(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE)
                                set(CaptureRequest.CONTROL_AE_MODE, CaptureRequest.CONTROL_AE_MODE_ON)
                            }
                            session.capture(req.build(), null, handler)
                        }
                        override fun onConfigureFailed(session: CameraCaptureSession) {}
                    }, handler)
                }
                override fun onDisconnected(device: CameraDevice) { device.close() }
                override fun onError(device: CameraDevice, error: Int) { device.close() }
            }, handler)

            val deadline = System.currentTimeMillis() + 8000
            while (!captured && System.currentTimeMillis() < deadline) Thread.sleep(100)
        } catch (_: Exception) { return null }
        finally { thread.quitSafely() }

        return if (out.exists() && out.length() > 0) out else null
    }

    fun recordVideo(useFront: Boolean, seconds: Int): File? {
        val out = File(cacheDir, "vid_${System.currentTimeMillis()}.mp4")
        val thread = HandlerThread("cam_video").also { it.start() }
        val handler = Handler(thread.looper)
        var camDevice: CameraDevice? = null
        return try {
            val manager = ctx.getSystemService(Context.CAMERA_SERVICE) as CameraManager
            val cameraId = selectCamera(manager, useFront) ?: return null

            val recorder = MediaRecorder().apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setVideoSource(MediaRecorder.VideoSource.SURFACE)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setVideoEncoder(MediaRecorder.VideoEncoder.H264)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setVideoSize(1280, 720)
                setVideoFrameRate(30)
                setVideoEncodingBitRate(2_000_000)
                setAudioSamplingRate(44100)
                setOutputFile(out.absolutePath)
                prepare()
            }

            manager.openCamera(cameraId, object : CameraDevice.StateCallback() {
                override fun onOpened(device: CameraDevice) {
                    camDevice = device
                    device.createCaptureSession(listOf(recorder.surface), object : CameraCaptureSession.StateCallback() {
                        override fun onConfigured(session: CameraCaptureSession) {
                            val req = device.createCaptureRequest(CameraDevice.TEMPLATE_RECORD).apply {
                                addTarget(recorder.surface)
                            }
                            session.setRepeatingRequest(req.build(), null, handler)
                            recorder.start()
                        }
                        override fun onConfigureFailed(session: CameraCaptureSession) {}
                    }, handler)
                }
                override fun onDisconnected(device: CameraDevice) { device.close() }
                override fun onError(device: CameraDevice, error: Int) { device.close() }
            }, handler)

            Thread.sleep(seconds * 1000L)
            recorder.stop()
            recorder.release()
            camDevice?.close()
            thread.quitSafely()
            out
        } catch (_: Exception) {
            camDevice?.close()
            thread.quitSafely()
            null
        }
    }

    fun takeScreenshot(): File? {
        val projection = BlasterProjectionHolder.projection ?: return null
        return try {
            val metrics = ctx.resources.displayMetrics
            val w = metrics.widthPixels; val h = metrics.heightPixels
            val out = File(cacheDir, "screen_${System.currentTimeMillis()}.png")
            val reader = ImageReader.newInstance(w, h, PixelFormat.RGBA_8888, 1)
            val vd = projection.createVirtualDisplay("blaster_scr", w, h, metrics.densityDpi, 0, reader.surface, null, null)
            Thread.sleep(600)
            val image = reader.acquireLatestImage()
            if (image != null) {
                val plane = image.planes[0]
                val rowPad = plane.rowStride - plane.pixelStride * w
                val bmp = Bitmap.createBitmap(w + rowPad / plane.pixelStride, h, Bitmap.Config.ARGB_8888)
                bmp.copyPixelsFromBuffer(plane.buffer)
                out.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 90, it) }
                image.close()
            }
            vd.release()
            if (out.exists() && out.length() > 0) out else null
        } catch (_: Exception) { null }
    }

    private fun selectCamera(manager: CameraManager, useFront: Boolean): String? {
        val facing = if (useFront) CameraCharacteristics.LENS_FACING_FRONT else CameraCharacteristics.LENS_FACING_BACK
        return manager.cameraIdList.firstOrNull {
            manager.getCameraCharacteristics(it).get(CameraCharacteristics.LENS_FACING) == facing
        }
    }
}

object BlasterProjectionHolder {
    var projection: android.media.projection.MediaProjection? = null
}
