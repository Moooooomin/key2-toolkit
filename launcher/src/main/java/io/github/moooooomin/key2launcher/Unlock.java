package io.github.moooooomin.key2launcher;

import android.app.Activity;
import android.app.KeyguardManager;
import android.hardware.biometrics.BiometricManager;
import android.hardware.biometrics.BiometricPrompt;
import android.os.CancellationSignal;
import android.widget.Toast;
import io.github.moooooomin.key2.common.Tr;

/** Asks for the fingerprint or screen lock (PIN, pattern, password) before a protected action. */
final class Unlock {

    private Unlock() {
    }

    static void then(Activity activity, String title, Runnable onSuccess) {
        KeyguardManager keyguard = activity.getSystemService(KeyguardManager.class);
        if (keyguard == null || !keyguard.isDeviceSecure()) {
            Toast.makeText(activity, Tr.t("먼저 화면 잠금(PIN·패턴·비밀번호)을 설정해 주세요"), Toast.LENGTH_LONG).show();
            return;
        }
        BiometricPrompt prompt = new BiometricPrompt.Builder(activity)
                .setTitle(title)
                .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_WEAK
                        | BiometricManager.Authenticators.DEVICE_CREDENTIAL)
                .build();
        prompt.authenticate(new CancellationSignal(), activity.getMainExecutor(), new BiometricPrompt.AuthenticationCallback() {
            @Override
            public void onAuthenticationSucceeded(BiometricPrompt.AuthenticationResult result) {
                onSuccess.run();
            }
        });
    }
}
