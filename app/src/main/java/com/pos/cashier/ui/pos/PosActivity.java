package com.pos.cashier.ui.pos;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.KeyEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;

import androidx.activity.result.ActivityResultLauncher;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.journeyapps.barcodescanner.ScanContract;
import com.journeyapps.barcodescanner.ScanOptions;

import com.google.android.material.snackbar.Snackbar;
import com.pos.cashier.data.model.CartItem;
import com.pos.cashier.data.model.ItemResponse;
import com.pos.cashier.data.model.SaleResponse;
import com.pos.cashier.data.repository.SaleRepository;
import com.pos.cashier.databinding.ActivityPosBinding;
import com.pos.cashier.network.ApiClient;
import com.pos.cashier.ui.receipt.ReceiptActivity;
import com.pos.cashier.util.BarcodeManager;
import com.pos.cashier.util.TokenManager;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class PosActivity extends AppCompatActivity {

    private ActivityPosBinding binding;
    private PosViewModel       viewModel;
    private CartAdapter        cartAdapter;
    private BarcodeManager     barcodeManager;
    private TokenManager       tokenManager;

    // Hides the "last scanned" bar after 4 s if no further scan happens
    private final Handler        scanBarHandler  = new Handler(Looper.getMainLooper());
    private final Runnable       hideScanBar     = () -> binding.cardLastScanned.setVisibility(View.GONE);

    /**
     * Camera-based barcode scanner launcher (ZXing).
     * Registered in onCreate — reuses the same onBarcodeScan logic as the hardware scanner.
     * Must be declared as a field and registered before super.onCreate() completes.
     */
    private final ActivityResultLauncher<ScanOptions> cameraScanner =
            registerForActivityResult(new ScanContract(), result -> {
                if (result.getContents() != null) {
                    // Feed the camera-scanned barcode into the same ViewModel path
                    viewModel.onBarcodeScan(result.getContents());
                }
            });

    // ── Lifecycle ─────────────────────────────────────────────────────────────

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding      = ActivityPosBinding.inflate(getLayoutInflater());
        tokenManager = new TokenManager(this);
        setContentView(binding.getRoot());

        // Build ViewModel
        SaleRepository saleRepo = new SaleRepository(ApiClient.create(tokenManager));
        viewModel = new ViewModelProvider(this, new PosViewModelFactory(saleRepo))
                .get(PosViewModel.class);

        // Build BarcodeManager (Mode A — hardware broadcast)
        barcodeManager = new BarcodeManager(this, barcode -> viewModel.onBarcodeScan(barcode));

        setupToolbar();
        setupRecyclerView();
        setupBarcodeInput();
        setupButtons();
        observeViewModel();
    }

    @Override
    protected void onResume() {
        super.onResume();
        barcodeManager.register();
    }

    @Override
    protected void onPause() {
        super.onPause();
        barcodeManager.unregister();
    }

    // ── Setup ─────────────────────────────────────────────────────────────────

    private void setupToolbar() {
        setSupportActionBar(binding.toolbar);
        String name = tokenManager.getUsername();
        binding.tvCashierName.setText(name != null ? name : "Cashier");

        binding.btnLogout.setOnClickListener(v -> {
            tokenManager.clear();
            finish();
        });
    }

    private void setupRecyclerView() {
        cartAdapter = new CartAdapter(new CartAdapter.CartItemListener() {
            @Override public void onIncrement(long itemId) { viewModel.incrementQuantity(itemId); }
            @Override public void onDecrement(long itemId) { viewModel.decrementQuantity(itemId); }
            @Override public void onRemove(long itemId)    { viewModel.removeFromCart(itemId); }
        });
        binding.rvCart.setLayoutManager(new LinearLayoutManager(this));
        binding.rvCart.setAdapter(cartAdapter);
    }

    /**
     * Mode B fallback: scanner emulates keyboard — barcode arrives in etBarcode,
     * scanner sends Enter key after the code string.
     *
     * The camera icon (end icon) inside the field launches ZXing for devices
     * without a hardware scanner, or when the cashier prefers camera scanning.
     */
    private void setupBarcodeInput() {
        // Keyboard / hardware-emulated input
        binding.etBarcode.setOnEditorActionListener((v, actionId, event) -> {
            boolean isDone  = actionId == EditorInfo.IME_ACTION_DONE;
            boolean isEnter = event != null
                    && event.getKeyCode() == KeyEvent.KEYCODE_ENTER
                    && event.getAction()  == KeyEvent.ACTION_DOWN;

            if (isDone || isEnter) {
                submitManualBarcode();
                return true;
            }
            return false;
        });

        // Manual search button (right of the field)
        binding.btnManualSearch.setOnClickListener(v -> submitManualBarcode());

        // Camera scan icon (end icon inside the TextInputLayout)
        binding.tilBarcode.setEndIconOnClickListener(v -> launchCameraScanner());
    }

    /** Opens the ZXing camera scanner. The result is delivered to {@code cameraScanner}. */
    private void launchCameraScanner() {
        ScanOptions options = new ScanOptions()
                .setDesiredBarcodeFormats(ScanOptions.ALL_CODE_TYPES)
                .setPrompt("Point at a barcode to scan")
                .setCameraId(0)                   // rear camera
                .setBeepEnabled(true)
                .setBarcodeImageEnabled(false)
                .setOrientationLocked(false);     // let user rotate freely
        cameraScanner.launch(options);
    }

    private void submitManualBarcode() {
        String code = binding.etBarcode.getText() != null
                ? binding.etBarcode.getText().toString().trim() : "";
        if (!code.isEmpty()) {
            viewModel.onBarcodeScan(code);
            binding.etBarcode.setText("");
        }
    }

    private void setupButtons() {
        binding.btnCheckout.setOnClickListener(v -> viewModel.checkout());
        binding.btnClear.setOnClickListener(v -> {
            viewModel.clearCart();
            hideLastScanned();
        });
    }

    // ── Observers ─────────────────────────────────────────────────────────────

    private void observeViewModel() {

        viewModel.getCart().observe(this, items -> {
            // ListAdapter expects a NEW list instance for DiffUtil to work correctly
            cartAdapter.submitList(new ArrayList<>(items));
            boolean empty = items == null || items.isEmpty();
            binding.tvEmptyCart.setVisibility(empty ? View.VISIBLE : View.GONE);
            binding.rvCart.setVisibility(empty ? View.GONE : View.VISIBLE);
            binding.btnCheckout.setEnabled(!empty);
            binding.btnClear.setEnabled(!empty);
        });

        viewModel.getTotal().observe(this, total ->
                binding.tvTotal.setText(formatPrice(total != null ? total : 0.0)));

        viewModel.getScanState().observe(this, state -> {
            if (state instanceof ScanState.Idle) {
                setScanLoading(false);
            } else if (state instanceof ScanState.Loading) {
                setScanLoading(true);
            } else if (state instanceof ScanState.Found) {
                setScanLoading(false);
                showLastScanned(((ScanState.Found) state).item);
                viewModel.resetScanState();
            } else if (state instanceof ScanState.Error) {
                setScanLoading(false);
                hideLastScanned();
                showSnack(((ScanState.Error) state).message);
                viewModel.resetScanState();
            }
        });

        viewModel.getCheckoutState().observe(this, state -> {
            if (state instanceof CheckoutState.Idle) {
                setCheckoutLoading(false);
            } else if (state instanceof CheckoutState.Loading) {
                setCheckoutLoading(true);
            } else if (state instanceof CheckoutState.Success) {
                setCheckoutLoading(false);
                SaleResponse sale = ((CheckoutState.Success) state).sale;
                openReceipt(sale.getId(), sale.getTotal(), sale.getReference());
                viewModel.resetCheckoutState();
            } else if (state instanceof CheckoutState.Error) {
                setCheckoutLoading(false);
                showSnack(((CheckoutState.Error) state).message);
                viewModel.resetCheckoutState();
            }
        });
    }

    // ── Navigation ────────────────────────────────────────────────────────────

    private void openReceipt(long saleId, double total, String reference) {
        Intent intent = new Intent(this, ReceiptActivity.class);
        intent.putExtra(ReceiptActivity.EXTRA_SALE_ID,   saleId);
        intent.putExtra(ReceiptActivity.EXTRA_TOTAL,     total);
        intent.putExtra(ReceiptActivity.EXTRA_REFERENCE, reference);
        startActivity(intent);
    }

    // ── Utility ───────────────────────────────────────────────────────────────

    private void setScanLoading(boolean loading) {
        binding.progressScan.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.btnManualSearch.setEnabled(!loading);
        // Also disable the camera icon while waiting for the API response
        binding.tilBarcode.setEndIconActivated(!loading);
    }

    private void setCheckoutLoading(boolean loading) {
        binding.progressCheckout.setVisibility(loading ? View.VISIBLE : View.GONE);
        List<CartItem> cart = viewModel.getCart().getValue();
        binding.btnCheckout.setEnabled(!loading && cart != null && !cart.isEmpty());
    }

    private void showSnack(String msg) {
        Snackbar.make(binding.getRoot(), msg, Snackbar.LENGTH_SHORT).show();
    }

    /**
     * Shows the last-scanned info bar with item name, category path, and price.
     * Auto-hides after 4 seconds unless the cashier scans another item first.
     */
    private void showLastScanned(ItemResponse item) {
        // Cancel any pending auto-hide from a previous scan
        scanBarHandler.removeCallbacks(hideScanBar);

        binding.tvLastScannedName.setText(item.getName());
        binding.tvLastScannedPrice.setText(formatPrice(item.getPrice()));

        String path = item.getCategoryPath();
        if (path != null && !path.isEmpty()) {
            binding.tvLastScannedPath.setText(path);
            binding.tvLastScannedPath.setVisibility(View.VISIBLE);
        } else {
            binding.tvLastScannedPath.setVisibility(View.GONE);
        }

        binding.cardLastScanned.setVisibility(View.VISIBLE);

        // Auto-hide after 4 s
        scanBarHandler.postDelayed(hideScanBar, 4_000);
    }

    private void hideLastScanned() {
        scanBarHandler.removeCallbacks(hideScanBar);
        binding.cardLastScanned.setVisibility(View.GONE);
    }

    private String formatPrice(double value) {
        return NumberFormat.getCurrencyInstance(Locale.getDefault()).format(value);
    }
}
