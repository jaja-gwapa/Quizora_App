package com.example.myapplication;

import android.app.Activity;
import android.view.View;

public final class NavigationHelper {

    private NavigationHelper() {
    }

    /**
     * Wires {@link R.id#navBack} to run the given action (typically {@code finish()} or
     * {@code activity.onBackPressed()} so the user returns to the previous screen instead of
     * leaving the app when the stack is built correctly).
     */
    public static void setupNavBack(Activity activity, Runnable onBack) {
        View back = activity.findViewById(R.id.navBack);
        if (back != null) {
            back.setOnClickListener(v -> onBack.run());
        }
    }
}
