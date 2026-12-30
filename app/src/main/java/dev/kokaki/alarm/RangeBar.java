package dev.kokaki.alarm;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

/** A bar with two handles for picking which part of the sound to play. Moves in whole seconds. */
public class RangeBar extends View {
    interface Listener {
        void onRange(int startMs, int endMs);
    }

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float dp = getResources().getDisplayMetrics().density;
    private final float radius = 12 * dp;
    private int duration = 1;
    private int start;
    private int end = 1;
    private int position = -1;
    private boolean draggingStart;
    private Listener listener;

    public RangeBar(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    void setListener(Listener l) {
        listener = l;
    }

    void setRange(int startMs, int endMs, int durationMs) {
        start = startMs;
        end = endMs;
        duration = Math.max(1, durationMs);
        invalidate();
    }

    /** Where the preview is now, or -1 to hide the marker. */
    void setPosition(int ms) {
        position = ms;
        invalidate();
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        setMeasuredDimension(MeasureSpec.getSize(widthSpec), Math.round(48 * dp));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float y = getHeight() / 2f;
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeWidth(8 * dp);
        paint.setColor(getContext().getColor(R.color.soft));
        canvas.drawLine(radius, y, getWidth() - radius, y, paint);
        paint.setColor(getContext().getColor(R.color.purple));
        canvas.drawLine(x(start), y, x(end), y, paint);
        canvas.drawCircle(x(start), y, radius, paint);
        canvas.drawCircle(x(end), y, radius, paint);
        if (position >= 0) {
            paint.setColor(getContext().getColor(R.color.ink));
            paint.setStrokeWidth(3 * dp);
            canvas.drawLine(x(position), y - radius, x(position), y + radius, paint);
        }
    }

    private float x(int ms) {
        return radius + (getWidth() - 2 * radius) * Math.min(ms, duration) / duration;
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                getParent().requestDisallowInterceptTouchEvent(true);
                draggingStart = event.getX() < (x(start) + x(end)) / 2;
                move(event.getX());
                return true;
            case MotionEvent.ACTION_MOVE:
                move(event.getX());
                return true;
            case MotionEvent.ACTION_UP:
                performClick();
                return true;
            default:
                return true;
        }
    }

    @Override
    public boolean performClick() {
        return super.performClick();
    }

    private void move(float touchX) {
        float part = (touchX - radius) / Math.max(1f, getWidth() - 2 * radius);
        int seconds = Math.round(Math.max(0f, Math.min(1f, part)) * duration / 1000f);
        seconds = Math.min(seconds, duration / 1000);
        int newStart = draggingStart ? seconds * 1000 : start;
        int newEnd = draggingStart ? end : Clip.endMs(seconds, duration);
        if (newStart == start && newEnd == end) return;
        if (!Clip.isValid(newStart, newEnd, duration)) return;
        start = newStart;
        end = newEnd;
        invalidate();
        if (listener != null) listener.onRange(start, end);
    }
}
