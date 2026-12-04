package com.google.android.libraries.launcherclient;

// Called by the Google app: how far its feed is open (0..1), and whether it is attached.
interface ILauncherOverlayCallback {
    oneway void overlayScrollChanged(float progress) = 0;
    oneway void overlayStatusChanged(int status) = 1;
}
