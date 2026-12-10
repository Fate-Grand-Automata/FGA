package io.github.fate_grand_automata.imaging

import android.annotation.SuppressLint
import android.graphics.PixelFormat
import android.media.Image
import android.media.ImageReader
import android.os.Handler
import android.os.Looper
import io.github.fate_grand_automata.util.KnownException
import io.github.lib_automata.ColorManager
import io.github.lib_automata.Pattern
import io.github.lib_automata.ScreenshotService
import org.opencv.core.CvType
import org.opencv.core.Mat
import org.opencv.imgproc.Imgproc
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Takes screenshots from the frames that [mirror] continuously renders into an [ImageReader].
 */
class ImageReaderScreenshotService(private val colorManager: ColorManager, private val mirror: ScreenMirror) :
    ScreenshotService {
    private val bufferMat = Mat()
    private val grayscaleMat = Mat()
    private val grayscalePattern = DroidCvPattern(grayscaleMat, ownsMat = false)
    private val colorMat = Mat()
    private val colorPattern = DroidCvPattern(colorMat, ownsMat = false)

    @SuppressLint("WrongConstant")
    private val imageReader = ImageReader.newInstance(
        mirror.imageSize.width,
        mirror.imageSize.height,
        PixelFormat.RGBA_8888,
        2,
    )
    private val closed = AtomicBoolean(false)

    /**
     * Guards the [Mat]s and the [imageReader] against [close] running while a screenshot is
     * being taken on the script thread. Note that the returned [Pattern]s are read by the caller
     * after the lock is released, so this covers the capture and the colour conversion only.
     */
    private val lock = Any()

    /**
     * Counted down as soon as the [mirror] hands out its first frame. Registered before
     * the mirror is started so no frame can slip past it.
     */
    private val firstFrame = CountDownLatch(1)

    /**
     * Whether a frame ever made it into [bufferMat]. Deliberately not derived from [firstFrame]:
     * the listener is dispatched on the main looper, so the latch can still be closed while a
     * frame has already been captured straight off the reader.
     */
    private var hasFrame = false

    init {
        imageReader.setOnImageAvailableListener(
            { reader ->
                firstFrame.countDown()

                // Only the first frame is waited on, so stop posting to the looper after it.
                reader.setOnImageAvailableListener(null, null)
            },
            // Explicit, because this may be constructed on a thread without a Looper
            Handler(Looper.getMainLooper()),
        )
    }

    /**
     * Whether [mirror] is rendering into [imageReader]. False means no frame will ever arrive.
     */
    val isMirroring = mirror.start(imageReader.surface) { close() }

    override fun takeScreenshot(): Pattern = synchronized(lock) {
        /*
         * The mirror can stop at any moment, e.g. the system revokes the projection or the
         * Shizuku service dies. [close] releases the Mats when that happens, and a released Mat
         * is empty, which is what blows up in cvtColor below. A closed ImageReader hands out
         * null images instead of throwing, so this is the only place the script gets to hear
         * about it.
         */
        if (closed.get()) {
            throw KnownException(mirror.stoppedReason)
        }

        screenshotIntoBuffer()

        if (colorManager.isColor) {
            Imgproc.cvtColor(bufferMat, colorMat, Imgproc.COLOR_RGBA2BGR)

            colorPattern
        } else {
            Imgproc.cvtColor(bufferMat, grayscaleMat, Imgproc.COLOR_RGBA2GRAY)

            grayscalePattern
        }
    }

    private fun screenshotIntoBuffer() {
        val image = imageReader.acquireLatestImage()
            ?: awaitFirstImage()
            /*
             * Nothing new since the last call, which just means the screen didn't change.
             * [bufferMat] still holds the previous frame.
             */
            ?: return

        image.use {
            val plane = it.planes[0]
            val buffer = plane.buffer

            val rowStride = plane.rowStride.toLong()

            // Buffer memory isn't copied by OpenCV
            Mat(it.height, it.width, CvType.CV_8UC4, buffer, rowStride)
                .use { tempMat ->
                    tempMat.copyTo(bufferMat)
                }
        }

        hasFrame = true
    }

    /**
     * The [mirror] needs a moment after being started before the system composes the
     * first frame into it. Until that happens, [ImageReader.acquireLatestImage] returns `null`
     * and [bufferMat] stays empty, which used to blow up in `cvtColor` further down.
     *
     * Only the very first frame is worth waiting for; afterwards a `null` image simply means
     * the screen contents didn't change.
     */
    private fun awaitFirstImage(): Image? {
        if (hasFrame) {
            return null
        }

        if (!isMirroring) {
            throw KnownException(KnownException.Reason.NoVirtualDisplay)
        }

        if (!firstFrame.await(FIRST_FRAME_TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
            throw KnownException(KnownException.Reason.NoScreenshotReceived)
        }

        /*
         * close() counts the latch down too, so a mirror stopping mid-wait doesn't
         * leave the script sitting here for the full timeout.
         */
        if (closed.get()) {
            throw KnownException(mirror.stoppedReason)
        }

        return imageReader.acquireLatestImage()
            ?: throw KnownException(KnownException.Reason.NoScreenshotReceived)
    }

    override fun close() {
        /*
         * Closing the mirror can make it report a stop, which lands right back here. That's also
         * how close() is reached when the mirror stops on its own.
         */
        if (!closed.compareAndSet(false, true)) {
            return
        }

        /*
         * Happens before taking the lock: a script thread waiting for the first frame has to be
         * let go before it can hand the lock over.
         */
        firstFrame.countDown()

        synchronized(lock) {
            bufferMat.release()
            grayscaleMat.release()
            grayscalePattern.close()
            colorMat.release()
            colorPattern.close()

            mirror.close()

            imageReader.close()
        }
    }

    override fun startRecording() = mirror.startRecording()

    companion object {
        private const val FIRST_FRAME_TIMEOUT_SECONDS = 3L
    }
}
