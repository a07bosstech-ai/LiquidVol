package com.example.liquidvolume;

import android.app.Dialog;
import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.view.Window;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage.LoadPackageParam;

public class Hook implements IXposedHookLoadPackage {
    private static final int BLUR_RADIUS = 90;   // intensité du flou
    private static final int CORNER_DP = 28;     // arrondi des coins

    @Override
    public void handleLoadPackage(LoadPackageParam lpp) {
        if (!"com.android.systemui".equals(lpp.packageName)) return;

        Class<?> c = XposedHelpers.findClassIfExists(
                "com.android.systemui.volume.VolumeDialogImpl", lpp.classLoader);
        if (c == null) {
            XposedBridge.log("LiquidVolume: VolumeDialogImpl introuvable");
            return;
        }

        XC_MethodHook hook = new XC_MethodHook() {
            @Override
            protected void afterHookedMethod(MethodHookParam param) {
                try { apply(param.thisObject); }
                catch (Throwable t) { XposedBridge.log("LiquidVolume: " + t); }
            }
        };
        XposedBridge.hookAllMethods(c, "initDialog", hook);
        XposedBridge.hookAllMethods(c, "showH", hook);
    }

    private void apply(Object impl) {
        Dialog dialog = (Dialog) XposedHelpers.getObjectField(impl, "mDialog");
        View panel = (View) XposedHelpers.getObjectField(impl, "mDialogRowsView");
        if (panel == null) panel = (View) XposedHelpers.getObjectField(impl, "mDialogView");
        if (dialog == null || panel == null) return;

        float d = panel.getResources().getDisplayMetrics().density;

        // Verre : dégradé translucide + liseré lumineux
        GradientDrawable glass = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{0x70FFFFFF, 0x20FFFFFF, 0x40FFFFFF});
        glass.setCornerRadius(CORNER_DP * d);
        glass.setStroke((int) Math.max(1, d), 0x99FFFFFF);
        panel.setBackground(glass);
        panel.setClipToOutline(true);

        // Flou en temps réel de ce qu'il y a derrière
        Window w = dialog.getWindow();
        if (w != null) {
            w.addFlags(android.view.WindowManager.LayoutParams.FLAG_BLUR_BEHIND);
            w.setBackgroundBlurRadius(BLUR_RADIUS);
        }
    }
}
