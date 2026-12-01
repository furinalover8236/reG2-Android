package io.github.furinalover8236.reg2;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.util.SparseArray;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;

import java.util.ArrayList;
import java.util.List;

/** Two-thumb controls drawn over SDL; the native side receives one virtual gamepad. */
final class TouchControls extends View {
    private static final int A = 1 << 0, B = 1 << 1, X = 1 << 2, Y = 1 << 3;
    private static final int START = 1 << 6, LB = 1 << 9, RB = 1 << 10;
    private static final int UP = 1 << 11, DOWN = 1 << 12, LEFT = 1 << 13, RIGHT = 1 << 14;
    private static final int MENU = 0, CLASSIC = 1, TWIN = 2, CAR = 3;
    private static final int LT = 4, RT = 5;
    private static final long MIN_PRESS_MS = 50;

    private static final class ButtonDef {
        final String label;
        final int bit, axis, mode, right, bottom, top, size;
        boolean down;
        int owners;
        long pressedAt;
        Runnable release;

        ButtonDef(String label, int bit, int axis, int mode, int right, int bottom, int top, int size) {
            this.label = label;
            this.bit = bit;
            this.axis = axis;
            this.mode = mode;
            this.right = right;
            this.bottom = bottom;
            this.top = top;
            this.size = size;
        }
    }

    private static ButtonDef button(String label, int bit, int mode, int right, int bottom, int size) {
        return new ButtonDef(label, bit, -1, mode, right, bottom, -1, size);
    }

    private static ButtonDef axis(String label, int axis, int mode, int right, int bottom, int size) {
        return new ButtonDef(label, 0, axis, mode, right, bottom, -1, size);
    }

    private static ButtonDef topButton(String label, int bit, int right, int top, int size) {
        return new ButtonDef(label, bit, -1, -1, right, -1, top, size);
    }

    private final GameActivity activity;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final SparseArray<Pointer> pointers = new SparseArray<>();
    private final List<ButtonDef> defs = new ArrayList<>();
    private final List<ButtonDef> menuDefs = new ArrayList<>();
    private final ArrayList<Placed> placed = new ArrayList<>();
    private final int[] axes = new int[6];
    private int buttons;
    private int mode = MENU;
    private float scale = 1f;
    private int placedWidth, placedHeight;

    private static final class Placed {
        final ButtonDef def;
        final float x, y, radius;

        Placed(ButtonDef def, float x, float y, float radius) {
            this.def = def;
            this.x = x;
            this.y = y;
            this.radius = radius;
        }
    }

    private static final class Pointer {
        ButtonDef button;
        int stick = -1;
        float originX, originY;
    }

    TouchControls(GameActivity activity) {
        super(activity);
        this.activity = activity;
        setContentDescription("GTA2 touch controls");
        defs.add(button("ATTACK", A, CLASSIC, 24, 28, 92));
        defs.add(button("JUMP", B, CLASSIC, 132, 22, 68));
        defs.add(button("ENTER", Y, CLASSIC, 30, 136, 68));
        defs.add(button("◀", LB, CLASSIC, 128, 112, 56));
        defs.add(button("▶", RB, CLASSIC, 108, 184, 56));
        defs.add(button("JUMP", B, TWIN, 20, 20, 64));
        defs.add(button("ENTER", Y, TWIN, 20, 96, 64));
        defs.add(button("◀", LB, TWIN, 84, 172, 56));
        defs.add(button("▶", RB, TWIN, 20, 172, 56));
        defs.add(axis("GAS", RT, CAR, 24, 28, 96));
        defs.add(axis("BRAKE", LT, CAR, 138, 22, 80));
        defs.add(button("HAND\nBRAKE", B, CAR, 150, 118, 64));
        defs.add(button("FIRE", A, CAR, 34, 140, 64));
        defs.add(button("HORN", X, CAR, 236, 30, 56));
        defs.add(button("EXIT", Y, CAR, 104, 210, 60));
        defs.add(topButton("❚❚", START, 16, 21, 56));
        menuDefs.add(button("OK", A, MENU, 18, 22, 84));
        menuDefs.add(button("BACK", B, MENU, 28, 128, 64));
        menuDefs.add(new ButtonDef("▲", UP, -1, MENU, 0, 0, 0, 56));
        menuDefs.add(new ButtonDef("▼", DOWN, -1, MENU, 0, 0, 0, 56));
        menuDefs.add(new ButtonDef("◀", LEFT, -1, MENU, 0, 0, 0, 56));
        menuDefs.add(new ButtonDef("▶", RIGHT, -1, MENU, 0, 0, 0, 56));
        poll();
    }

