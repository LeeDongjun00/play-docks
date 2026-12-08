package me.magnum.melonds.y700.haptictest;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.os.SystemClock;
import android.os.Vibrator;
import android.os.VibratorManager;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;

/** Temporary real-device input test; never opens a ROM or changes saved games. */
public final class HapticSmoke extends Instrumentation {
    @Override public void onCreate(Bundle arguments) { super.onCreate(arguments); start(); }

    @Override public void onStart() {
        Bundle result = new Bundle();
        Activity activity = null;
        try {
            Intent intent = new Intent(Intent.ACTION_MAIN).setClassName("me.magnum.melonds.y700.dev", "me.magnum.melonds.ui.romlist.RomListActivity");
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            activity = startActivitySync(intent);
            waitForIdleSync();
            ClassLoader loader = getTargetContext().getClassLoader();
            String prefix = "me.magnum.melonds.";
            Class<?> repositoryType = loader.loadClass(prefix + "domain.repositories.SettingsRepository");
            Object repository = Proxy.newProxyInstance(loader, new Class<?>[]{repositoryType}, (p, method, args) -> {
                if (method.getName().equals("getTouchHapticFeedbackStrength")) return 30;
                if (method.getName().equals("toString")) return "HapticSmokeSettings";
                throw new UnsupportedOperationException(method.getName());
            });
            Class<?> delegateType = loader.loadClass(prefix + "common.vibration.VibratorDelegate");
            Vibrator hardware = getTargetContext().getSystemService(VibratorManager.class).getDefaultVibrator();
            Object delegate = loader.loadClass(prefix + "common.vibration.Api26VibratorDelegate").getConstructor(Vibrator.class).newInstance(hardware);
            Class<?> touchType = loader.loadClass(prefix + "common.vibration.TouchVibrator");
            Object touch = touchType.getConstructor(delegateType, repositoryType).newInstance(delegate, repository);
            Class<?> listenerType = loader.loadClass(prefix + "ui.emulator.input.IInputListener");
            List<String> events = new ArrayList<>();
            Object listener = Proxy.newProxyInstance(loader, new Class<?>[]{listenerType}, (p, method, args) -> {
                if (method.getName().equals("onKeyPress") || method.getName().equals("onKeyReleased")) events.add(method.getName() + ":" + args[0]);
                return null;
            });
            Class<?> inputType = loader.loadClass(prefix + "domain.model.Input");
            Object a = inputType.getField("A").get(null);
            Object single = loader.loadClass(prefix + "ui.emulator.input.SingleButtonInputHandler")
                .getConstructor(listenerType, inputType, boolean.class, touchType).newInstance(listener, a, true, touch);
            Object dpad = loader.loadClass(prefix + "ui.emulator.input.DpadInputHandler")
                .getConstructor(listenerType, boolean.class, touchType).newInstance(listener, true, touch);
            Activity target = activity;
            ImageView[] buttons = new ImageView[2];
            runOnMainSync(() -> {
                FrameLayout root = new FrameLayout(target);
                root.setBackgroundColor(Color.rgb(20, 24, 22));
                for (int i = 0; i < 2; i++) {
                    buttons[i] = new ImageView(target);
                    buttons[i].setBackgroundColor(i == 0 ? Color.rgb(45, 100, 80) : Color.rgb(60, 70, 100));
                    buttons[i].setContentDescription(i == 0 ? "Temporary A haptic test" : "Temporary D-pad haptic test");
                    buttons[i].setOnTouchListener((View.OnTouchListener) (i == 0 ? single : dpad));
                    FrameLayout.LayoutParams size = new FrameLayout.LayoutParams(240, 240);
                    size.leftMargin = 80 + i * 300; size.topMargin = 160;
                    root.addView(buttons[i], size);
                }
                target.setContentView(root);
            });
            for (int i = 0; i < 60; i++) {
                boolean[] ready = {false};
                runOnMainSync(() -> ready[0] = buttons[0].getWidth() > 0 && buttons[1].getWidth() > 0 && buttons[0].hasWindowFocus());
                if (ready[0]) break;
                SystemClock.sleep(100);
            }
            runOnMainSync(() -> {
                if (buttons[1].getWidth() == 0 || !buttons[1].hasWindowFocus()) throw new AssertionError("Unlock and wake the device before the test");
                buttons[0].setHapticFeedbackEnabled(true); buttons[1].setHapticFeedbackEnabled(true);
            });
            press(buttons[0], 120);
            SystemClock.sleep(150);
            press(buttons[1], 1200);
            SystemClock.sleep(150);
            if (!events.contains("onKeyPress:A") || !events.contains("onKeyReleased:A")) throw new AssertionError("A input lost: " + events);
            if (events.size() != 4) throw new AssertionError("Unexpected repeated input on hold: " + events);
            result.putString("stream", "PASS: Physical-device SingleButton and D-pad MotionEvent dispatch, press/release input preserved; 1.2-second hold emitted one down and one up. No ROM opened. Events=" + events + "\n");
            finish(Activity.RESULT_OK, result);
        } catch (Throwable e) {
            result.putString("stream", "FAIL: " + android.util.Log.getStackTraceString(e));
            finish(Activity.RESULT_CANCELED, result);
        } finally {
            Activity target = activity;
            if (target != null) runOnMainSync(target::finish);
        }
    }

    private void press(View view, long duration) {
        long down = SystemClock.uptimeMillis();
        runOnMainSync(() -> send(view, MotionEvent.ACTION_DOWN, down));
        SystemClock.sleep(duration);
        runOnMainSync(() -> send(view, MotionEvent.ACTION_UP, down));
    }
    private void send(View view, int action, long down) {
        MotionEvent event = MotionEvent.obtain(down, SystemClock.uptimeMillis(), action, view.getWidth()/2f, view.getHeight()/5f, 0);
        try { if (!view.dispatchTouchEvent(event)) throw new AssertionError("Input not consumed"); }
        finally { event.recycle(); }
    }
}
