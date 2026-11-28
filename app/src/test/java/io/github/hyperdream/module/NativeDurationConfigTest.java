package io.github.hyperdream.module;

import static org.junit.Assert.*;
import org.junit.Test;

public final class NativeDurationConfigTest {
    @Test public void fixedConfigWriteIsOwnerOnlyAtomicAndDoesNotRestartOrChangeSystemSettings() {
        String command = NativeDurationConfig.command(true, 1500);
        assertTrue(command.contains("id -u"));
        assertTrue(command.contains("am get-current-user"));
        assertTrue(command.contains("test ! -L " + NativeHookReport.MODULE));
        assertTrue(command.contains("versionCode=16"));
        assertTrue(command.contains("HDD1\\n1\\n1500\\n"));
        assertTrue(command.contains("chmod 600"));
        assertTrue(command.contains("mv -f"));
        assertTrue(command.contains(NativeDurationConfig.MARKER));
        assertFalse(command.contains("settings put"));
        assertFalse(command.contains("kill"));
        assertFalse(command.contains("reboot"));
        assertFalse(command.contains("force-stop"));
        assertFalse(command.contains("/system/"));
    }
    @Test public void disabledConfigAndAllFourPresetsAreBounded() {
        for (int scale : new int[]{500, 750, 1000, 1500})
            assertTrue(NativeDurationConfig.command(false, scale).contains("HDD1\\n0\\n" + scale + "\\n"));
    }
    @Test(expected = IllegalArgumentException.class) public void arbitraryScaleRejectedBeforeShellCreation() {
        NativeDurationConfig.command(true, 999);
    }
    @Test public void snapshotUsesValidatedDurationOnly() {
        AnimationSettings settings = new AnimationSettings(true, .75f, "smooth", true);
        assertEquals(750, NativeDurationConfig.permille(settings));
        assertFalse(NativeDurationConfig.command(settings.enabled, NativeDurationConfig.permille(settings)).contains("smooth"));
    }
}
