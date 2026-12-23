package com.moatab.app.overlay

/** 이 속도(dp/s)보다 빠르게 바깥으로 튕기면 덜 끌었어도 접는다. */
internal const val FOLD_FLING_DP = 700

/** 손을 떼기 직전 이 시간(ms) 안에 움직였어야 튕긴 것으로 본다. */
private const val FLING_WINDOW_MS = 80L

/** 최소 크기를 넘어 끈 거리와 그 속도(px/s)를 따라가, 놓았을 때 접을지 정한다. */
internal class FoldTracker {
    var over = 0f
        private set
    var velocity = 0f
        private set
    private var time = 0L

    fun reset() {
        over = 0f
        velocity = 0f
        time = 0L
    }

    fun move(next: Float, atMs: Long) {
        val elapsed = atMs - time
        if (time != 0L && elapsed > 0) {
            // 한 번의 흔들림에 튀지 않게 직전 속도와 섞는다.
            velocity = velocity * 0.4f + (next - over) * 1000f / elapsed * 0.6f
        }
        over = next
        time = atMs
    }

    /** [reach] 를 넘었거나, 넘는 중에 [fling] 보다 빠르게 튕겼으면 접는다. */
    fun shouldFold(reach: Float, fling: Float, atMs: Long): Boolean =
        over > reach || (over > 0f && velocity > fling && atMs - time <= FLING_WINDOW_MS)
}
