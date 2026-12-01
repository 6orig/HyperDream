package io.github.hyperdream.module;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

/** Sound-only entry; explicit framework/SystemUI/NFC/camera main-process allowlist. */
public final class HyperDreamEntry implements IXposedHookLoadPackage {
    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam loadPackageParam) {
        if (io.github.hyperdream.module.sound.SoundPolicy.target(loadPackageParam.packageName,loadPackageParam.processName)) {
            io.github.hyperdream.module.sound.HyperSoundHooks.install(loadPackageParam.classLoader,"android".equals(loadPackageParam.packageName));
        }
        // Launcher animation entry deliberately removed. HyperSound never loads the withdrawn runtime.

    }
}
