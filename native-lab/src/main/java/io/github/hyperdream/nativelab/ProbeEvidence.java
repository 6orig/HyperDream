package io.github.hyperdream.nativelab;
/** Current-build and current-PID profile evidence only. Never a visual-effect certificate. */
final class ProbeEvidence {
    static boolean admits(String output,String build) {
        if(output==null || build==null || !build.matches("[0-9a-f]{8}"))return false;
        String[] parts=output.split("HYPERDREAM_LAB_LOGS",2);
        if(parts.length!=2 || !parts[0].startsWith("HYPERDREAM_LAB_CURRENT_PIDS\n"))return false;
        String pids=parts[0].substring("HYPERDREAM_LAB_CURRENT_PIDS\n".length()).trim();
        if(!pids.matches("[0-9]+(?: +[0-9]+)*"))return false;
        for(String pid:pids.split(" +"))for(String line:parts[1].split("\n"))
            if(line.contains("build="+build+" pid="+pid+" stage=PROFILE_MATCH mode=1 visual_verified=0"))return true;
        return false;
    }
    private ProbeEvidence(){}
}
