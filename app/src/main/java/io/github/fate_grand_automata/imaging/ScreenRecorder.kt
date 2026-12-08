package io.github.fate_grand_automata.imaging

import android.content.Context
import android.media.CamcorderProfile
import android.media.MediaRecorder
import android.os.Build
import android.os.ParcelFileDescriptor
import io.github.lib_automata.Size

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

    // Copy properties not related to audio
    val profile = CamcorderProfile.get(CamcorderProfile.QUALITY_HIGH)
    setOutputFormat(profile.fileFormat)
    setVideoEncoder(profile.videoCodec)
    setVideoEncodingBitRate(profile.videoBitRate)
    setVideoFrameRate(profile.videoFrameRate)
    setVideoSize(size.width, size.height)

    setOutputFile(output.fileDescriptor)
    prepare()
}
