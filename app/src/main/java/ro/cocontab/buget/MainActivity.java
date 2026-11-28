package ro.cocontab.buget;

import android.app.Activity;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.ArrayAdapter;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class MainActivity extends Activity {
    private static final int BACKGROUND = 0xffeeeeee;
    private static final int SURFACE = 0xffddccaa;
    private static final int BORDER = 0xff222222;
    private static final int BUTTON_COLOR = 0xff808000;
    private static final String CATEGORY_SHOPPING = "cumparaturi";
    private static final String CATEGORY_HOME = "casa";

    private final List<Expense> expenses = new ArrayList<>();
    private String budget = "0";
    private int currentPage;
    private boolean changed;

    private LinearLayout root;
    private LinearLayout[] pages;
    private TextView statusIndicator;
    private EditText budgetInput;
    private EditText productInput;
    private EditText priceInput;
    private Spinner categoryInput;
    private LinearLayout homeExpenses;
    private LinearLayout shoppingExpenses;
    private TextView budgetTotal;
    private TextView spentTotal;
    private TextView remainingTotal;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setStatusBarColor(BORDER);
        getWindow().setNavigationBarColor(BORDER);
        loadData();
        buildInterface();
        refreshDataViews();
        if (savedInstanceState == null) {
            showPage(0);
            changed = false;
        } else {
            budgetInput.setText(savedInstanceState.getString("budgetInput", ""));
            productInput.setText(savedInstanceState.getString("productInput", ""));
            priceInput.setText(savedInstanceState.getString("priceInput", ""));
            categoryInput.setSelection(savedInstanceState.getInt("categoryInput", 0));
            showPage(savedInstanceState.getInt("currentPage", 0));
            changed = savedInstanceState.getBoolean("changed", false);
        }
        updateStatusColor();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        outState.putString("budgetInput", budgetInput.getText().toString());
        outState.putString("productInput", productInput.getText().toString());
        outState.putString("priceInput", priceInput.getText().toString());
        outState.putInt("categoryInput", categoryInput.getSelectedItemPosition());
        outState.putInt("currentPage", currentPage);
        outState.putBoolean("changed", changed);
        super.onSaveInstanceState(outState);
    }

    private void buildInterface() {
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BACKGROUND);
        root.setPadding(dp(12), dp(12), dp(12), dp(12));
        setContentView(root);

        LinearLayout controls = new LinearLayout(this);
        controls.setGravity(Gravity.CENTER_VERTICAL);
        controls.setBackgroundColor(0xffeeee55);
        controls.setPadding(dp(8), dp(4), dp(8), dp(4));
        root.addView(controls, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(52)));

        Button previous = makeButton("<");
        controls.addView(previous, new LinearLayout.LayoutParams(dp(52), dp(42)));
        previous.setOnClickListener(v -> showPage((currentPage + 2) % 3));

        Button next = makeButton(">");
        LinearLayout.LayoutParams nextParams = new LinearLayout.LayoutParams(dp(52), dp(42));
        nextParams.leftMargin = dp(8);
        controls.addView(next, nextParams);
        next.setOnClickListener(v -> showPage((currentPage + 1) % 3));

        statusIndicator = new TextView(this);
        statusIndicator.setBackgroundColor(0xff008000);
        statusIndicator.setContentDescription("Stare salvare");
        statusIndicator.setClickable(true);
        statusIndicator.setFocusable(true);
        LinearLayout.LayoutParams statusParams = new LinearLayout.LayoutParams(dp(44), dp(36));
        statusParams.leftMargin = dp(16);
        statusParams.gravity = Gravity.CENTER_VERTICAL;
        controls.addView(statusIndicator, statusParams);
        statusIndicator.setOnClickListener(v -> {
            changed = false;
            updateStatusColor();
        });

        ScrollView[] containers = new ScrollView[3];
        pages = new LinearLayout[3];
        for (int i = 0; i < 3; i++) {
            containers[i] = new ScrollView(this);
            containers[i].setFillViewport(true);
            containers[i].setBackgroundColor(SURFACE);
            LinearLayout.LayoutParams pageParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
            pageParams.topMargin = dp(10);
            root.addView(containers[i], pageParams);

            pages[i] = new LinearLayout(this);
            pages[i].setOrientation(LinearLayout.VERTICAL);
            pages[i].setPadding(dp(12), dp(12), dp(12), dp(12));
            containers[i].addView(pages[i]);
        }

        buildEntryPage(pages[0]);
        buildListsPage(pages[1]);
        buildSummaryPage(pages[2]);
    }

    private void buildEntryPage(LinearLayout page) {
        LinearLayout budgetCard = addCard(page, 0);
        addLabel(budgetCard, "Buget:");
        budgetInput = makeInput("0", InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        budgetInput.setHint("Introdu bugetul");
        budgetInput.setFilters(new android.text.InputFilter[] {
                new android.text.InputFilter.LengthFilter(12)
        });
        budgetCard.addView(budgetInput, matchWrap());
        addActionButton(budgetCard, "Salveaza", v -> {
            budget = budgetInput.getText().toString().trim();
            if (budget.isEmpty()) {
                budget = "0";
            }
            refreshDataViews();
            persistData();
            markChanged();
        });

        LinearLayout expenseCard = addCard(page, dp(12));
        addLabel(expenseCard, "Produs");
        productInput = makeInput("", InputType.TYPE_CLASS_TEXT);
        productInput.setHint("Numele produsului");
        expenseCard.addView(productInput, matchWrap());

        addLabel(expenseCard, "Pret:");
        priceInput = makeInput("", InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        priceInput.setHint("Pretul");
        expenseCard.addView(priceInput, matchWrap());

        addLabel(expenseCard, "Categorie");
        categoryInput = new Spinner(this);
        ArrayAdapter<String> categories = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item,
                new String[] { CATEGORY_SHOPPING, CATEGORY_HOME });
        categories.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        categoryInput.setAdapter(categories);
        expenseCard.addView(categoryInput, matchWrap());

        addActionButton(expenseCard, "Salveaza", v -> saveExpense());

        LinearLayout clearCard = addCard(page, dp(12));
        addActionButton(clearCard, "Sterge tot", v -> clearAll());
    }

    private void buildListsPage(LinearLayout page) {
        addLabel(page, "Casa");
        homeExpenses = addCard(page, dp(4));
        addLabel(page, "Cumparaturi");
        shoppingExpenses = addCard(page, dp(4));
    }

    private void buildSummaryPage(LinearLayout page) {
        addLabel(page, "Buget");
        budgetTotal = addMoneyField(page);
        addLabel(page, "Cheltuieli");
        spentTotal = addMoneyField(page);
        addLabel(page, "Ramas");
        remainingTotal = addMoneyField(page);
    }

    private TextView addMoneyField(LinearLayout page) {
        TextView value = new TextView(this);
        value.setText("0");
        value.setTextSize(20);
        value.setTextColor(BORDER);
        value.setGravity(Gravity.CENTER);
        value.setBackgroundColor(0xffffffff);
        value.setPadding(dp(12), dp(12), dp(12), dp(12));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.setMargins(dp(24), dp(4), dp(24), dp(16));
        page.addView(value, params);
        return value;
    }

    private LinearLayout addCard(LinearLayout parent, int topMargin) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(10), dp(8), dp(10), dp(8));
        card.setBackgroundColor(0xfff4f0e5);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.bottomMargin = dp(8);
        params.topMargin = topMargin;
        parent.addView(card, params);
        card.setBackground(makeBorderBackground());
        return card;
    }

    private android.graphics.drawable.Drawable makeBorderBackground() {
        android.graphics.drawable.GradientDrawable drawable =
                new android.graphics.drawable.GradientDrawable();
        drawable.setColor(0xfff4f0e5);
        drawable.setStroke(dp(1), BORDER);
        return drawable;
    }

    private void addLabel(LinearLayout parent, String text) {
        TextView label = new TextView(this);
        label.setText(text);
        label.setTextColor(BORDER);
        label.setTextSize(16);
        label.setPadding(dp(2), dp(4), dp(2), dp(2));
        parent.addView(label, matchWrap());
    }

    private EditText makeInput(String value, int inputType) {
        EditText input = new EditText(this);
        input.setSingleLine(true);
        input.setText(value);
        input.setInputType(inputType);
        input.setTextSize(16);
        return input;
    }

    private Button makeButton(String text) {
        Button button = new Button(this);
        button.setText(text);
        button.setAllCaps(false);
        button.setTextColor(0xffffffff);
        button.setBackgroundTintList(android.content.res.ColorStateList.valueOf(BUTTON_COLOR));
        return button;
    }

    private void addActionButton(LinearLayout parent, String title, View.OnClickListener listener) {
        Button button = makeButton(title);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(48));
        params.setMargins(dp(24), dp(8), dp(24), dp(4));
        parent.addView(button, params);
        button.setOnClickListener(listener);
    }

    private LinearLayout.LayoutParams matchWrap() {
        return new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    private void showPage(int page) {
        currentPage = page;
        for (int i = 0; i < pages.length; i++) {
            ((View) pages[i].getParent()).setVisibility(i == page ? View.VISIBLE : View.GONE);
        }
        markChanged();
    }

    private void saveExpense() {
        String price = priceInput.getText().toString().trim();
        expenses.add(new Expense(
                productInput.getText().toString(),
                price,
                categoryInput.getSelectedItemPosition() == 1 ? CATEGORY_HOME : CATEGORY_SHOPPING));
        persistData();
        refreshDataViews();
        markChanged();
    }

    private void clearAll() {
        budget = "0";
        expenses.clear();
        persistData();
        refreshDataViews();
        markChanged();
    }

    private void refreshDataViews() {
        if (budgetTotal != null) {
            budgetTotal.setText(budget);
            int spent = calculateSpent();
            spentTotal.setText(String.valueOf(spent));
            remainingTotal.setText(formatNumber(parseNumber(budget) - spent));
            updateExpenseList(homeExpenses, CATEGORY_HOME);
            updateExpenseList(shoppingExpenses, CATEGORY_SHOPPING);
        }
    }

    private int calculateSpent() {
        int total = 0;
        for (Expense expense : expenses) {
            total += (int) parseNumber(expense.price);
        }
        return total;
    }

    private void updateExpenseList(LinearLayout list, String category) {
        if (list == null) {
            return;
        }
        list.removeAllViews();
        boolean found = false;
        for (Expense expense : expenses) {
            if (category.equals(expense.category)) {
                found = true;
                TextView row = new TextView(this);
                row.setText(expense.product + "    " + expense.price);
                row.setTextColor(BORDER);
                row.setTextSize(15);
                row.setPadding(dp(8), dp(8), dp(8), dp(8));
                list.addView(row, matchWrap());
            }
        }
        if (!found) {
            TextView empty = new TextView(this);
            empty.setText("Nicio cheltuiala");
            empty.setTextColor(0xff666666);
            empty.setPadding(dp(8), dp(8), dp(8), dp(8));
            list.addView(empty, matchWrap());
        }
    }

    private double parseNumber(String value) {
        try {
            return Double.parseDouble(value.trim());
        } catch (NumberFormatException ignored) {
            return 0;
        }
    }

    private String formatNumber(double value) {
        if (value == Math.rint(value)) {
            return String.format(Locale.US, "%.0f", value);
        }
        return String.format(Locale.US, "%s", value);
    }

    private void markChanged() {
        changed = true;
        updateStatusColor();
    }

    private void updateStatusColor() {
        statusIndicator.setBackgroundColor(changed ? 0xff0000ff : 0xff008000);
        statusIndicator.setContentDescription(changed ? "Date modificate" : "Date salvate");
    }

    private void persistData() {
        JSONObject data = new JSONObject();
        JSONArray records = new JSONArray();
        try {
            data.put("sold", budget);
            for (Expense expense : expenses) {
                JSONObject record = new JSONObject();
                record.put("produs", expense.product);
                record.put("pret", expense.price);
                record.put("categorie", expense.category);
                records.put(record);
            }
            data.put("db", records);
            getSharedPreferences("bc", MODE_PRIVATE).edit().putString("bc", data.toString()).apply();
        } catch (JSONException exception) {
            Toast.makeText(this, "Datele nu au putut fi salvate.", Toast.LENGTH_LONG).show();
        }
    }

    private void loadData() {
        String saved = getSharedPreferences("bc", MODE_PRIVATE).getString("bc", null);
        if (saved == null) {
            return;
        }
        try {
            JSONObject data = new JSONObject(saved);
            budget = data.optString("sold", "0");
            JSONArray records = data.optJSONArray("db");
            if (records == null) {
                return;
            }
            for (int i = 0; i < records.length(); i++) {
                JSONObject record = records.optJSONObject(i);
                if (record != null) {
                    expenses.add(new Expense(
                            record.optString("produs", ""),
                            record.optString("pret", ""),
                            record.optString("categorie", CATEGORY_SHOPPING)));
                }
            }
        } catch (JSONException exception) {
            budget = "0";
            expenses.clear();
            Toast.makeText(this, "Datele salvate nu pot fi citite.", Toast.LENGTH_LONG).show();
        }
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private static final class Expense {
        final String product;
        final String price;
        final String category;

        Expense(String product, String price, String category) {
            this.product = product;
            this.price = price;
            this.category = category;
        }
    }
}
