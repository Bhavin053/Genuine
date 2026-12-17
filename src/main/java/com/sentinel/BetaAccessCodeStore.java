package com.sentinel;

import java.util.prefs.Preferences;

/** Stores the beta invitation code locally, separate from provider API keys. */
public final class BetaAccessCodeStore {

    private static final String ACCESS_CODE_KEY = "beta_access_code";
    private static final Preferences PREFERENCES =
            Preferences.userNodeForPackage(BetaAccessCodeStore.class);

    private BetaAccessCodeStore() {
    }

    public static String getAccessCode() {
        return PREFERENCES.get(ACCESS_CODE_KEY, "");
    }

    public static void saveAccessCode(String accessCode) {
        if (accessCode == null || accessCode.isBlank()) {
            PREFERENCES.remove(ACCESS_CODE_KEY);
        } else {
            PREFERENCES.put(ACCESS_CODE_KEY, accessCode.trim());
        }
    }
}
