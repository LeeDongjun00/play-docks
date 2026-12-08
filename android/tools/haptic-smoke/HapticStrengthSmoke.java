package me.magnum.melonds.y700.haptictest;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Intent;
import android.os.Bundle;
import android.os.ParcelFileDescriptor;
import android.os.SystemClock;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.SeekBar;
import java.io.ByteArrayOutputStream;
import java.io.FileInputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;

/** Tests the real settings widget, persisted repository and game input handlers, without loading a ROM. */
public final class HapticStrengthSmoke extends Instrumentation {
    private static final String PACKAGE = "me.magnum.melonds.y700.dev";
    private static final String PREFIX = "me.magnum.melonds.";
    private Object preference, touch, repository;
    private SeekBar seek;
    private Activity activity;
    private Integer originalStrength;
    private final List<String> inputs = new ArrayList<>();

    @Override public void onCreate(Bundle arguments) { super.onCreate(arguments); start(); }

    @Override public void onStart() {
        Bundle result = new Bundle();
        int code = Activity.RESULT_CANCELED;
        try {
            activity = startActivitySync(new Intent(Intent.ACTION_MAIN).setClassName(PACKAGE, PREFIX + "ui.settings.SettingsActivity").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            ClassLoader loader = getTargetContext().getClassLoader();
            Class<?> fragmentType = loader.loadClass("androidx.fragment.app.Fragment");
            Class<?> preferenceType = loader.loadClass("androidx.preference.SeekBarPreference");
            Object fragment = loader.loadClass(PREFIX + "ui.settings.fragments.InputPreferencesFragment").getConstructor().newInstance();
            int containerId = loader.loadClass(PREFIX + "R$id").getField("settings_container").getInt(null);
            onMain(() -> {
                try {
                    activity.getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
                    Object manager = activity.getClass().getMethod("getSupportFragmentManager").invoke(activity);
                    Object transaction = manager.getClass().getMethod("beginTransaction").invoke(manager);
                    transaction.getClass().getMethod("replace", int.class, fragmentType).invoke(transaction, containerId, fragment);
                    transaction.getClass().getMethod("commitNowAllowingStateLoss").invoke(transaction);
                    preference = fragment.getClass().getMethod("findPreference", CharSequence.class).invoke(fragment, "input_touch_haptic_feedback_strength");
                    originalStrength = (Integer) preferenceType.getMethod("getValue").invoke(preference);
                    touch = fragment.getClass().getMethod("getVibrator").invoke(fragment);
                } catch (Exception e) { throw new RuntimeException(e); }
            });
            if ((Integer) preferenceType.getMethod("getMin").invoke(preference) != 0 || (Integer) preferenceType.getMethod("getMax").invoke(preference) != 100) throw new AssertionError("Slider range must be 0..100");
            Field repositoryField = touch.getClass().getDeclaredField("settingsRepository");
            repositoryField.setAccessible(true); repository = repositoryField.get(touch);
            for (int attempt = 0; attempt < 600; attempt++) {
                onMain(() -> seek = findSeekBar(activity.getWindow().getDecorView()));
                if (seek != null && seek.getWidth() > 0 && seek.hasWindowFocus()) break;
                SystemClock.sleep(100);
            }
            if (seek == null || seek.getWidth() == 0 || !seek.hasWindowFocus()) throw new AssertionError("Wake and unlock the tablet, then rerun the test");

            Class<?> listenerType = loader.loadClass(PREFIX + "ui.emulator.input.IInputListener");
            Object listener = Proxy.newProxyInstance(loader, new Class<?>[]{listenerType}, (p, method, args) -> {
                if (method.getName().equals("onKeyPress") || method.getName().equals("onKeyReleased")) inputs.add(method.getName() + ":" + args[0]);
                return null;
            });
            Class<?> inputType = loader.loadClass(PREFIX + "domain.model.Input");
            Class<?> touchType = loader.loadClass(PREFIX + "common.vibration.TouchVibrator");
            Object a = inputType.getField("A").get(null);
            Object single = loader.loadClass(PREFIX + "ui.emulator.input.SingleButtonInputHandler").getConstructor(listenerType, inputType, boolean.class, touchType).newInstance(listener, a, true, touch);
            Object dpad = loader.loadClass(PREFIX + "ui.emulator.input.DpadInputHandler").getConstructor(listenerType, boolean.class, touchType).newInstance(listener, true, touch);
            ImageView[] controls = new ImageView[2];
            onMain(() -> {
                FrameLayout overlay = new FrameLayout(activity);
                for (int i = 0; i < 2; i++) {
                    controls[i] = new ImageView(activity);
                    controls[i].setHapticFeedbackEnabled(true);
                    controls[i].setOnTouchListener((View.OnTouchListener) (i == 0 ? single : dpad));
                    FrameLayout.LayoutParams size = new FrameLayout.LayoutParams(160, 160);
                    size.leftMargin = 40 + i * 200; size.topMargin = 10;
                    overlay.addView(controls[i], size);
                }
                ((ViewGroup) activity.getWindow().getDecorView()).addView(overlay, new ViewGroup.LayoutParams(-1, 190));
            });
            SystemClock.sleep(200); waitForIdleSync();
            chooseStrength(0);
            SystemClock.sleep(300);
            Set<String> before = vibrationLines();
            touch.getClass().getMethod("performTouchHapticFeedback", int.class).invoke(touch, 0);
            press(controls[0], 120); press(controls[1], 300);
            SystemClock.sleep(250);
            if (!vibrationLines().equals(before)) throw new AssertionError("Strength zero started a vibration");
            String zeroSummary = preferenceType.getMethod("getSummary").invoke(preference).toString();
            if (!zeroSummary.contains("0")) throw new AssertionError("Zero is not visible in the settings summary");
            pass("0 persisted and read as 0; preview, A press/release and D-pad press/release produced no vibration records. Summary=" + zeroSummary);

            for (int strength : new int[]{10, 50, 100}) {
                chooseStrength(strength);
                SystemClock.sleep(250);
                before = vibrationLines();
                press(controls[0], 120); SystemClock.sleep(100); press(controls[1], 300);
                SystemClock.sleep(250);
                Set<String> emitted = vibrationLines(); emitted.removeAll(before);
                if (emitted.size() != 4) throw new AssertionError("Expected 4 touch effects at " + strength + ", got " + emitted);
                for (String line : emitted) if (!line.contains("Step=")) throw new AssertionError("Amplitude waveform path not used: " + line);
                pass("Strength " + strength + " persisted via real SeekBar keyboard input, applied to existing controls without recreation. Native effects=" + emitted);
            }
            if (inputs.size() != 16) throw new AssertionError("Input callbacks missing or repeated: " + inputs);
            result.putString("stream", "PASS: 0/10/50/100 settings, persistence, live controls, no vibration at zero, and explicit amplitude waveforms on physical TB323FU. Original strength restored; no ROM opened.\n");
            code = Activity.RESULT_OK;
        } catch (Throwable failure) {
            result.putString("stream", "FAIL: " + android.util.Log.getStackTraceString(failure));
        } finally {
            try {
                if (preference != null && originalStrength != null) onMain(() -> {
                    try { preference.getClass().getMethod("setValue", int.class).invoke(preference, originalStrength); }
                    catch (Exception e) { throw new RuntimeException(e); }
                });
                if (touch != null) touch.getClass().getMethod("stopTouchHapticFeedback").invoke(touch);
                if (activity != null) onMain(activity::finish);
            } catch (Throwable restoreFailure) {
                code = Activity.RESULT_CANCELED; result.putString("stream", "FAIL restoring haptic settings: " + restoreFailure);
            }
            finish(code, result);
        }
    }

    private void chooseStrength(int desired) throws Exception {
        onMain(() -> {
            seek.requestFocus();
            for (int i = 0; i < 110; i++) {
                try {
                    int value = (Integer) preference.getClass().getMethod("getValue").invoke(preference);
                    if (value == desired) return;
                    int key = value < desired ? KeyEvent.KEYCODE_DPAD_RIGHT : KeyEvent.KEYCODE_DPAD_LEFT;
                    seek.onKeyDown(key, new KeyEvent(KeyEvent.ACTION_DOWN, key));
                } catch (Exception e) { throw new RuntimeException(e); }
            }
            throw new AssertionError("SeekBar failed to reach " + desired);
        });
        int stored = (Integer) repository.getClass().getMethod("getTouchHapticFeedbackStrength").invoke(repository);
        if (stored != desired) throw new AssertionError("Persisted strength differs: " + stored + " vs " + desired);
    }

    private SeekBar findSeekBar(View view) {
        if (view instanceof SeekBar) return (SeekBar) view;
        if (view instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++) {
            SeekBar found = findSeekBar(((ViewGroup) view).getChildAt(i)); if (found != null) return found;
        }
        return null;
    }

    private void onMain(Runnable action) {
        AtomicReference<Throwable> failure = new AtomicReference<>();
        super.runOnMainSync(() -> { try { action.run(); } catch (Throwable e) { failure.set(e); } });
        if (failure.get() != null) throw new RuntimeException("Main-thread test action failed", failure.get());
    }

    private Set<String> vibrationLines() throws Exception {
        ParcelFileDescriptor fd = getUiAutomation().executeShellCommand("dumpsys vibrator_manager");
        ByteArrayOutputStream data = new ByteArrayOutputStream();
        try (FileInputStream stream = new ParcelFileDescriptor.AutoCloseInputStream(fd)) { stream.transferTo(data); }
        Set<String> lines = new HashSet<>();
        for (String line : data.toString("UTF-8").split("\n")) if (line.contains(PACKAGE + " (uid=") && line.contains("usage: TOUCH")) lines.add(line.trim());
        return lines;
    }

    private void pass(String message) { Bundle result = new Bundle(); result.putString("stream", "PASS: " + message + "\n"); sendStatus(0, result); }
    private void press(View view, long duration) {
        long down = SystemClock.uptimeMillis();
        onMain(() -> send(view, MotionEvent.ACTION_DOWN, down)); SystemClock.sleep(duration);
        onMain(() -> send(view, MotionEvent.ACTION_UP, down));
    }
    private void send(View view, int action, long down) {
        MotionEvent event = MotionEvent.obtain(down, SystemClock.uptimeMillis(), action, view.getWidth()/2f, view.getHeight()/5f, 0);
        try { if (!view.dispatchTouchEvent(event)) throw new AssertionError("Input not consumed"); }
        finally { event.recycle(); }
    }
}
