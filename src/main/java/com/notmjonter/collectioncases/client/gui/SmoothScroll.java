package com.notmjonter.collectioncases.client.gui;

final class SmoothScroll {
    private double position;
    private long lastFrame;

    int update(double target, int maximum) {
        long now = System.nanoTime();
        double seconds = lastFrame == 0 ? 0 : Math.min(0.05D, (now - lastFrame) / 1_000_000_000.0D);
        lastFrame = now;
        target = Math.clamp(target, 0, maximum);
        position = Math.clamp(position, 0, maximum);
        // Ease at the same speed regardless of frame rate.
        position += (target - position) * -Math.expm1(-18.0D * seconds);
        if (Math.abs(target - position) < 0.1D) position = target;
        return (int) Math.round(position);
    }

    void reset(double value) {
        position = value;
        lastFrame = 0;
    }
}
