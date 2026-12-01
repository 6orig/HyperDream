package io.github.hyperdream.module;
import static org.junit.Assert.*;
import org.junit.Test;
public final class NativeDiagnosisTest {
    private static String report(String module,String records){return "Root collector exit=0\nNATIVE_MODULE_STATUS\n"+module+"\nCURRENT_LAUNCHER_PIDS\n123\nTARGET_MAPS_PID=123\nNATIVE_LOG_HISTORY\n"+records;}
    @Test public void missingModuleIsNotSuccessEvenWhenHistoryContainsApplied(){assertTrue(NativeDiagnosis.explain(report("NOT_INSTALLED","build=new pid=123 stage=DURATION_RATIO_APPLIED"),"new").contains("NOT INSTALLED"));}
    @Test public void oldBuildAndOldPidsCannotCertifyCurrentProcess(){
        assertTrue(NativeDiagnosis.explain(report("versionCode=17","build=old pid=123 stage=DURATION_RATIO_APPLIED"),"new").contains("another payload build"));
        assertTrue(NativeDiagnosis.explain(report("versionCode=17","build=new pid=122 stage=DURATION_RATIO_APPLIED"),"new").contains("No matching"));
    }
    @Test public void changedFieldStillNeverMeansVisualSuccess(){assertTrue(NativeDiagnosis.explain(report("versionCode=17","build=new pid=123 stage=DURATION_RATIO_APPLIED"),"new").contains("not proof"));}
    @Test public void mismatchAndCompanionFailureExplainNextStep(){
        assertTrue(NativeDiagnosis.explain(report("versionCode=17","build=new pid=123 stage=DURATION_PROFILE_MISMATCH"),"new").contains("NOT hooked"));
        assertTrue(NativeDiagnosis.explain(report("versionCode=17","build=new pid=123 stage=DURATION_CONFIG_UNAVAILABLE"),"new").contains("companion"));
    }
    @Test public void partialRootOutputIsNotTreatedAsComplete(){assertTrue(NativeDiagnosis.explain("Root collector exit=77\n"+report("versionCode=17",""),"new").contains("incomplete"));}
}
