package com.umair.khatapro;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.animation.AlphaAnimation;
import android.view.animation.Animation;
import android.view.animation.AnimationSet;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.ScaleAnimation;
import android.view.animation.TranslateAnimation;
import android.widget.Toast;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.umair.khatapro.data.local.SessionManager;
import com.umair.khatapro.data.repository.KhataRepository;
import com.umair.khatapro.util.InsetsHelper;
import com.umair.khatapro.util.SecurityHelper;

public class SplashActivity extends BaseActivity {

    private SessionManager session;
    private final Handler splashHandler = new Handler(Looper.getMainLooper());
    private final Runnable sessionRunnable = this::checkUserSession;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        // Properly respect status bar & navigation bar insets on Android 15 edge-to-edge
        InsetsHelper.applySystemBarPadding(findViewById(R.id.splashContent), true, true);

        session = new SessionManager(this);
        KhataRepository.getInstance(this);

        playEntranceAnimations();

        splashHandler.postDelayed(sessionRunnable, 1700);
    }

    @Override
    protected void onDestroy() {
        splashHandler.removeCallbacks(sessionRunnable);
        super.onDestroy();
    }

    private void playEntranceAnimations() {
        View logo = findViewById(R.id.logoContainer);
        View ring = findViewById(R.id.outerPulseRing);
        View brandGroup = findViewById(R.id.brandTextGroup);
        View chips = findViewById(R.id.featureChipsRow);

        if (logo != null) {
            AnimationSet anim = new AnimationSet(true);
            anim.setInterpolator(new DecelerateInterpolator());
            ScaleAnimation scale = new ScaleAnimation(0.7f, 1f, 0.7f, 1f,
                ScaleAnimation.RELATIVE_TO_SELF, 0.5f, ScaleAnimation.RELATIVE_TO_SELF, 0.5f);
            scale.setDuration(650);
            AlphaAnimation fade = new AlphaAnimation(0f, 1f);
            fade.setDuration(550);
            anim.addAnimation(scale);
            anim.addAnimation(fade);
            logo.startAnimation(anim);
        }

        if (ring != null) {
            ScaleAnimation pulse = new ScaleAnimation(0.92f, 1.08f, 0.92f, 1.08f,
                ScaleAnimation.RELATIVE_TO_SELF, 0.5f, ScaleAnimation.RELATIVE_TO_SELF, 0.5f);
            pulse.setDuration(1100);
            pulse.setRepeatMode(Animation.REVERSE);
            pulse.setRepeatCount(Animation.INFINITE);
            ring.startAnimation(pulse);
        }

        if (brandGroup != null) {
            AnimationSet textAnim = new AnimationSet(true);
            textAnim.setInterpolator(new DecelerateInterpolator());
            textAnim.setStartOffset(200);
            TranslateAnimation up = new TranslateAnimation(0, 0, 36, 0);
            up.setDuration(600);
            AlphaAnimation fade = new AlphaAnimation(0f, 1f);
            fade.setDuration(600);
            textAnim.addAnimation(up);
            textAnim.addAnimation(fade);
            brandGroup.startAnimation(textAnim);
        }

        if (chips != null) {
            AlphaAnimation chipFade = new AlphaAnimation(0f, 1f);
            chipFade.setStartOffset(450);
            chipFade.setDuration(600);
            chips.startAnimation(chipFade);
        }
    }

    private void checkUserSession() {
        if (isFinishing() || isDestroyed()) return;
        FirebaseUser currentUser = null;
        try {
            currentUser = FirebaseAuth.getInstance().getCurrentUser();
        } catch (Exception ignored) {}

        if (session.isDemoMode()) {
            maybePromptBiometricAndGo();
            return;
        }

        if (currentUser == null) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
        } else {
            final FirebaseUser user = currentUser;
            session.setRole("owner");
            session.setUserUid(user.getUid());
            if (user.getEmail() != null) session.setUserEmail(user.getEmail());
            maybePromptBiometricAndGo();
        }
    }

    private void maybePromptBiometricAndGo() {
        if (session.isBiometricEnabled() && SecurityHelper.isBiometricAvailable(this)) {
            SecurityHelper.promptBiometric(this,
                "Unlock KhataPro",
                "Verify identity to access your shop ledger",
                new SecurityHelper.AuthCallback() {
                    @Override
                    public void onSuccess() {
                        redirect();
                    }

                    @Override
                    public void onFailed(String reason) {
                        Toast.makeText(SplashActivity.this, "Authentication cancelled", Toast.LENGTH_SHORT).show();
                        startActivity(new Intent(SplashActivity.this, LoginActivity.class));
                        finish();
                    }
                });
        } else {
            redirect();
        }
    }

    private void redirect() {
        if (!session.isSetupDone()) {
            startActivity(new Intent(this, BusinessSetupActivity.class));
        } else {
            startActivity(new Intent(this, MainActivity.class));
        }
        finish();
    }
}
