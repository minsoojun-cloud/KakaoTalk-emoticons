package com.minsoojun.kakaostickerstudio;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.View;

/**
 * Interactive touch-friendly photo crop view with 4 draggable corners,
 * draggable move region, rule-of-thirds guides, and optional aspect ratio lock.
 */
public class PhotoCropView extends View {

    private Bitmap sourceBitmap;
    private final RectF imgRect = new RectF();
    private final RectF cropRect = new RectF();

    private final Paint scrimPaint = new Paint();
    private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint handleFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint handleStrokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private static final int MODE_NONE = 0;
    private static final int MODE_MOVE = 1;
    private static final int MODE_TL = 2;
    private static final int MODE_TR = 3;
    private static final int MODE_BL = 4;
    private static final int MODE_BR = 5;

    private int dragMode = MODE_NONE;
    private float lastX = 0f;
    private float lastY = 0f;
    private float aspectRatio = 0f; // 0 = free, 1.0f = 1:1, 0.75f = 3:4
    private final float density;

    public PhotoCropView(Context context) {
        super(context);
        density = context.getResources().getDisplayMetrics().density;

        scrimPaint.setColor(Color.argb(150, 15, 23, 42));
        borderPaint.setColor(Color.WHITE);
        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setStrokeWidth(2.5f * density);

        gridPaint.setColor(Color.argb(130, 255, 255, 255));
        gridPaint.setStyle(Paint.Style.STROKE);
        gridPaint.setStrokeWidth(1f * density);

        handleFillPaint.setColor(Color.parseColor("#2563EB"));
        handleFillPaint.setStyle(Paint.Style.FILL);

        handleStrokePaint.setColor(Color.WHITE);
        handleStrokePaint.setStyle(Paint.Style.STROKE);
        handleStrokePaint.setStrokeWidth(2.5f * density);
    }

    public void setBitmap(Bitmap bmp) {
        this.sourceBitmap = bmp;
        computeInitialRects();
        invalidate();
    }

    public void setAspectRatio(float ratio) {
        this.aspectRatio = ratio;
        if (imgRect.width() <= 0 || imgRect.height() <= 0) return;
        if (ratio <= 0f) {
            resetCropFull();
            return;
        }
        float cx = cropRect.centerX();
        float cy = cropRect.centerY();
        float targetW = cropRect.width();
        float targetH = targetW / ratio;
        if (targetH > imgRect.height()) {
            targetH = imgRect.height() * 0.9f;
            targetW = targetH * ratio;
        }
        if (targetW > imgRect.width()) {
            targetW = imgRect.width() * 0.9f;
            targetH = targetW / ratio;
        }
        cropRect.set(cx - targetW / 2f, cy - targetH / 2f, cx + targetW / 2f, cy + targetH / 2f);
        clampMoveToImage();
        invalidate();
    }

    public void resetCropFull() {
        if (imgRect.width() <= 0 || imgRect.height() <= 0) return;
        float padX = imgRect.width() * 0.06f;
        float padY = imgRect.height() * 0.06f;
        cropRect.set(imgRect.left + padX, imgRect.top + padY, imgRect.right - padX, imgRect.bottom - padY);
        invalidate();
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        computeInitialRects();
    }