    private final Runnable poll = this::poll;

    private void poll() {
        int state = activity.nativeTouchState();
        int next = (state & 2) == 0 || (state & 4) != 0 ? MENU :
                (state & 8) != 0 ? CAR : (state & 16) != 0 ? TWIN : CLASSIC;
        if (next != mode) {
            releaseAll();
            mode = next;
            placedWidth = 0;
            invalidate();
        }
        postDelayed(poll, 50);
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        releaseAll();
        placedWidth = 0;
    }

    private void layoutButtons() {
        if (placedWidth == getWidth() && placedHeight == getHeight()) return;
        placedWidth = getWidth();
        placedHeight = getHeight();
        scale = Math.max(0.65f, Math.min(getWidth() / 844f, getHeight() / 390f));
        placed.clear();
        List<ButtonDef> visible = mode == MENU ? menuDefs : defs;
        for (ButtonDef def : visible) {
            if (def.mode != -1 && def.mode != mode) continue;
            float size = def.size * scale;
            float x, y;
            if (mode == MENU && def.bit == UP || mode == MENU && def.bit == DOWN ||
                    mode == MENU && def.bit == LEFT || mode == MENU && def.bit == RIGHT) {
                float left = 12 * scale;
                float bottom = 12 * scale;
                float cell = 57 * scale;
                int row = def.bit == UP ? 0 : def.bit == DOWN ? 2 : 1;
                int col = def.bit == LEFT ? 0 : def.bit == RIGHT ? 2 : 1;
                x = left + col * cell + cell / 2;
                y = getHeight() - bottom - (3 - row - 0.5f) * cell;
            } else if (def.top >= 0) {
                x = getWidth() - def.right * scale - size / 2;
                y = getHeight() * def.top / 100f + size / 2;
            } else {
                x = getWidth() - def.right * scale - size / 2;
                y = getHeight() - def.bottom * scale - size / 2;
            }
            placed.add(new Placed(def, x, y, size / 2));
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        layoutButtons();
        if (mode != MENU) {
            drawStick(canvas, 0);
            if (mode == TWIN) drawStick(canvas, 1);
        }
        for (Placed p : placed) {
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(p.def.down ? Color.argb(210, 224, 33, 63) : Color.argb(115, 10, 10, 11));
            canvas.drawCircle(p.x, p.y, p.radius, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(Math.max(2, 2 * scale));
            paint.setColor(Color.argb(205, 255, 255, 255));
            canvas.drawCircle(p.x, p.y, p.radius, paint);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(Color.WHITE);
            paint.setTextAlign(Paint.Align.CENTER);
            paint.setTextSize((p.def.label.length() > 6 ? 9 : 12) * scale);
            String[] lines = p.def.label.split("\n");
            Paint.FontMetrics metrics = paint.getFontMetrics();
            float lineHeight = metrics.descent - metrics.ascent;
            float baseline = p.y - (lines.length * lineHeight) / 2 - metrics.ascent;
            for (String line : lines) {
                canvas.drawText(line, p.x, baseline, paint);
                baseline += lineHeight;
            }
        }
    }

    private void drawStick(Canvas canvas, int stick) {
        float radius = 65 * scale;
        float x = stick == 0 ? getWidth() * 0.16f : getWidth() * 0.70f;
        float y = getHeight() * 0.62f;
        float knobX = 0, knobY = 0;
        for (int i = 0; i < pointers.size(); i++) {
            Pointer p = pointers.valueAt(i);
            if (p.stick == stick) {
                x = p.originX;
                y = p.originY;
                int axis = stick == 0 ? 0 : 2;
                knobX = axes[axis] / 32767f * radius;
                knobY = axes[axis + 1] / 32767f * radius;
                break;
            }
        }
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Color.argb(70, 10, 10, 11));
        canvas.drawCircle(x, y, radius, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(Math.max(2, 2 * scale));
        paint.setColor(Color.argb(125, 255, 255, 255));
        canvas.drawCircle(x, y, radius, paint);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Color.argb(170, 255, 255, 255));
        canvas.drawCircle(x + knobX, y + knobY, radius / 2, paint);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        layoutButtons();
        boolean handled = false;
        int index = event.getActionIndex();
        int id = event.getPointerId(index);
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
            case MotionEvent.ACTION_POINTER_DOWN: {
                Pointer pointer = new Pointer();
                float x = event.getX(index), y = event.getY(index);
                for (Placed p : placed) {
                    float dx = x - p.x, dy = y - p.y;
                    if (dx * dx + dy * dy <= p.radius * p.radius * 1.2f) {
                        pointer.button = p.def;
                        press(p.def);
                        break;
                    }
                }
                if (pointer.button == null && mode != MENU && y > getHeight() * 0.18f) {
                    if (x < getWidth() / 2) {
                        pointer.stick = 0;
                    } else if (mode == TWIN && x < getWidth() - 96 * scale) {
                        pointer.stick = 1;
                    }
                    if (pointer.stick >= 0 && stickOwned(pointer.stick)) {
                        pointer.stick = -1;
                    }
                    if (pointer.stick >= 0) {
                        pointer.originX = x;
                        pointer.originY = y;
                    }
                }
                if (pointer.button != null || pointer.stick >= 0) {
                    pointers.put(id, pointer);
                    handled = true;
                }
                break;
            }
            case MotionEvent.ACTION_MOVE:
                for (int i = 0; i < event.getPointerCount(); i++) {
                    Pointer p = pointers.get(event.getPointerId(i));
                    if (p != null && p.stick >= 0) {
                        moveStick(p, event.getX(i), event.getY(i));
                        handled = true;
                    }
                }
                break;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_POINTER_UP:
                handled = releasePointer(id);
                break;
            case MotionEvent.ACTION_CANCEL:
                releaseAll();
                handled = true;
                break;
        }
        invalidate();
        // In a game, consume empty-space touches too so they cannot shoot through the overlay.
        return handled || mode != MENU || event.getActionMasked() == MotionEvent.ACTION_MOVE && pointers.size() > 0;
    }

