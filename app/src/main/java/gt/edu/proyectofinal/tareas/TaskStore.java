package gt.edu.proyectofinal.tareas;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.List;

final class TaskStore extends SQLiteOpenHelper {
    static final String[] TYPES = {"Trabajo", "Casa", "Negocios"};
    private static final String[] COLUMNS = {"id", "title", "description", "category", "completed"};

    TaskStore(Context context) {
        super(context, "tasks.db", null, 1);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE tasks (id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "title TEXT NOT NULL CHECK(length(trim(title)) > 0), "
                + "description TEXT NOT NULL CHECK(length(trim(description)) > 0), "
                + "category TEXT NOT NULL CHECK(category IN ('Trabajo','Casa','Negocios')), "
                + "completed INTEGER NOT NULL DEFAULT 0 CHECK(completed IN (0,1)))");
        db.execSQL("CREATE INDEX tasks_by_status ON tasks(completed, id)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        throw new IllegalStateException("No hay una migración para esta versión de la base de datos.");
    }

    void add(String title, String description, String category) {
        ContentValues values = new ContentValues();
        values.put("title", title.trim());
        values.put("description", description.trim());
        values.put("category", category);
        getWritableDatabase().insertOrThrow("tasks", null, values);
    }

    List<Task> list(boolean completed) {
        List<Task> tasks = new ArrayList<>();
        try (Cursor rows = getReadableDatabase().query("tasks", COLUMNS,
                "completed = ?", new String[]{completed ? "1" : "0"}, null, null, "id DESC")) {
            while (rows.moveToNext()) tasks.add(read(rows));
        }
        return tasks;
    }

    Task find(long id) {
        try (Cursor row = getReadableDatabase().query("tasks", COLUMNS, "id = ?",
                new String[]{String.valueOf(id)}, null, null, null)) {
            return row.moveToFirst() ? read(row) : null;
        }
    }

    int[] counts() {
        try (Cursor counts = getReadableDatabase().rawQuery(
                "SELECT COUNT(*) - COUNT(CASE WHEN completed = 1 THEN 1 END), "
                        + "COUNT(CASE WHEN completed = 1 THEN 1 END) FROM tasks", null)) {
            counts.moveToFirst();
            return new int[]{counts.getInt(0), counts.getInt(1)};
        }
    }

    boolean complete(long id) {
        ContentValues values = new ContentValues();
        values.put("completed", 1);
        return getWritableDatabase().update("tasks", values, "id = ? AND completed = 0",
                new String[]{String.valueOf(id)}) == 1;
    }

    boolean remove(long id) {
        return getWritableDatabase().delete("tasks", "id = ?", new String[]{String.valueOf(id)}) == 1;
    }

    private Task read(Cursor row) {
        return new Task(row.getLong(0), row.getString(1), row.getString(2), row.getString(3),
                row.getInt(4) == 1);
    }

    static final class Task {
        final long id;
        final String title;
        final String description;
        final String category;
        final boolean completed;

        Task(long id, String title, String description, String category, boolean completed) {
            this.id = id;
            this.title = title;
            this.description = description;
            this.category = category;
            this.completed = completed;
        }
    }
}
