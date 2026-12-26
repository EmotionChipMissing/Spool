package studio.spool.device;

import org.json.*;
import java.net.*;
import javax.net.ssl.HttpsURLConnection;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.util.*;
import java.util.function.IntConsumer;

/** Public GitHub Releases only. No account, telemetry or label data in requests. */
final class GitHubRelease {
    static final String REPO = "EmotionChipMissing/Spool";
    static final String LATEST = "https://api.github.com/repos/"+REPO+"/releases/latest";
    static final String APK = "SpoolMoi.apk";
    static final long LIMIT = 64L*1024*1024;
    final String version, url, hash;
    final long size;

    private GitHubRelease(String version, String url, String hash, long size) {
        this.version=version; this.url=url; this.hash=hash; this.size=size;
    }

    private static int[] numbers(String version) throws IOException {
        if (!version.matches("(0|[1-9][0-9]{0,5})(\\.(0|[1-9][0-9]{0,5})){2}"))
            throw new IOException("Invalid stable version");
        String[] parts=version.split("\\.");
        return new int[]{Integer.parseInt(parts[0]), Integer.parseInt(parts[1]), Integer.parseInt(parts[2])};
    }

    static boolean newer(String version,String installed) throws IOException {
        int[] a=numbers(version), b=numbers(installed);
        for(int i=0;i<3;i++) if(a[i]!=b[i])return a[i]>b[i];
        return false;
    }

    static GitHubRelease parse(JSONObject release,String installed) throws Exception {
        if(release.getBoolean("draft") || release.getBoolean("prerelease"))return null;
        String tag=release.getString("tag_name");
        if(!tag.startsWith("v"))throw new IOException();
        String version=tag.substring(1);
        if(!newer(version,installed))return null;
        String url="https://github.com/"+REPO+"/releases/download/"+tag+"/"+APK;
        JSONArray assets=release.getJSONArray("assets");
        for(int i=0;i<assets.length();i++){
            JSONObject a=assets.getJSONObject(i);
            if(!APK.equals(a.getString("name")))continue;
            String digest=a.getString("digest");
            long size=a.getLong("size");
            if(!"uploaded".equals(a.getString("state")) || !url.equals(a.getString("browser_download_url"))
                || !digest.matches("sha256:[a-f0-9]{64}") || size<=0 || size>LIMIT)throw new IOException();
            return new GitHubRelease(version,url,digest.substring(7),size);
        }
        throw new IOException("Missing release APK");
    }

    static boolean assetHost(URL url) {
        return "https".equals(url.getProtocol()) && url.getUserInfo()==null
            && (url.getPort()==-1 || url.getPort()==443)
            && ("release-assets.githubusercontent.com".equals(url.getHost())
                || "objects.githubusercontent.com".equals(url.getHost()));
    }

    private static HttpsURLConnection get(String path,boolean asset) throws Exception {
        URL url=new URL(path);
        for(int redirects=0;redirects<=3;redirects++){
            HttpsURLConnection c=(HttpsURLConnection)url.openConnection();
            c.setInstanceFollowRedirects(false);
            c.setConnectTimeout(12000);
            c.setReadTimeout(20000);
            c.setUseCaches(false);
            c.setRequestProperty("User-Agent","Spool-Android");
            c.setRequestProperty("Accept",asset?"application/octet-stream":"application/vnd.github+json");
            c.setRequestProperty("Accept-Encoding","identity");
            try {
                int status=c.getResponseCode();
                if(status==200)return c;
                if(!asset || (status!=301 && status!=302 && status!=303 && status!=307 && status!=308))
                    throw new IOException("HTTP "+status);
                url=new URL(c.getHeaderField("Location"));
                if(!assetHost(url))throw new IOException();
            } catch(Exception e){c.disconnect();throw e;}
            c.disconnect();
        }
        throw new IOException("Too many redirects");
    }

    static GitHubRelease latest(String installed) throws Exception {
        HttpsURLConnection c=get(LATEST,false);
        try(InputStream in=c.getInputStream(); ByteArrayOutputStream data=new ByteArrayOutputStream()){
            byte[] buf=new byte[8192];
            for(int n;(n=in.read(buf))!=-1;){
                if(data.size()+n>512*1024)throw new IOException();
                data.write(buf,0,n);
            }
            return parse(new JSONObject(new String(data.toByteArray(),StandardCharsets.UTF_8)), installed);
        } finally { c.disconnect(); }
    }

    void download(File file,IntConsumer progress) throws Exception {
        HttpsURLConnection c=get(url,true);
        try(InputStream in=c.getInputStream();OutputStream out=new FileOutputStream(file)){
            byte[] buf=new byte[65536]; long count=0; int previous=-1;
            for(int n;(n=in.read(buf))!=-1;){
                count+=n;
                if(count>size || Thread.currentThread().isInterrupted())throw new IOException();
                out.write(buf,0,n);
                int percent=(int)(count*100/size);
                if(percent!=previous){progress.accept(percent); previous=percent;}
            }
            if(count!=size)throw new EOFException();
        }finally{c.disconnect();}
    }

    boolean matches(File file) throws Exception {
        if(!file.isFile() || file.length()!=size)return false;
        MessageDigest sha=MessageDigest.getInstance("SHA-256");
        try(InputStream in=new FileInputStream(file)){
            byte[] buf=new byte[65536];
            for(int n;(n=in.read(buf))!=-1;)sha.update(buf,0,n);
        }
        StringBuilder hex=new StringBuilder();
        for(byte b:sha.digest())hex.append(String.format(Locale.ROOT,"%02x",b&255));
        return hash.equals(hex.toString());
    }
}
