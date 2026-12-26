package studio.spool.device;

import android.content.SharedPreferences;
import android.app.Activity;
import org.robolectric.Robolectric;
import org.moi.scheme.MoiView;
import android.content.pm.*;
import org.robolectric.RuntimeEnvironment;
import org.json.*;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.Shadows;
import static org.junit.Assert.*;
import java.net.URL;
import java.io.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=34)
public class UpdateTest {
    private JSONObject release,asset;

    @Before public void fixture() throws Exception {
        asset=new JSONObject().put("name","SpoolMoi.apk").put("state","uploaded")
            .put("browser_download_url","https://github.com/EmotionChipMissing/Spool/releases/download/v1.7.0/SpoolMoi.apk")
            .put("size",3).put("digest","sha256:ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad");
        release=new JSONObject().put("tag_name","v1.7.0").put("draft",false)
            .put("prerelease",false).put("assets",new JSONArray().put(asset));
    }
    private SharedPreferences history(){
        SharedPreferences p=RuntimeEnvironment.getApplication().getSharedPreferences("history",0);
        p.edit().clear().putBoolean("enabled",false).commit();
        return p;
    }
    private PackageInfo installed(String version){
        PackageInfo info=new PackageInfo();
        info.versionName=version;
        info.firstInstallTime=1000;
        info.lastUpdateTime=1000;
        return info;
    }
    @Test public void freshInstallAndReopenAreQuiet(){
        SharedPreferences p=history();
        assertTrue(Updates.recordVersion(p,installed("1.8.1")));
        assertFalse(p.contains("newsPending"));
        assertFalse(Updates.recordVersion(p,installed("1.8.1")));
        assertFalse(p.contains("newsPending"));
    }
    @Test public void pendingUntilDismissedIncludingOfflineUpgrades(){
        for(String previous:new String[]{"1.7.0","1.8.0"}){
            SharedPreferences p=history();
            p.edit().putString("installed",previous).putLong("checked",234).commit();
            assertTrue(Updates.recordVersion(p,installed("1.8.1")));
            assertFalse(p.contains("checked"));
            assertFalse(p.getBoolean("enabled",true));
            assertFalse(Updates.recordVersion(p,installed("1.8.1")));
            Updates.dismissNews(p,previous);
            assertEquals("1.8.1",p.getString("newsPending",""));
            Updates.dismissNews(p,"1.8.1");
            assertFalse(Updates.recordVersion(p,installed("1.8.1")));
            assertFalse(p.contains("newsPending"));
            assertTrue(Updates.recordVersion(p,installed("1.9.0")));
            assertEquals("1.9.0",p.getString("newsPending",""));
        }
    }
    @Test public void upgradeFromBeforeUpdaterAndDowngrade(){
        SharedPreferences p=history();
        PackageInfo legacy=installed("1.8.1");
        legacy.lastUpdateTime=2000;
        Updates.recordVersion(p,legacy);
        assertEquals("1.8.1",p.getString("newsPending",""));
        Updates.recordVersion(p,installed("1.8.0"));
        assertFalse(p.contains("newsPending"));
    }
    @Test public void realServiceEmitsOnceAfterUpgradeWithChecksDisabled() throws Exception {
        Activity a=Robolectric.buildActivity(Activity.class).setup().get();
        PackageManager pm=a.getPackageManager();
        PackageInfo info=pm.getPackageInfo(a.getPackageName(),0);
        info.versionName="1.8.1";
        Shadows.shadowOf(pm).installPackage(info);
        SharedPreferences p=a.getSharedPreferences("updates",0);
        p.edit().clear().putString("installed","1.8.0").putBoolean("enabled",false).commit();
        java.util.List<String> notices=new java.util.ArrayList<>();
        MoiView.Channel channel=new MoiView.Channel(){
            public void ready(boolean flag){}
            public boolean alive(){return true;}
            public boolean onUi(Runnable r){r.run();return true;}
            public boolean emit(String key,String value){
                if("news".equals(key))notices.add(value);
                return true;
            }
        };
        Hardware h=new Hardware();
        h.attach(a,channel);
        assertEquals(java.util.Collections.singletonList("1.8.1"),notices);
        h.update(new JSONArray().put("test-got-it").put("news-seen").put(false).toString(),false);
        h.close();
        assertFalse(p.contains("newsPending"));
        Hardware reopened=new Hardware();
        reopened.attach(a,channel);
        assertEquals(1,notices.size());
        reopened.close();
    }
    @Test public void stableOnly() throws Exception {
        assertTrue(GitHubRelease.newer("1.10.0","1.9.9"));
        assertFalse(GitHubRelease.newer("1.5.0","1.7.0"));
        assertNull(GitHubRelease.parse(release,"1.7.0"));
        assertNull(GitHubRelease.parse(release.put("draft",true),"1.6.1"));
        assertNull(GitHubRelease.parse(release.put("draft",false).put("prerelease",true),"1.6.1"));
        assertThrows(IOException.class,()->GitHubRelease.newer("1.7.0-rc","1.6.1"));
    }
    @Test public void assetMustBelongToPublicRelease() throws Exception {
        asset.put("browser_download_url","https://example.com/SpoolMoi.apk");
        assertThrows(IOException.class,()->GitHubRelease.parse(release,"1.6.1"));
        fixture();asset.put("size",GitHubRelease.LIMIT+1);
        assertThrows(IOException.class,()->GitHubRelease.parse(release,"1.6.1"));
        fixture();asset.put("digest","sha256:ab");
        assertThrows(IOException.class,()->GitHubRelease.parse(release,"1.6.1"));
    }
    @Test public void redirects() throws Exception {
        assertTrue(GitHubRelease.assetHost(new URL("https://release-assets.githubusercontent.com/download")));
        assertFalse(GitHubRelease.assetHost(new URL("https://release-assets.githubusercontent.com.evil.example/download")));
        assertFalse(GitHubRelease.assetHost(new URL("http://objects.githubusercontent.com/download")));
        assertFalse(GitHubRelease.assetHost(new URL("https://objects.githubusercontent.com:8090/download")));
    }
    @Test public void downloadMustMatchSizeAndHash() throws Exception {
        GitHubRelease r=GitHubRelease.parse(release,"1.6.1");
        File f=File.createTempFile("spool-test",".apk");
        try{
            assertFalse(r.matches(f));
            try(FileOutputStream s=new FileOutputStream(f)){s.write(new byte[]{97,98,99});}
            assertTrue(r.matches(f));
            try(FileOutputStream s=new FileOutputStream(f)){s.write(new byte[]{97,98,98});}
            assertFalse(r.matches(f));
        }finally{f.delete();}
    }
    private PackageInfo app(String name,int code,byte key) {
        PackageInfo p=new PackageInfo();
        p.packageName=name;p.versionName="1.7.0";p.versionCode=code;
        p.applicationInfo=new ApplicationInfo();p.applicationInfo.minSdkVersion=26;
        p.signingInfo=new SigningInfo();Shadows.shadowOf(p.signingInfo).setSignatures(new Signature[]{new Signature(new byte[]{key})});
        return p;
    }
    @Test public void requireNextVersionAndSameSigner() {
        PackageInfo installed=app("studio.spool.moi",9,(byte)1);
        PackageInfo apk=app("studio.spool.moi",11,(byte)1);
        assertTrue(Updates.sameApp(installed,apk,"1.7.0"));
        assertFalse(Updates.sameApp(installed,apk,"1.7.1"));
        assertFalse(Updates.sameApp(installed,installed,"1.7.0"));
        apk.packageName="another.app";
        assertFalse(Updates.sameApp(installed,apk,"1.7.0"));
        apk.packageName=installed.packageName;
        apk.signingInfo=app(installed.packageName,11,(byte)2).signingInfo;
        assertFalse(Updates.sameApp(installed,apk,"1.7.0"));
        apk.signingInfo=null;
        assertFalse(Updates.sameApp(installed,apk,"1.7.0"));
    }
}
