package io.github.moooooomin.key2launcher;

import android.appwidget.AppWidgetHost;
import android.appwidget.AppWidgetHostView;
import android.appwidget.AppWidgetProviderInfo;
import android.content.Context;
import android.view.MotionEvent;
import android.view.ViewConfiguration;

/** Hosts app widgets on the home screen; a long press on a widget starts dragging it. */
final class KeyWidgetHost extends AppWidgetHost {

    static final int HOST_ID = 1024;

    interface LongPress {
        void onWidgetLongPress(KeyWidgetView view);
    }

    private final LongPress longPress;

    KeyWidgetHost(Context context, LongPress longPress) {
        super(context, HOST_ID);
        this.longPress = longPress;
    }

    @Override
    protected AppWidgetHostView onCreateView(Context context, int appWidgetId, AppWidgetProviderInfo widget) {
        return new KeyWidgetView(context, longPress);
    }

    /** Widget view that notices long presses even though the widget handles its own touches. */
    static final class KeyWidgetView extends AppWidgetHostView {
        private final LongPress longPress;
        private final int slop;
        private float downX, downY;
        private boolean fired;
        private final Runnable check = this::fire;

        KeyWidgetView(Context context, LongPress longPress) {
            super(context);
            this.longPress = longPress;
            slop = ViewConfiguration.get(context).getScaledTouchSlop();
        }

        private void fire() {
            fired = true;
            if (longPress != null) longPress.onWidgetLongPress(this);
        }

        @Override
        public boolean onInterceptTouchEvent(MotionEvent e) {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    fired = false;
                    downX = e.getX();
                    downY = e.getY();
                    postDelayed(check, ViewConfiguration.getLongPressTimeout());
                    break;
                case MotionEvent.ACTION_MOVE:
                    if (Math.abs(e.getX() - downX) > slop || Math.abs(e.getY() - downY) > slop) removeCallbacks(check);
                    break;
                default:
                    removeCallbacks(check);
                    break;
            }
            return fired;
        }

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            if (e.getActionMasked() == MotionEvent.ACTION_UP || e.getActionMasked() == MotionEvent.ACTION_CANCEL) {
                removeCallbacks(check);
            }
            return fired || super.onTouchEvent(e);
        }
    }
}
