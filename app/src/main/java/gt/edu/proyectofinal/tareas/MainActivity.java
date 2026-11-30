package gt.edu.proyectofinal.tareas;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.res.ColorStateList;
import android.database.sqlite.SQLiteException;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Build;
import android.os.Bundle;
import android.text.InputFilter;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.view.inputmethod.InputMethodManager;
import android.widget.ArrayAdapter;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import java.util.List;

public final class MainActivity extends Activity {
    private static final int PAPER = 0xFFF5F7F3;
    private static final int INK = 0xFF15271F;
    private static final int MUTED = 0xFF4A5E54;
    private static final int GREEN = 0xFF155747;
    private static final int MINT = 0xFFDDF0E7;
    private static final int LINE = 0xFFD6E1D9;
    private static final int RED = 0xFF922F36;
    private static final int WHITE = Color.WHITE;
    private static final String HOME = "home";
    private static final String FORM = "form";
    private static final String LIST = "list";
    private static final String DETAIL = "detail";

    private TaskStore store;
    private LinearLayout root;
    private String screen = HOME;
    private boolean completedTab;
    private boolean formFromList;
    private long selected;
    private EditText titleInput;
    private EditText descriptionInput;
    private Spinner typeInput;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        store = new TaskStore(this);
        root = vertical();
        root.setBackgroundColor(PAPER);
        root.setOnApplyWindowInsetsListener((view, insets) -> {
            if (Build.VERSION.SDK_INT >= 30) {
                android.graphics.Insets bars = insets.getInsets(WindowInsets.Type.systemBars()
                        | WindowInsets.Type.displayCutout() | WindowInsets.Type.ime());
                view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
                return WindowInsets.CONSUMED;
            }
            view.setPadding(insets.getSystemWindowInsetLeft(), insets.getSystemWindowInsetTop(),
                    insets.getSystemWindowInsetRight(), insets.getSystemWindowInsetBottom());
            return insets.consumeSystemWindowInsets();
        });
        setContentView(root);
        root.requestApplyInsets();
        if (Build.VERSION.SDK_INT >= 33) {
            getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                    android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT, this::goBack);
        }

        if (state == null) {
            showHome();
            return;
        }
        completedTab = state.getBoolean("completed");
        formFromList = state.getBoolean("formFromList");
        switch (state.getString("screen", HOME)) {
            case LIST: showList(); break;
            case FORM:
                showForm(state.getString("title", ""), state.getString("description", ""),
                        state.getInt("type"));
                break;
            case DETAIL: showDetail(state.getLong("selected")); break;
            default: showHome();
        }
    }

    private void showHome() {
        reset(HOME);
        LinearLayout sheet = scrollingSheet();
        addHeading(sheet, "Inicio", 38);
        TextView intro = text("Resumen de tareas", 16, MUTED, false);
        add(sheet, intro, 3, 21);

        int[] counts = store.counts();
        LinearLayout stats = new LinearLayout(this);
        stats.setOrientation(LinearLayout.HORIZONTAL);
        add(sheet, stats, 0, 23);
        stats.addView(counter(counts[0], "Pendientes", false), weightWithMargin(0, 6));
        stats.addView(counter(counts[1], "Completadas", true), weightWithMargin(6, 0));

        Button newTask = button("Agregar tarea", GREEN, WHITE);
        add(sheet, newTask, 0, 10);
        newTask.setOnClickListener(view -> openForm(false));
        Button list = button("Ver tareas", WHITE, GREEN);
        add(sheet, list, 0, 0);
        list.setOnClickListener(view -> openList(false));
    }

    private LinearLayout counter(int count, String label, boolean complete) {
        int background = complete ? MINT : WHITE;
        LinearLayout card = vertical();
        card.setPadding(dp(13), dp(17), dp(13), dp(17));
        card.setBackground(shape(background, 20));
        TextView number = text(String.valueOf(count), 35, complete ? GREEN : INK, true);
        add(card, number, 0, 3);
        add(card, text(label, 14, MUTED, true), 0, 0);
        card.setContentDescription(count + " " + label.toLowerCase(java.util.Locale.ROOT));
        card.setFocusable(true);
        card.setOnClickListener(view -> openList(complete));
        card.setBackground(ripple(background, 20));
        return card;
    }

    private void openForm(boolean fromList) {
        formFromList = fromList;
        showForm("", "", 0);
    }

    private void showForm(String title, String description, int typePosition) {
        reset(FORM);
        toolbar("Agregar tarea");
        LinearLayout sheet = scrollingSheet();

        add(sheet, text("Título", 15, INK, true), 0, 7);
        titleInput = input("Ej. Comprar víveres", title, 80, false);
        add(sheet, titleInput, 0, 17);

        add(sheet, text("Descripción", 15, INK, true), 0, 7);
        descriptionInput = input("Escribe qué necesitas hacer", description, 500, true);
        add(sheet, descriptionInput, 0, 17);

        add(sheet, text("Tipo", 15, INK, true), 0, 7);
        typeInput = new Spinner(this, Spinner.MODE_DROPDOWN);
        String[] choices = {"Selecciona un tipo", TaskStore.TYPES[0], TaskStore.TYPES[1], TaskStore.TYPES[2]};
        ArrayAdapter<String> categories = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, choices);
        categories.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        typeInput.setAdapter(categories);
        typeInput.setSelection(typePosition);
        typeInput.setContentDescription("Tipo de tarea");
        typeInput.setPadding(dp(12), 0, dp(12), 0);
        typeInput.setMinimumHeight(dp(54));
        typeInput.setBackground(outline());
        add(sheet, typeInput, 0, 23);

        Button save = button("Guardar tarea", GREEN, WHITE);
        save.setOnClickListener(view -> saveTask());
        add(sheet, save, 0, 0);
        sheet.setFocusableInTouchMode(true);
        sheet.requestFocus();
    }

    private void saveTask() {
        String title = titleInput.getText().toString().trim();
        String description = descriptionInput.getText().toString().trim();
        int category = typeInput.getSelectedItemPosition();
        if (title.isEmpty()) {
            titleInput.setError("Escribe un título.");
            titleInput.requestFocus();
            return;
        }
        if (description.isEmpty()) {
            descriptionInput.setError("Escribe una descripción.");
            descriptionInput.requestFocus();
            return;
        }
        if (category < 1) {
            Toast.makeText(this, "Selecciona Trabajo, Casa o Negocios.", Toast.LENGTH_SHORT).show();
            typeInput.requestFocus();
            return;
        }
        try {
            store.add(title, description, TaskStore.TYPES[category - 1]);
        } catch (SQLiteException failure) {
            Toast.makeText(this, "No se pudo guardar la tarea. Intenta de nuevo.",
                    Toast.LENGTH_LONG).show();
            return;
        }
        hideKeyboard();
        openList(false);
    }

    private void openList(boolean completed) {
        completedTab = completed;
        showList();
    }

    private void showList() {
        reset(LIST);
        toolbar("Lista de tareas");
        LinearLayout tools = vertical();
        tools.setPadding(dp(20), dp(4), dp(20), dp(14));
        root.addView(tools, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout tabs = new LinearLayout(this);
        Button pending = button("Pendientes", completedTab ? WHITE : MINT, GREEN);
        Button completed = button("Completadas", completedTab ? MINT : WHITE, GREEN);
        pending.setSelected(!completedTab);
        completed.setSelected(completedTab);
        pending.setOnClickListener(view -> openList(false));
        completed.setOnClickListener(view -> openList(true));
        tabs.addView(pending, weightWithMargin(0, 5));
        tabs.addView(completed, weightWithMargin(5, 0));
        add(tools, tabs, 0, 10);

        Button newTask = button("Agregar tarea", GREEN, WHITE);
        newTask.setOnClickListener(view -> openForm(true));
        add(tools, newTask, 0, 0);

        List<TaskStore.Task> tasks = store.list(completedTab);
        if (tasks.isEmpty()) {
            TextView empty = text(completedTab ? "Aún no tienes tareas completadas."
                    : "No tienes tareas pendientes.", 16, MUTED, false);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(dp(20), dp(24), dp(20), dp(24));
            root.addView(empty, new LinearLayout.LayoutParams(-1, 0, 1));
        } else {
            ListView list = new ListView(this);
            list.setAdapter(new TaskAdapter(tasks));
            list.setDivider(null);
            list.setPadding(dp(20), 0, dp(20), dp(12));
            list.setClipToPadding(false);
            list.setSelector(android.R.color.transparent);
            root.addView(list, new LinearLayout.LayoutParams(-1, 0, 1));
        }
    }

    private final class TaskAdapter extends BaseAdapter {
        private final List<TaskStore.Task> tasks;

        TaskAdapter(List<TaskStore.Task> tasks) {
            this.tasks = tasks;
        }

        @Override public int getCount() { return tasks.size(); }
        @Override public TaskStore.Task getItem(int index) { return tasks.get(index); }
        @Override public long getItemId(int index) { return getItem(index).id; }
        @Override public boolean hasStableIds() { return true; }

        @Override
        public View getView(int position, View recycled, ViewGroup parent) {
            TaskStore.Task task = getItem(position);
            LinearLayout wrapper = recycled == null ? vertical() : (LinearLayout) recycled;
            wrapper.removeAllViews();
            wrapper.setPadding(0, 0, 0, dp(10));
            LinearLayout card = vertical();
            card.setPadding(dp(15), dp(10), dp(15), dp(14));
            card.setBackground(outline());
            add(wrapper, card, 0, 0);

            TextView category = text(task.category, 13, GREEN, true);
            add(card, category, 3, 4);
            TextView title = text(task.title, 20, INK, true);
            title.setMinHeight(dp(47));
            title.setGravity(Gravity.CENTER_VERTICAL);
            title.setFocusable(true);
            title.setBackground(ripple(WHITE, 8));
            title.setOnClickListener(view -> showDetail(task.id));
            add(card, title, 0, 4);

            LinearLayout actions = new LinearLayout(MainActivity.this);
            actions.setGravity(Gravity.END);
            if (!task.completed) {
                Button complete = button("Completar", MINT, GREEN);
                complete.setContentDescription("Completar " + task.title);
                complete.setOnClickListener(view -> changeTask(task.id, true));
                actions.addView(complete, weightWithMargin(0, 5));
            }
            Button remove = button("Eliminar", 0xFFF9ECEC, RED);
            remove.setContentDescription("Eliminar " + task.title);
            remove.setOnClickListener(view -> confirmRemoval(task));
            if (task.completed) {
                actions.addView(remove, new LinearLayout.LayoutParams(-2, -2));
            } else {
                actions.addView(remove, weightWithMargin(5, 0));
            }
            add(card, actions, 0, 0);
            return wrapper;
        }
    }

    private void showDetail(long id) {
        TaskStore.Task task = store.find(id);
        if (task == null) {
            showList();
            return;
        }
        selected = id;
        reset(DETAIL);
        toolbar("Detalle");
        LinearLayout sheet = scrollingSheet();
        addHeading(sheet, task.title, 30);

        LinearLayout card = vertical();
        card.setPadding(dp(17), dp(17), dp(17), dp(17));
        card.setBackground(outline());
        add(sheet, card, 9, 0);
        detailField(card, "Descripción", task.description, false);
        detailField(card, "Tipo", task.category, false);
        detailField(card, "Estado", task.completed ? "Completada" : "Pendiente", true);
    }

    private void detailField(LinearLayout card, String name, String value, boolean last) {
        add(card, text(name, 13, MUTED, true), 0, 4);
        TextView label = text(value, 17, INK, false);
        label.setTextIsSelectable(true);
        add(card, label, 0, last ? 0 : 17);
    }

    private void confirmRemoval(TaskStore.Task task) {
        new AlertDialog.Builder(this).setTitle("Eliminar tarea")
                .setMessage("¿Quieres eliminar «" + task.title + "»?")
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Eliminar", (dialog, which) -> changeTask(task.id, false))
                .show();
    }

    private void changeTask(long id, boolean complete) {
        try {
            if (complete) {
                store.complete(id);
            } else {
                store.remove(id);
            }
            showList();
        } catch (SQLiteException failure) {
            Toast.makeText(this, "No se pudo actualizar la lista. Intenta de nuevo.",
                    Toast.LENGTH_LONG).show();
        }
    }

    private void reset(String destination) {
        screen = destination;
        root.removeAllViews();
        titleInput = null;
        descriptionInput = null;
        typeInput = null;
    }

    private void toolbar(String title) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(20), dp(5), dp(20), dp(11));
        root.addView(row, new LinearLayout.LayoutParams(-1, -2));
        Button back = button("‹", WHITE, GREEN);
        back.setTextSize(25);
        back.setPadding(0, 0, 0, 0);
        back.setMinimumWidth(0);
        back.setContentDescription("Volver");
        back.setOnClickListener(view -> goBack());
        LinearLayout.LayoutParams backSize = new LinearLayout.LayoutParams(dp(48), dp(48));
        backSize.rightMargin = dp(12);
        row.addView(back, backSize);
        TextView name = text(title, 24, INK, true);
        markHeading(name);
        row.addView(name, new LinearLayout.LayoutParams(0, -2, 1));
    }

    private void goBack() {
        switch (screen) {
            case DETAIL: showList(); break;
            case FORM:
                hideKeyboard();
                if (formFromList) showList(); else showHome();
                break;
            case LIST: showHome(); break;
            default: finish();
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onBackPressed() {
        goBack();
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putString("screen", screen);
        out.putBoolean("completed", completedTab);
        out.putBoolean("formFromList", formFromList);
        out.putLong("selected", selected);
        if (FORM.equals(screen)) {
            out.putString("title", titleInput.getText().toString());
            out.putString("description", descriptionInput.getText().toString());
            out.putInt("type", typeInput.getSelectedItemPosition());
        }
    }

    @Override
    protected void onDestroy() {
        store.close();
        super.onDestroy();
    }

    private LinearLayout scrollingSheet() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        LinearLayout sheet = vertical();
        sheet.setPadding(dp(20), dp(16), dp(20), dp(24));
        scroll.addView(sheet, new ViewGroup.LayoutParams(-1, -2));
        return sheet;
    }

    private LinearLayout vertical() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        return layout;
    }

    private void add(LinearLayout parent, View child, int top, int bottom) {
        LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(-1, -2);
        size.topMargin = dp(top);
        size.bottomMargin = dp(bottom);
        parent.addView(child, size);
    }

    private LinearLayout.LayoutParams weightWithMargin(int start, int end) {
        LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(0, -2, 1);
        size.setMarginStart(dp(start));
        size.setMarginEnd(dp(end));
        return size;
    }

    private void addHeading(LinearLayout sheet, String title, int size) {
        TextView heading = text(title, size, INK, true);
        markHeading(heading);
        add(sheet, heading, 0, 3);
    }

    private void markHeading(TextView heading) {
        if (Build.VERSION.SDK_INT >= 28) heading.setAccessibilityHeading(true);
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setTypeface(Typeface.create(bold ? "sans-serif-medium" : "sans-serif", Typeface.NORMAL));
        return view;
    }

    private EditText input(String hint, String value, int maxLength, boolean multiLine) {
        EditText view = new EditText(this);
        view.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
                | (multiLine ? InputType.TYPE_TEXT_FLAG_MULTI_LINE : 0));
        view.setSingleLine(!multiLine);
        if (multiLine) {
            view.setMinLines(3);
            view.setMaxLines(6);
            view.setGravity(Gravity.TOP | Gravity.START);
        }
        view.setTextSize(16);
        view.setTextColor(INK);
        view.setHintTextColor(MUTED);
        view.setPadding(dp(13), dp(12), dp(13), dp(12));
        view.setMinimumHeight(dp(54));
        view.setFilters(new InputFilter[]{new InputFilter.LengthFilter(maxLength)});
        view.setHint(hint);
        view.setText(value);
        view.setBackground(outline());
        return view;
    }

    private Button button(String label, int background, int foreground) {
        Button button = new Button(this);
        button.setAllCaps(false);
        button.setText(label);
        button.setTextColor(foreground);
        button.setTextSize(15);
        button.setLetterSpacing(0);
        button.setMinHeight(dp(48));
        button.setPadding(dp(10), dp(9), dp(10), dp(9));
        button.setStateListAnimator(null);
        button.setBackground(ripple(background, 13));
        return button;
    }

    private GradientDrawable shape(int color, int radius) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(color);
        shape.setCornerRadius(dp(radius));
        return shape;
    }

    private GradientDrawable outline() {
        GradientDrawable border = shape(WHITE, 13);
        border.setStroke(dp(1), LINE);
        return border;
    }

    private RippleDrawable ripple(int color, int radius) {
        return new RippleDrawable(ColorStateList.valueOf(0x30155747), shape(color, radius), null);
    }

    private void hideKeyboard() {
        View focused = getCurrentFocus();
        if (focused != null) {
            getSystemService(InputMethodManager.class)
                    .hideSoftInputFromWindow(focused.getWindowToken(), 0);
            focused.clearFocus();
        }
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