    private boolean stickOwned(int stick) {
        for (int i = 0; i < pointers.size(); i++) {
            if (pointers.valueAt(i).stick == stick) return true;
        }
        return false;
    }

    private void moveStick(Pointer pointer, float x, float y) {
        float radius = 65 * scale;
        float dx = x - pointer.originX, dy = y - pointer.originY;
        float distance = (float) Math.hypot(dx, dy);
        if (distance > radius) {
            dx *= radius / distance;
            dy *= radius / distance;
        }
        int axis = pointer.stick == 0 ? 0 : 2;
        axes[axis] = Math.round(dx / radius * 32767);
        axes[axis + 1] = Math.round(dy / radius * 32767);
        if (pointer.stick == 1) axes[RT] = distance / radius >= 0.35f ? 32767 : 0;
        send();
    }

    private void press(ButtonDef def) {
        if (def.owners++ > 0) return;
        if (def.release != null) removeCallbacks(def.release);
        def.release = null;
        def.down = true;
        def.pressedAt = android.os.SystemClock.uptimeMillis();
        if (def.axis >= 0) axes[def.axis] = 32767;
        else buttons |= def.bit;
        performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
        send();
    }

    private boolean releasePointer(int id) {
        Pointer pointer = pointers.get(id);
        if (pointer == null) return false;
        pointers.remove(id);
        if (pointer.button != null) release(pointer.button);
        if (pointer.stick >= 0) {
            int axis = pointer.stick == 0 ? 0 : 2;
            axes[axis] = axes[axis + 1] = 0;
            if (pointer.stick == 1) axes[RT] = 0;
            send();
        }
        return true;
    }

    private void release(ButtonDef def) {
        if (--def.owners > 0) return;
        long delay = Math.max(0, MIN_PRESS_MS - (android.os.SystemClock.uptimeMillis() - def.pressedAt));
        def.release = () -> {
            def.down = false;
            if (def.axis >= 0) axes[def.axis] = 0;
            else buttons &= ~def.bit;
            def.release = null;
            send();
            invalidate();
        };
        postDelayed(def.release, delay);
    }

    void releaseAll() {
        pointers.clear();
        buttons = 0;
        for (int i = 0; i < axes.length; i++) axes[i] = 0;
        for (ButtonDef def : defs) clear(def);
        for (ButtonDef def : menuDefs) clear(def);
        send();
        invalidate();
    }

    private void clear(ButtonDef def) {
        if (def.release != null) removeCallbacks(def.release);
        def.release = null;
        def.owners = 0;
        def.down = false;
    }

    private void send() {
        activity.nativeTouchPad(buttons, axes[0], axes[1], axes[2], axes[3], axes[LT], axes[RT]);
    }

    void stop() {
        removeCallbacks(poll);
        releaseAll();
    }
}
