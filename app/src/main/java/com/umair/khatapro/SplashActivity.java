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
import android.widget.TextView;
import android.widget.Toast;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.umair.khatapro.data.local.SessionManager;
import com.umair.khatapro.data.repository.KhataRepository;
import com.umair.khatapro.util.InsetsHelper;
import com.umair.khatapro.util.SecurityHelper;

public class SplashActivity extends BaseActivity {

    private SessionManager session;
    private TextView tvStatus;
    private final Handler splashHandler = new Handler(Looper.getMainLooper());
    private final Runnable statusStep1 = () -> {
        if (tvStatus != null && !isFinishing() && !isDestroyed()) {
            tvStatus.setText("Preparing offline AI engine…");
        }
    };
    private final Runnable statusStep2 = () -> {
        if (tvStatus != null && !isFinishing() && !isDestroyed()) {
            tvStatus.setText("Opening KhataPro…");
        }
    };
    private final Runnable sessionRunnable = this::checkUserSession;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        InsetsHelper.applySystemBarPadding(findViewById(R.id.splashContent), true, true);
        tvStatus = findViewById(R.id.tvSplashStatus);

        session = new SessionManager(this);
        KhataRepository.getInstance(this);

        playEntranceAnimations();

        splashHandler.postDelayed(statusStep1, 650);
        splashHandler.postDelayed(statusStep2, 1300);
        splashHandler.postDelayed(sessionRunnable, 1750);
    }

    @Override
    protected void onDestroy() {
        splashHandler.removeCallbacks(statusStep1);
        splashHandler.removeCallbacks(statusStep2);
        splashHandler.removeCallbacks(sessionRunnable);
        super.onDestroy();
    }

    private void playEntranceAnimations() {
        View logo = findViewById(R.id.logoContainer);
        View outerRing = findViewById(R.id.outerPulseRing);
        View innerRing = findViewById(R.id.innerPulseRing);
        View brandGroup = findViewById(R.id.brandTextGroup);
        View chips = findViewById(R.id.featureChipsRow);

        if (logo != null) {
            AnimationSet anim = new AnimationSet(true);
            anim.setInterpolator(new DecelerateInterpolator(1.6f));
            ScaleAnimation scale = new ScaleAnimation(0.68f, 1f, 0.68f, 1f,
                ScaleAnimation.RELATIVE_TO_SELF, 0.5f, ScaleAnimation.RELATIVE_TO_SELF, 0.5f);
            scale.setDuration(680);
            AlphaAnimation fade = new AlphaAnimation(0f, 1f);
            fade.setDuration(550);
            anim.addAnimation(scale);
            anim.addAnimation(fade);
            logo.startAnimation(anim);
        }

        if (outerRing != null) {
            ScaleAnimation pulse = new ScaleAnimation(0.92f, 1.10f, 0.92f, 1.10f,
                ScaleAnimation.RELATIVE_TO_SELF, 0.5f, ScaleAnimation.RELATIVE_TO_SELF, 0.5f);
            pulse.setDuration(1250);
            pulse.setRepeatMode(Animation.REVERSE);
            pulse.setRepeatCount(Animation.INFINITE);
            outerRing.startAnimation(pulse);
        }

        if (innerRing != null) {
            ScaleAnimation innerPulse = new ScaleAnimation(1.04f, 0.94f, 1.04f, 0.94f,
                ScaleAnimation.RELATIVE_TO_SELF, 0.5f, ScaleAnimation.RELATIVE_TO_SELF, 0.5f);
            innerPulse.setDuration(1050);
            innerPulse.setRepeatMode(Animation.REVERSE);
            innerPulse.setRepeatCount(Animation.INFINITE);
            innerRing.startAnimation(innerPulse);
        }

        if (brandGroup != null) {
            AnimationSet textAnim = new AnimationSet(true);
            textAnim.setInterpolator(new DecelerateInterpolator());
            textAnim.setStartOffset(180);
            TranslateAnimation up = new TranslateAnimation(0, 0, 32, 0);
            up.setDuration(580);
            AlphaAnimation fade = new AlphaAnimation(0f, 1f);
            fade.setDuration(580);
            textAnim.addAnimation(up);
            textAnim.addAnimation(fade);
            brandGroup.startAnimation(textAnim);
        }

        if (chips != null) {
            AlphaAnimation chipFade = new AlphaAnimation(0f, 1f);
            chipFade.setStartOffset(420);
            chipFade.setDuration(550);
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
            session.setRole("owner");
            session.setUserUid(currentUser.getUid());
            if (currentUser.getEmail() != null) session.setUserEmail(currentUser.getEmail());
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
        if (isFinishing() || isDestroyed()) return;
        if (!session.isSetupDone()) {
            startActivity(new Intent(this, BusinessSetupActivity.class));
        } else {
            startActivity(new Intent(this, MainActivity.class));
        }
        finish();
    }
}
