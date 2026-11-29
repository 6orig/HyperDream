package io.github.hyperdream.nativelab;
/** Current-build/PID evidence only. Never a visual-effect or launcher-health certificate. */
final class ProbeEvidence {
    private static String currentLines(String output,String build) {
        if(output==null || build==null || !build.matches("[0-9a-f]{8}"))return "";
        String[] parts=output.split("HYPERDREAM_LAB_LOGS",2);
        if(parts.length!=2 || !parts[0].startsWith("HYPERDREAM_LAB_CURRENT_PIDS\n"))return "";
        String pids=parts[0].substring("HYPERDREAM_LAB_CURRENT_PIDS\n".length()).trim();
        if(!pids.matches("[0-9]+(?: +[0-9]+)*"))return "";
        StringBuilder lines=new StringBuilder();
        for(String pid:pids.split(" +"))for(String line:parts[1].split("\n")) {
            String marker="build="+build+" pid="+pid+" stage=";
            int start=line.indexOf(marker);
            if(start>=0)lines.append(line.substring(start+marker.length())).append('\n');
        }
        return lines.toString();
    }
    static boolean admits(String output,String build) {
        for(String line:currentLines(output,build).split("\n"))
            if(line.equals("PROFILE_MATCH mode=1 visual_verified=0"))return true;
        return false;
    }
    static String describe(String output,String build) {
        String current=currentLines(output,build);
        if(current.matches("(?s).*DURATION_CALL_OBSERVED calls=[1-9][0-9]* writes=[1-9][0-9]* visual_verified=0.*"))
            return "Current-build updater calls and ratio-field writes observed. This is NOT proof of the desired visible duration or launcher health.";
        if(current.contains("DURATION_CALL_OBSERVED "))
            return "Current-build updater called, but no ratio-field write confirmed in these bounded samples. No visible effect claimed.";
        if(current.contains("DURATION_HOOK_INSTALLED "))
            return "Current-build detour installed; NO updater invocation observed in these bounded logs. It may have attached too late. No visible effect claimed.";
        if(admits(output,build))
            return "Current-process exact profile matched in read-only mode. Experimental duration can now be explicitly prepared; no visual success implied.";
        if(current.contains("PROFILE_REJECTED ") || current.contains("DURATION_HOOK_REFUSED "))
            return "Native entry reached the launcher, but profile/backend admission was REFUSED. Keep detours OFF; do not weaken the checks.";
        return "No admissible current-process probe. Keep detours OFF. Do not broaden scope or reinstall the old ZIP.";
    }
    private ProbeEvidence(){}
}
