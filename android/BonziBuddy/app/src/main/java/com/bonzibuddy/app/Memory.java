package com.bonzibuddy.app;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.List;

/** O que o Bonzi lembra, guardado só neste aparelho. */
final class Memory extends SQLiteOpenHelper {
    private static final int HISTORY = 200;
    private static Memory one;

    static synchronized Memory of(Context c) {
        if (one == null) one = new Memory(c.getApplicationContext());
        return one;
    }

    static final class Reminder {
        final int id;
        final long at;
        final String text;

        Reminder(int id, long at, String text) {
            this.id = id;
            this.at = at;
            this.text = text;
        }
    }

    private Memory(Context c) { super(c, "memoria.db", null, 1); }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE fact (k TEXT PRIMARY KEY, v TEXT)");
        db.execSQL("CREATE TABLE line (id INTEGER PRIMARY KEY, kind TEXT, v TEXT)"); // nota, gosto ou conversa
        db.execSQL("CREATE TABLE reminder (id INTEGER PRIMARY KEY AUTOINCREMENT, at INTEGER, v TEXT)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int from, int to) {}

    String get(String key) {
        try (Cursor c = getReadableDatabase().rawQuery("SELECT v FROM fact WHERE k=?", new String[]{key})) {
            return c.moveToFirst() ? c.getString(0) : "";
        }
    }

    void set(String key, String value) {
        ContentValues v = new ContentValues();
        v.put("k", key);
        v.put("v", value);
        getWritableDatabase().insertWithOnConflict("fact", null, v, SQLiteDatabase.CONFLICT_REPLACE);
    }

    String name() { return get("nome"); }

    /** De -5 (magoado) a 5 (melhor amigo). */
    int affection() {
        String s = get("afeto");
        return s.isEmpty() ? 0 : Integer.parseInt(s);
    }

    void feel(int change) { set("afeto", "" + Math.max(-5, Math.min(5, affection() + change))); }

    void add(String kind, String text) {
        ContentValues v = new ContentValues();
        v.put("kind", kind);
        v.put("v", text);
        getWritableDatabase().insert("line", null, v);
    }

    void log(String who, String text) {
        add("conversa", who + ": " + text);
        getWritableDatabase().execSQL("DELETE FROM line WHERE kind='conversa' AND id NOT IN (SELECT id FROM line WHERE kind='conversa' ORDER BY id DESC LIMIT " + HISTORY + ")");
    }

    /** Os mais recentes por último. */
    List<String> list(String kind, int max) {
        List<String> all = new ArrayList<>();
        try (Cursor c = getReadableDatabase().rawQuery("SELECT v FROM line WHERE kind=? ORDER BY id DESC LIMIT " + max, new String[]{kind})) {
            while (c.moveToNext()) all.add(0, c.getString(0));
        }
        return all;
    }

    void clear(String kind) { getWritableDatabase().delete("line", "kind=?", new String[]{kind}); }

    int remind(long at, String text) {
        ContentValues v = new ContentValues();
        v.put("at", at);
        v.put("v", text);
        return (int) getWritableDatabase().insert("reminder", null, v);
    }

    List<Reminder> reminders() {
        List<Reminder> all = new ArrayList<>();
        try (Cursor c = getReadableDatabase().rawQuery("SELECT id, at, v FROM reminder ORDER BY at", null)) {
            while (c.moveToNext()) all.add(new Reminder(c.getInt(0), c.getLong(1), c.getString(2)));
        }
        return all;
    }

    void done(int id) { getWritableDatabase().delete("reminder", "id=?", new String[]{"" + id}); }

    void forget() {
        for (String t : new String[]{"fact", "line", "reminder"}) getWritableDatabase().delete(t, null, null);
    }
}
