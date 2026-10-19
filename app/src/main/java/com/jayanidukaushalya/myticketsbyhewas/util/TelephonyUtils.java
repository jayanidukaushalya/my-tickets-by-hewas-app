package com.jayanidukaushalya.myticketsbyhewas.util;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.telephony.TelephonyManager;

import androidx.annotation.Nullable;

public final class TelephonyUtils {

    private TelephonyUtils() {
    }

    public static boolean canUseTelephony(Context context) {
        if (!context.getPackageManager().hasSystemFeature(PackageManager.FEATURE_TELEPHONY)) {
            return false;
        }
        TelephonyManager telephonyManager = context.getSystemService(TelephonyManager.class);
        return telephonyManager != null
                && telephonyManager.getPhoneType() != TelephonyManager.PHONE_TYPE_NONE;
    }

    public static boolean dial(Context context, String phoneNumber) {
        Intent intent = new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + Uri.encode(phoneNumber)));
        return start(context, intent);
    }

    public static boolean composeSms(Context context, @Nullable String phoneNumber, String message) {
        String recipient = phoneNumber != null ? Uri.encode(phoneNumber) : "";
        Intent intent = new Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:" + recipient));
        intent.putExtra("sms_body", message);
        return start(context, intent);
    }

    public static String networkOperatorName(Context context) {
        TelephonyManager telephonyManager = context.getSystemService(TelephonyManager.class);
        if (telephonyManager == null) return "";
        String name = telephonyManager.getNetworkOperatorName();
        return name != null ? name : "";
    }

    public static String simStateLabel(Context context) {
        TelephonyManager telephonyManager = context.getSystemService(TelephonyManager.class);
        if (telephonyManager == null) return "Unavailable";
        switch (telephonyManager.getSimState()) {
            case TelephonyManager.SIM_STATE_READY:
                return "Ready";
            case TelephonyManager.SIM_STATE_ABSENT:
                return "No SIM";
            case TelephonyManager.SIM_STATE_PIN_REQUIRED:
            case TelephonyManager.SIM_STATE_PUK_REQUIRED:
                return "Locked";
            default:
                return "Unknown";
        }
    }

    private static boolean start(Context context, Intent intent) {
        try {
            context.startActivity(intent);
            return true;
        } catch (ActivityNotFoundException e) {
            return false;
        }
    }
}
