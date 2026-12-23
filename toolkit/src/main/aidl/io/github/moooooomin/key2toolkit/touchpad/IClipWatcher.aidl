package io.github.moooooomin.key2toolkit.touchpad;

// Told about each text copied anywhere (clipboard history, only while the user has it on).
interface IClipWatcher {
    // sensitive: the app that copied it marked it as private (a password manager does).
    oneway void onClip(String text, boolean sensitive);
}
