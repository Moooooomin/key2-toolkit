package com.google.android.libraries.launcherclient;

import com.google.android.libraries.launcherclient.ILauncherOverlayCallback;

// The Google app's home screen feed ("-1 screen"), as Launcher3 talks to it. Only the order of the
// calls matters (each is a transaction number); the ones the launcher doesn't use keep their place.
interface ILauncherOverlay {
    oneway void startScroll() = 0;
    oneway void onScroll(float progress) = 1;
    oneway void endScroll() = 2;
    oneway void windowAttached(in Bundle unusedLayoutParams, ILauncherOverlayCallback callback, int options) = 3;
    oneway void windowDetached(boolean isChangingConfigurations) = 4;
    oneway void closeOverlay(int options) = 5;
    oneway void onPause() = 6;
    oneway void onResume() = 7;
    oneway void openOverlay(int options) = 8;
    oneway void requestVoiceDetection(boolean start) = 9;
    String getVoiceSearchLanguage() = 10;
    boolean isVoiceDetectionRunning() = 11;
    boolean hasOverlayContent() = 12;
    oneway void windowAttached2(in Bundle bundle, ILauncherOverlayCallback callback) = 13;
    oneway void unusedMethod() = 14;
    oneway void setActivityState(int activityState) = 15;
}