    private void computeInitialRects() {
        if (sourceBitmap == null || getWidth() <= 0 || getHeight() <= 0) return;
        float vw = getWidth() - 16f * density;
        float vh = getHeight() - 16f * density;
        float bw = sourceBitmap.getWidth();
        float bh = sourceBitmap.getHeight();
        float scale = Math.min(vw / bw, vh / bh);
        float dw = bw * scale;
        float dh = bh * scale;
        float left = (getWidth() - dw) / 2f;
        float top = (getHeight() - dh) / 2f;
        imgRect.set(left, top, left + dw, top + dh);
        resetCropFull();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        canvas.drawColor(Color.parseColor("#0F172A"));
        if (sourceBitmap == null || imgRect.isEmpty()) return;

        canvas.drawBitmap(sourceBitmap, null, imgRect, null);

        // Dark scrim outside cropRect
        canvas.drawRect(imgRect.left, imgRect.top, imgRect.right, cropRect.top, scrimPaint);
        canvas.drawRect(imgRect.left, cropRect.bottom, imgRect.right, imgRect.bottom, scrimPaint);
        canvas.drawRect(imgRect.left, cropRect.top, cropRect.left, cropRect.bottom, scrimPaint);
        canvas.drawRect(cropRect.right, cropRect.top, imgRect.right, cropRect.bottom, scrimPaint);

        // Rule of thirds lines
        float thirdW = cropRect.width() / 3f;
        float thirdH = cropRect.height() / 3f;
        canvas.drawLine(cropRect.left + thirdW, cropRect.top, cropRect.left + thirdW, cropRect.bottom, gridPaint);
        canvas.drawLine(cropRect.left + 2 * thirdW, cropRect.top, cropRect.left + 2 * thirdW, cropRect.bottom, gridPaint);
        canvas.drawLine(cropRect.left, cropRect.top + thirdH, cropRect.right, cropRect.top + thirdH, gridPaint);
        canvas.drawLine(cropRect.left, cropRect.top + 2 * thirdH, cropRect.right, cropRect.top + 2 * thirdH, gridPaint);

        // Crop border
        canvas.drawRect(cropRect, borderPaint);

        // 4 corner handles
        float r = 10f * density;
        drawHandle(canvas, cropRect.left, cropRect.top, r);
        drawHandle(canvas, cropRect.right, cropRect.top, r);
        drawHandle(canvas, cropRect.left, cropRect.bottom, r);
        drawHandle(canvas, cropRect.right, cropRect.bottom, r);
    }

