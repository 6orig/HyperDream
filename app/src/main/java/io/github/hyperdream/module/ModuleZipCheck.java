package io.github.hyperdream.module;
import java.io.*;
import java.util.*;
import java.util.zip.*;
/** Bounded archive checks only: never extracts, installs, executes or requests root. */
final class ModuleZipCheck {
    static String check(File file){
        if(file.length()>64L*1024*1024)return "File too large for this checker (64 MiB limit).";
        try(ZipFile zip=new ZipFile(file)){
            Enumeration<? extends ZipEntry> entries=zip.entries();long total=0;int count=0;byte[] buffer=new byte[16384];Set<String> names=new HashSet<>();
            while(entries.hasMoreElements()){
                ZipEntry e=entries.nextElement();if(++count>10000||!names.add(e.getName()))return "Rejected: duplicate entries or excessive archive size.";
                if(e.isDirectory())continue;CRC32 crc=new CRC32();long bytes=0;
                try(InputStream input=zip.getInputStream(e)){int n;while((n=input.read(buffer))!=-1){bytes+=n;total+=n;if(total>128L*1024*1024)return "Rejected: expanded data exceeds 128 MiB.";crc.update(buffer,0,n);}}
                if(bytes!=e.getSize()||crc.getValue()!=e.getCrc())return "Corrupt download: ZIP member size/CRC mismatch. Delete and download again; do not install.";
            }
            if(names.contains("AndroidManifest.xml"))return "This is an APK. Install it with Android’s package installer, NOT a root manager. ZIP CRC checks passed; this checker does not verify APK signatures.";
            if(!names.contains("module.prop"))return "This is not the inner native module ZIP. Native module distribution is withdrawn after a reported launcher incident. Do not install NativeProbe ZIPs. Use the standalone Recovery APK or Device → Launcher recovery.";
            for(String required:new String[]{"META-INF/com/google/android/update-binary","META-INF/com/google/android/updater-script","customize.sh","zn_modules.txt","duration.conf","lib/arm64-v8a/libhyperdream_runtime.so"})
                if(!names.contains(required))return "Incomplete native module: missing "+required+". Native testing is withdrawn; do not install or manually flash this file.";
            ZipEntry marker=zip.getEntry("META-INF/com/google/android/updater-script");
            if(marker.getSize()>64)return "Invalid module installer marker.";
            try(InputStream input=zip.getInputStream(marker)){if(!new String(readMarker(input),java.nio.charset.StandardCharsets.UTF_8).trim().equals("#MAGISK"))return "Invalid module installer marker.";}
            return "Module ZIP structure and all member CRCs passed. DO NOT INSTALL: native testing is withdrawn after a reported launcher incident. This does NOT establish safety or working hooks. Disable HyperDream’s module and reboot; use Launcher recovery.";
        }catch(IOException|SecurityException failed){return "Unreadable/corrupt ZIP: "+failed.getClass().getSimpleName()+". Delete and re-download. If it repeats, share the root manager/archive error screenshot.";}
    }
    private static byte[] readMarker(InputStream input) throws IOException {ByteArrayOutputStream out=new ByteArrayOutputStream();SupportArchive.copy(input,out,null,64);return out.toByteArray();}
    private ModuleZipCheck(){}
}
