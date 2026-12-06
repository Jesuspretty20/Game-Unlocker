package io.github.rushiranpise.gameunlocker;

import android.os.Build;
import java.lang.reflect.Field;
import android.util.Log;
import io.github.libxposed.api.XposedModule;

public final class GAMEUNLOCKER extends XposedModule {
    private static final String TAG = "GameUnlockerV16";
    private boolean systemServer;

    @Override
    public void onModuleLoaded(ModuleLoadedParam param) {
        systemServer = param.isSystemServer();
    }

    @Override
    public void onSystemServerStarting(SystemServerStartingParam param) {
        // Deliberately do not modify system-wide properties.
        Log.i(TAG, "System framework scope loaded; no global changes applied");
    }

    @Override
    public void onPackageLoaded(PackageLoadedParam param) {
        if (systemServer || param == null) return;
        final String packageName;
        try {
            if (!param.isFirstPackage()) return;
            packageName = param.getPackageName();
            if (packageName == null || packageName.isEmpty()) return;
            if (Build.VERSION.SDK_INT >= 37) {
                android.content.pm.ApplicationInfo info = param.getApplicationInfo();
                if (info == null || info.targetSdkVersion >= 37) {
                    Log.i(TAG, "Skipping unsupported or unknown app metadata: " + packageName);
                    return;
                }
            }
        } catch (RuntimeException e) {
            Log.w(TAG, "Package metadata unavailable; no changes applied", e);
            return;
        }
        boolean applied;
        // Only packages with an original, explicit game profile are supported.
        switch (packageName) {
            case "com.dts.freefiremax":
            case "com.dts.freefireth":
            case "com.mobile.legends":
                applied = applyProfile("MANUFACTURER", "Xiaomi", "MODEL", "23049PCD8G");
                break;
            case "com.activision.callofduty.shooter":
            case "com.activision.callofudty.warzone":
            case "com.ea.gp.fifamobile":
            case "com.gameloft.android.ANMP.GloftA9HM":
            case "com.madfingergames.legends":
            case "com.pearlabyss.blackdesertm":
            case "com.pearlabyss.blackdesertm.gl":
                applied = applyProfile("BRAND", "asus", "MANUFACTURER", "asus", "DEVICE", "AI2201", "MODEL", "ASUS_AI2201");
                break;
            case "com.garena.game.codm":
            case "com.tencent.tmgp.kr.codm":
            case "com.vng.codmvn":
            case "com.garena.game.kgvn":
                applied = applyProfile("MANUFACTURER", "Sony", "MODEL", "SO-52A");
                break;
            case "com.netease.lztgglobal":
            case "com.pubg.imobile":
            case "com.pubg.krmobile":
            case "com.rekoo.pubgm":
            case "com.riotgames.league.wildrift":
            case "com.riotgames.league.wildrifttw":
            case "com.riotgames.league.wildriftvn":
            case "com.riotgames.league.teamfighttactics":
            case "com.riotgames.league.teamfighttacticstw":
            case "com.riotgames.league.teamfighttacticsvn":
            case "com.tencent.ig":
            case "com.tencent.tmgp.pubgmhd":
            case "com.vng.pubgmobile":
            case "vng.games.revelation.mobile":
            case "com.ngame.allstar.eu":
            case "com.mojang.minecraftpe":
            case "com.YoStar.AetherGazer":
            case "com.miHoYo.GenshinImpact":
            case "com.garena.game.lmjx":
                applied = applyProfile("MANUFACTURER", "OnePlus", "MODEL", "IN2020");
                break;
            case "com.epicgames.fortnite":
            case "com.epicgames.portal":
            case "com.tencent.lolm":
            case "jp.konami.pesam":
                applied = applyProfile("MANUFACTURER", "OnePlus", "MODEL", "LE2123");
                break;
            case "com.ea.gp.apexlegendsmobilefps":
            case "com.mobilelegends.mi":
            case "com.levelinfinite.hotta.gp":
            case "com.supercell.clashofclans":
            case "com.vng.mlbbvn":
                applied = applyProfile("MANUFACTURER", "Xiaomi", "MODEL", "2107113SI");
                break;
            case "com.levelinfinite.sgameGlobal":
            case "com.tencent.tmgp.sgame":
                applied = applyProfile("MANUFACTURER", "Xiaomi", "MODEL", "2210132C");
                break;
            case "com.proximabeta.mf.uamo":
                applied = applyProfile("MANUFACTURER", "blackshark", "MODEL", "2SM-X706B");
                break;
            case "com.tencent.KiHan":
            case "com.tencent.tmgp.cf":
            case "com.tencent.tmgp.cod":
            case "com.tencent.tmgp.gnyx":
                applied = applyProfile("MANUFACTURER", "vivo", "MODEL", "V2243A");
                break;
            default:
                return;
        }
        Log.i(TAG, packageName
                + (applied ? " profile applied" : " profile incomplete"));
    }

    private static boolean applyProfile(String... properties) {
        int count = properties.length / 2;
        Field[] fields = new Field[count];
        Object[] original = new Object[count];
        int written = 0;
        try {
            for (int i = 0; i < count; i++) {
                fields[i] = Build.class.getDeclaredField(properties[i * 2]);
                fields[i].setAccessible(true);
                original[i] = fields[i].get(null);
            }
            for (int i = 0; i < count; i++) {
                fields[i].set(null, properties[i * 2 + 1]);
                written++;
                if (!properties[i * 2 + 1].equals(fields[i].get(null))) {
                    throw new IllegalStateException("Profile verification failed");
                }
            }
            return true;
        } catch (ReflectiveOperationException | RuntimeException e) {
            Log.w(TAG, "Profile unavailable; restoring previous values", e);
            for (int i = written - 1; i >= 0; i--) {
                try {
                    fields[i].set(null, original[i]);
                } catch (ReflectiveOperationException | RuntimeException rollbackError) {
                    Log.w(TAG, "Could not restore " + fields[i].getName(), rollbackError);
                }
            }
            return false;
        } finally {
            for (Field field : fields) {
                if (field != null) {
                    try { field.setAccessible(false); }
                    catch (RuntimeException ignored) { }
                }
            }
        }
    }
}
