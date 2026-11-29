package io.github.hyperdream.nativelab;
import static org.junit.Assert.*;
import org.junit.Test;
public final class LabPolicyTest {
    @Test public void pathsAndOperationsAreFixedAndNeverTouchOldModuleOrLauncherFiles() {
        for(int mode:new int[]{0,1,2})for(int scale:new int[]{750,1000,1500}) {
            String c=LabPolicy.command(mode,scale,"1234abcd");
            assertTrue(c.contains("id -u"));assertTrue(c.contains("am get-current-user"));assertTrue(c.contains("cmd package list packages -U --user 0 com.miui.home"));
            assertTrue(c.contains("mktemp"));assertTrue(c.contains("restorecon -F"));assertTrue(c.contains("mv -f"));
            assertTrue(c.contains("HDL2\\n"+mode+"\\n"+scale+"\\n1234abcd\\n"));
            for(String forbidden:new String[]{"pm clear","rm ","reboot;","force-stop","/system/","settings put","chmod 777"})assertFalse(c.contains(forbidden));
        }
    }
    @Test(expected=IllegalArgumentException.class)public void unvalidatedModeRejected(){LabPolicy.command(3,1500,"1234abcd");}
    @Test(expected=IllegalArgumentException.class)public void unvalidatedScaleRejected(){LabPolicy.command(2,10000,"1234abcd");}
    private static String evidence(String pid,String line){return "HYPERDREAM_LAB_CURRENT_PIDS\n"+pid+"\nHYPERDREAM_LAB_LOGS\n"+line;}
    @Test public void historicalWrongBuildPidAndNonProbeDoNotUnlockEnable() {
        String line="I/HyperDreamLsNative(321): build=1234abcd pid=321 stage=PROFILE_MATCH mode=1 visual_verified=0";
        assertTrue(ProbeEvidence.admits(evidence("321",line),"1234abcd"));
        assertFalse(ProbeEvidence.admits(evidence("322",line),"1234abcd"));
        assertFalse(ProbeEvidence.admits(evidence("321",line),"abcdef12"));
        assertFalse(ProbeEvidence.admits(evidence("321",line.replace("mode=1","mode=2")),"1234abcd"));
        assertFalse(ProbeEvidence.admits(evidence("",line),"1234abcd"));
        assertFalse(ProbeEvidence.admits(null,"1234abcd"));assertFalse(ProbeEvidence.admits(evidence("321",line),"local"));
    }
    @Test public void installationInvocationAndWritesAreNotConflatedWithVisualSuccess() {
        String prefix="build=1234abcd pid=321 stage=";
        String installed=evidence("321",prefix+"DURATION_HOOK_INSTALLED scale=1500 visual_verified=0");
        assertFalse(ProbeEvidence.admits(installed,"1234abcd"));
        assertTrue(ProbeEvidence.describe(installed,"1234abcd").contains("NO updater invocation"));
        String observed=evidence("321",prefix+"DURATION_CALL_OBSERVED calls=1 writes=0 visual_verified=0");
        assertTrue(ProbeEvidence.describe(observed,"1234abcd").contains("no ratio-field write"));
        String written=evidence("321",prefix+"DURATION_CALL_OBSERVED calls=2 writes=1 visual_verified=0");
        assertTrue(ProbeEvidence.describe(written,"1234abcd").contains("NOT proof"));
        assertFalse(ProbeEvidence.describe(written,"abcdef12").contains("writes observed"));
    }

}
