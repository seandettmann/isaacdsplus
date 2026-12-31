package io.github.isaacrecomp;

/** One idle array. The render thread takes exclusive ownership until submit.
 * The UI returns it only after Bitmap.setPixels has copied the frame. */
final class DsFrameBuffer {
    private int[] idle;
    synchronized int[] take(int height) {
        if (height < 240 || height > 960) return null;
        int[] result = idle;
        idle = null;
        return result != null && result.length == 640 * height ? result : new int[640 * height];
    }
    synchronized void release(int[] frame) { idle = frame; }
    synchronized void clear() { idle = null; }
}
