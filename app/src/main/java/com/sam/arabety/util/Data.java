package com.sam.arabety.util;

import android.content.Context;

import com.sam.arabety.backup.Backup;
import com.sam.arabety.widget.ArabetyWidget;

import java.util.ArrayList;
import java.util.List;

public class Data {

    public interface Listener {
        void onDataChanged();
    }

    private static final List<Listener> listeners = new ArrayList<>();

    public static void add(Listener l) {
        if (!listeners.contains(l)) listeners.add(l);
    }

    public static void remove(Listener l) {
        listeners.remove(l);
    }

    /** call after any write: refreshes screens, the widget, and asks for a backup */
    public static void changed(Context c) {
        final Context app = c.getApplicationContext();
        for (Listener l : new ArrayList<>(listeners)) {
            try {
                l.onDataChanged();
            } catch (Exception ignored) {
            }
        }
        try {
            ArabetyWidget.updateAll(app);
        } catch (Exception ignored) {
        }
        Backup.request(app);
    }
}
