package io.github.hyperdream.module;

import java.io.*;
import java.security.*;
import java.util.*;
import java.util.zip.*;

/** Exact APK-input identity only. Runtime segment admission remains mandatory and separate. */
final class RustImageIdentity {
    static final String EXPECTED="df847e90cb030800d33c0a974ec23a721883ec682844194bccc2f3b9631269b0";
    static final long MAX_BYTES=32L*1024*1024;
    static String describe(File[] apks){
        if(apks==null||apks.length==0||apks.length>32)return "RUST APK IDENTITY: INCOMPLETE (APK paths unavailable/bounded)";
        int found=0;long budget=2*MAX_BYTES;List<String> results=new ArrayList<>();boolean failed=false;
        for(File file:apks){
            if(file==null){failed=true;continue;}
            try(ZipFile zip=new ZipFile(file)){
                ZipEntry entry=zip.getEntry("lib/arm64-v8a/libapp_launcher.so");if(entry==null)continue;found++;
                if(entry.isDirectory()||entry.getSize()<0||entry.getSize()>MAX_BYTES||entry.getSize()>budget){results.add("RUST APK IDENTITY: SIZE REJECTED (no hash admission)");failed=true;continue;}
                MessageDigest digest=MessageDigest.getInstance("SHA-256");long bytes=0;byte[] buffer=new byte[16384];
                try(InputStream input=zip.getInputStream(entry)){int n;while((n=input.read(buffer))!=-1){bytes+=n;budget-=n;if(bytes>MAX_BYTES||budget<0)throw new IOException("Hash budget exceeded");digest.update(buffer,0,n);}}
                if(bytes!=entry.getSize())throw new IOException("Incomplete entry");
                StringBuilder hash=new StringBuilder();for(byte b:digest.digest())hash.append(String.format(Locale.ROOT,"%02x",b&255));
                results.add("RUST APK SHA256="+hash+"\n"+(EXPECTED.contentEquals(hash)?"SOURCE IMAGE MATCH: APK bytes match the analysed Rust input; this is NOT proof of a live hook or visible effect.":"SOURCE IMAGE MISMATCH: these Rust bytes are not the analysed input. Current native profile is unsupported; do not bypass runtime hash gates."));
            }catch(IOException|SecurityException|NoSuchAlgorithmException unavailable){failed=true;results.add("RUST APK IDENTITY: UNAVAILABLE ("+unavailable.getClass().getSimpleName()+")");}
        }
        if(found==0)results.add("RUST APK IDENTITY: NOT FOUND in readable arm64 APK entries. Does not rule out loading outside APKs.");
        if(found>1)results.add("Multiple Rust entries: APK identity alone cannot establish which one is loaded.");
        if(failed)results.add("Identity inspection incomplete; no compatibility inferred from absence.");
        return String.join("\n",results);
    }
    private RustImageIdentity(){}
}
