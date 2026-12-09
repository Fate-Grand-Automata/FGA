package io.github.fate_grand_automata.imaging

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import android.os.ParcelFileDescriptor
import io.github.lib_automata.Size

private const val RECORDING_FRAME_RATE = 30

// Enough for sharp UI recordings at FGA's capture size of about 720p
private const val RECORDING_BIT_RATE = 8_000_000

fun createMediaRecorder(context: Context): MediaRecorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
    MediaRecorder(context)
} else {
    @Suppress("DEPRECATION")
    MediaRecorder()
}

/**
 * Prepares this recorder to encode a video of [size] from its input surface into [output].
 * Frames go into [MediaRecorder.getSurface] once [MediaRecorder.start] has been called.
 */
fun MediaRecorder.prepareScreenRecording(size: Size, output: ParcelFileDescriptor) {
    setVideoSource(MediaRecorder.VideoSource.SURFACE)

    // Not taken from CamcorderProfile: that describes the camera and is null on some devices
    setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
    setVideoEncoder(MediaRecorder.VideoEncoder.H264)
    setVideoEncodingBitRate(RECORDING_BIT_RATE)
    setVideoFrameRate(RECORDING_FRAME_RATE)
    setVideoSize(size.width, size.height)

    setOutputFile(output.fileDescriptor)
    prepare()
}
