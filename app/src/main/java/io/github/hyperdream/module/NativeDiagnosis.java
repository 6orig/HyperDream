package io.github.hyperdream.module;

import java.util.*;
import java.util.regex.*;

/** Conservative interpreter: current PID + payload build only, never historical global stage matches. */
final class NativeDiagnosis {
    static String explain(String output,String build){
        if(output==null)return "No root evidence. Collect Hook report with root; no success can be inferred.";
        if(!output.startsWith("Root collector exit=0\n"))return "Root collection is incomplete or not authorized. No runtime success inferred; inspect the collector error below.";
        int moduleStart=output.indexOf("NATIVE_MODULE_STATUS\n"),pidStart=output.indexOf("CURRENT_LAUNCHER_PIDS\n"),logStart=output.indexOf("NATIVE_LOG_HISTORY\n");
        if(moduleStart<0||pidStart<moduleStart||logStart<pidStart)return "Incomplete collector sections; no reliable runtime conclusion.";
        String module=output.substring(moduleStart,pidStart);
        if(module.contains("\nNOT_INSTALLED\n"))return "Native module NOT INSTALLED. The APK and LSPosed scope alone cannot activate this Zygisk Next path. Save/install the native module ZIP and reboot before testing.";
        if(module.contains("DISABLED_PENDING_REBOOT")||module.contains("REMOVAL_PENDING_REBOOT"))return "Native module is disabled or pending removal on disk. This does not describe the live process; verify your root manager and reboot when safe.";
        String pidSection=output.substring(pidStart+"CURRENT_LAUNCHER_PIDS\n".length(),logStart);
        String first=pidSection.split("\n",2)[0].trim();
        Set<String> pids=new HashSet<>();for(String pid:first.split("\\s+"))if(pid.matches("[0-9]+"))pids.add(pid);
        if(pids.isEmpty())return "No current main launcher PID was found. Start Home, then collect again. No injection success inferred.";
        Set<String> stages=new HashSet<>();boolean otherBuild=false;
        Pattern records=Pattern.compile("\\bbuild=([^\\s]+) pid=([0-9]+) stage=([A-Z_]+)\\b");
        for(String line:output.substring(logStart).split("\n")){
            Matcher m=records.matcher(line);if(!m.find()||!pids.contains(m.group(2)))continue;
            if(!build.equals(m.group(1))){otherBuild=true;continue;}stages.add(m.group(3));
        }
        if(stages.contains("DURATION_PROFILE_MISMATCH"))return "Current payload rejected the actual loaded Rust image. Duration was NOT hooked. Export the current launcher libraries and share this report; do not bypass hashes or guess offsets.";
        if(stages.contains("DURATION_HOOK_FAILED")||stages.contains("DURATION_BACKEND_UNAVAILABLE"))return "Current payload reached the duration hook backend but installation failed/unavailable. Share the result code and framework version; no timing change established.";
        if(stages.contains("DURATION_RATIO_APPLIED"))return "Current build/PID reports a changed native ratio field. This is not proof that your visible transition consumes it. Compare transitions and report what changed; native curves/springs are unsupported.";
        if(stages.contains("DURATION_DISABLED"))return "Current process has duration disabled or multiplier 1.0. Enable duration, choose a non-unit preset, explicitly Apply native duration, then restart Home. Saved app settings alone do not change this process.";
        if(stages.contains("DURATION_CONFIG_UNAVAILABLE")||stages.contains("DURATION_CONFIG_REJECTED"))return "Current payload could not obtain valid companion configuration and stays disabled. Verify the module update and companion-capable Zygisk Next. No duration hook success inferred.";
        if(stages.contains("DURATION_HOOK_INSTALLED"))return stages.contains("DURATION_UPDATE_OBSERVED")?
            "Detour registered and updater ran, but no ratio change is logged. OEM zero is deliberately preserved; inspect original/result values below.":
            "Detour registered, but no updater invocation is logged for this process/build. Startup order or cached ratios may bypass it. Share this report; registration alone is not application.";
        if(stages.contains("LAUNCHER_SPECIALIZED"))return "Current payload reached launcher specialization but no duration outcome is recorded. Check IMAGE_SEEN/config stages below. A library may be missing, loaded differently or logs may have rotated.";
        return otherBuild?"Only another payload build is logged for the current launcher PID. Update the native module too and reboot; an APK update alone cannot replace inherited native code.":
            "No matching current-build/current-launcher-PID hook evidence. Module files are not proof of injection. Check compatible HYOS runtime/companion support and module activation; share this report. Logs may have rotated.";
    }
    private NativeDiagnosis(){}
}