    private void drawHandle(Canvas canvas, float cx, float cy, float r) {
        canvas.drawCircle(cx, cy, r, handleFillPaint);
        canvas.drawCircle(cx, cy, r, handleStrokePaint);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (sourceBitmap == null || imgRect.isEmpty()) return false;
        float x = event.getX();
        float y = event.getY();
        float hitR = 32f * density;
        float minSize = Math.min(64f * density, Math.min(imgRect.width(), imgRect.height()) * 0.5f);

        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                getParent().requestDisallowInterceptTouchEvent(true);
                lastX = x;
                lastY = y;
                if (dist(x, y, cropRect.left, cropRect.top) <= hitR) {
                    dragMode = MODE_TL;
                } else if (dist(x, y, cropRect.right, cropRect.top) <= hitR) {
                    dragMode = MODE_TR;
                } else if (dist(x, y, cropRect.left, cropRect.bottom) <= hitR) {
                    dragMode = MODE_BL;
                } else if (dist(x, y, cropRect.right, cropRect.bottom) <= hitR) {
                    dragMode = MODE_BR;
                } else if (cropRect.contains(x, y)) {
                    dragMode = MODE_MOVE;
                } else {
                    dragMode = MODE_NONE;
                }
                return true;

            case MotionEvent.ACTION_MOVE:
                float dx = x - lastX;
                float dy = y - lastY;
                lastX = x;
                lastY = y;

                if (dragMode == MODE_MOVE) {
                    cropRect.offset(dx, dy);
                    clampMoveToImage();
                } else if (dragMode == MODE_TL) {
                    cropRect.left = Math.max(imgRect.left, Math.min(cropRect.right - minSize, cropRect.left + dx));
                    cropRect.top = Math.max(imgRect.top, Math.min(cropRect.bottom - minSize, cropRect.top + dy));
                    enforceAspectFromAnchor(cropRect.right, cropRect.bottom, true, true, minSize);
                } else if (dragMode == MODE_TR) {
                    cropRect.right = Math.min(imgRect.right, Math.max(cropRect.left + minSize, cropRect.right + dx));
                    cropRect.top = Math.max(imgRect.top, Math.min(cropRect.bottom - minSize, cropRect.top + dy));
                    enforceAspectFromAnchor(cropRect.left, cropRect.bottom, false, true, minSize);
                } else if (dragMode == MODE_BL) {
                    cropRect.left = Math.max(imgRect.left, Math.min(cropRect.right - minSize, cropRect.left + dx));
                    cropRect.bottom = Math.min(imgRect.bottom, Math.max(cropRect.top + minSize, cropRect.bottom + dy));
                    enforceAspectFromAnchor(cropRect.right, cropRect.top, true, false, minSize);
                } else if (dragMode == MODE_BR) {
                    cropRect.right = Math.min(imgRect.right, Math.max(cropRect.left + minSize, cropRect.right + dx));
                    cropRect.bottom = Math.min(imgRect.bottom, Math.max(cropRect.top + minSize, cropRect.bottom + dy));
                    enforceAspectFromAnchor(cropRect.left, cropRect.top, false, false, minSize);
                }
                invalidate();
                return true;

            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                dragMode = MODE_NONE;
                getParent().requestDisallowInterceptTouchEvent(false);
                return true;
        }
        return super.onTouchEvent(event);
    }

    private void enforceAspectFromAnchor(float anchorX, float anchorY, boolean moveLeft, boolean moveTop, float minSize) {
        if (aspectRatio <= 0f) return;
        float w = Math.max(minSize, cropRect.width());
        float h = w / aspectRatio;
        if (h < minSize) {
            h = minSize;
            w = h * aspectRatio;
        }
        if (moveLeft) {
            if (anchorX - w < imgRect.left) {
                w = anchorX - imgRect.left;
                h = w / aspectRatio;
            }
            cropRect.left = anchorX - w;
        } else {
            if (anchorX + w > imgRect.right) {
                w = imgRect.right - anchorX;
                h = w / aspectRatio;
            }
            cropRect.right = anchorX + w;
        }
        if (moveTop) {
            if (anchorY - h < imgRect.top) {
                h = anchorY - imgRect.top;
                w = h * aspectRatio;
                if (moveLeft) cropRect.left = anchorX - w;
                else cropRect.right = anchorX + w;
            }
            cropRect.top = anchorY - h;
        } else {
            if (anchorY + h > imgRect.bottom) {
                h = imgRect.bottom - anchorY;
                w = h * aspectRatio;
                if (moveLeft) cropRect.left = anchorX - w;
                else cropRect.right = anchorX + w;
            }
            cropRect.bottom = anchorY + h;
        }
    }

    private void clampMoveToImage() {
        if (cropRect.left < imgRect.left) cropRect.offset(imgRect.left - cropRect.left, 0);
        if (cropRect.right > imgRect.right) cropRect.offset(imgRect.right - cropRect.right, 0);
        if (cropRect.top < imgRect.top) cropRect.offset(0, imgRect.top - cropRect.top);
        if (cropRect.bottom > imgRect.bottom) cropRect.offset(0, imgRect.bottom - cropRect.bottom);
    }

    private float dist(float x1, float y1, float x2, float y2) {
        return (float) Math.hypot(x1 - x2, y1 - y2);
    }

    public Bitmap getCroppedBitmap() {
        if (sourceBitmap == null || imgRect.width() <= 0 || imgRect.height() <= 0) return sourceBitmap;
        float scaleX = sourceBitmap.getWidth() / imgRect.width();
        float scaleY = sourceBitmap.getHeight() / imgRect.height();

        int x = Math.max(0, Math.round((cropRect.left - imgRect.left) * scaleX));
        int y = Math.max(0, Math.round((cropRect.top - imgRect.top) * scaleY));
        int w = Math.max(1, Math.round(cropRect.width() * scaleX));
        int h = Math.max(1, Math.round(cropRect.height() * scaleY));
        if (x + w > sourceBitmap.getWidth()) w = sourceBitmap.getWidth() - x;
        if (y + h > sourceBitmap.getHeight()) h = sourceBitmap.getHeight() - y;
        if (w <= 0 || h <= 0) return sourceBitmap;
        return Bitmap.createBitmap(sourceBitmap, x, y, w, h);
    }
}
