#!/usr/bin/env python3
"""JVM test using synthetic framework interfaces; does not execute Android hooks."""
import pathlib, tempfile, subprocess
source=pathlib.Path("app/src/main/java/io/github/rushiranpise/gameunlocker/GAMEUNLOCKER.java")
files={
"android/os/Build.java": """package android.os; public class Build {
 public static String MANUFACTURER="original",MODEL="original",BRAND="original",DEVICE="original";
 public static class VERSION { public static int SDK_INT=36; }
}""",
"android/content/pm/ApplicationInfo.java": """package android.content.pm; public class ApplicationInfo { public int targetSdkVersion; }""",
"android/util/Log.java": """package android.util; public class Log { public static int i(String t,String s){return 0;} public static int w(String t,String s,Throwable e){return 0;} }""",
"io/github/libxposed/api/XposedModule.java": """package io.github.libxposed.api;
import android.content.pm.ApplicationInfo;
public class XposedModule {
 public void onModuleLoaded(ModuleLoadedParam p){}
 public void onSystemServerStarting(SystemServerStartingParam p){}
 public void onPackageLoaded(PackageLoadedParam p){}
 public static class ModuleLoadedParam {public boolean isSystemServer(){return false;}}
 public static class SystemServerStartingParam {}
 public static class PackageLoadedParam {
 public boolean first=true,broken=false; public String name="unrelated"; public ApplicationInfo info;
 public boolean isFirstPackage(){if(broken) throw new IllegalStateException(); return first;}
 public String getPackageName(){return name;}
 public ApplicationInfo getApplicationInfo(){return info;}
 }
}""",
"Test.java": """import android.os.Build;
import android.content.pm.ApplicationInfo;
import io.github.libxposed.api.XposedModule.PackageLoadedParam;
import io.github.rushiranpise.gameunlocker.GAMEUNLOCKER;
public class Test {
 static void same(){if(!Build.MODEL.equals("original")||!Build.MANUFACTURER.equals("original"))throw new AssertionError();}
 public static void main(String[] args) {
  GAMEUNLOCKER g=new GAMEUNLOCKER();
  g.onPackageLoaded(null); same();
  PackageLoadedParam p=new PackageLoadedParam();
  p.name="com.dts.freefireth"; p.broken=true; g.onPackageLoaded(p); same();
  p.broken=false; p.first=false; g.onPackageLoaded(p); same();
  p.first=true; Build.VERSION.SDK_INT=37; g.onPackageLoaded(p); same();
  p.info=new ApplicationInfo(); p.info.targetSdkVersion=37; g.onPackageLoaded(p); same();
  p.info.targetSdkVersion=36; p.name="unrelated"; g.onPackageLoaded(p); same();
  p.name=null; g.onPackageLoaded(p); same();
  p.name=""; g.onPackageLoaded(p); same();
  System.out.println("PASS: eight guard cases; no real Android hooks exercised");
 }
}"""
}
with tempfile.TemporaryDirectory() as tmp:
 p=pathlib.Path(tmp)
 for n,s in files.items():
  f=p/n; f.parent.mkdir(parents=True,exist_ok=True); f.write_text(s)
 subprocess.run(["javac","-d",str(p),str(source),*[str(p/n) for n in files]],check=True)
 subprocess.run(["java","-cp",str(p),"Test"],check=True)
