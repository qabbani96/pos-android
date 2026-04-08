package com.pos.cashier.ui.receipt;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.snackbar.Snackbar;
import com.pos.cashier.databinding.ActivityReceiptBinding;
import com.pos.cashier.ui.pos.PosActivity;
import com.pos.cashier.util.PrinterHelper;
import com.pos.cashier.util.TokenManager;

import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class ReceiptActivity extends AppCompatActivity {

    public static final String EXTRA_SALE_ID   = "extra_sale_id";
    public static final String EXTRA_TOTAL     = "extra_total";
    public static final String EXTRA_REFERENCE = "extra_reference";

    private ActivityReceiptBinding binding;

    private long   saleId;
    private double total;
    private String reference;

    // ── Lifecycle ─────────────────────────────────────────────────────────────

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityReceiptBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        saleId    = getIntent().getLongExtra(EXTRA_SALE_ID, 0L);
        total     = getIntent().getDoubleExtra(EXTRA_TOTAL, 0.0);
        reference = getIntent().getStringExtra(EXTRA_REFERENCE);
        if (reference == null) reference = "";

        displayReceipt();
        setupButtons();
    }

    // ── Display ───────────────────────────────────────────────────────────────

    private void displayReceipt() {
        String cashier = new TokenManager(this).getUsername();
        if (cashier == null) cashier = "Cashier";

        String dateStr = new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
                .format(new Date());

        binding.tvStoreName.setText("POS Store");
        binding.tvCashier.setText("Cashier: " + cashier);
        binding.tvDateTime.setText(dateStr);
        binding.tvReference.setText("Ref: " + reference);
        binding.tvTotal.setText(formatPrice(total));
        binding.tvSaleId.setText("Sale #" + saleId);
    }

    private void setupButtons() {
        binding.btnPrint.setOnClickListener(v -> printReceipt());

        binding.btnNewSale.setOnClickListener(v -> {
            startActivity(new Intent(this, PosActivity.class)
                    .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP));
            finish();
        });
    }

    // ── Printing ──────────────────────────────────────────────────────────────

    private void printReceipt() {
        binding.progressPrint.setVisibility(View.VISIBLE);
        binding.btnPrint.setEnabled(false);

        String cashier = new TokenManager(this).getUsername();
        if (cashier == null) cashier = "Cashier";
        String dateStr = new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
                .format(new Date());

        boolean success = PrinterHelper.printReceipt(
                this,
                "Harmonex POS",
                cashier,
                dateStr,
                reference,
                total
        );

        binding.progressPrint.setVisibility(View.GONE);
        binding.btnPrint.setEnabled(true);

        Snackbar.make(binding.getRoot(),
                success ? "Receipt printed" : "Printer not available",
                Snackbar.LENGTH_SHORT).show();
    }

    // ── Utility ───────────────────────────────────────────────────────────────

    private String formatPrice(double value) {
        return NumberFormat.getCurrencyInstance(Locale.getDefault()).format(value);
    }
}
