package com.pos.cashier.ui.pos;

import android.os.Handler;
import android.os.Looper;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.pos.cashier.data.model.CartItem;
import com.pos.cashier.data.model.ItemResponse;
import com.pos.cashier.data.model.SaleItemRequest;
import com.pos.cashier.data.model.SaleRequest;
import com.pos.cashier.data.repository.Result;
import com.pos.cashier.data.repository.SaleRepository;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class PosViewModel extends ViewModel {

    private final SaleRepository saleRepo;

    private final MutableLiveData<List<CartItem>>  _cart     = new MutableLiveData<>(new ArrayList<>());
    private final MutableLiveData<Double>          _total    = new MutableLiveData<>(0.0);
    private final MutableLiveData<ScanState>       _scan     = new MutableLiveData<>(ScanState.idle());
    private final MutableLiveData<CheckoutState>   _checkout = new MutableLiveData<>(CheckoutState.idle());

    private final ExecutorService executor    = Executors.newSingleThreadExecutor();
    private final Handler         mainHandler = new Handler(Looper.getMainLooper());

    public PosViewModel(SaleRepository saleRepo) {
        this.saleRepo = saleRepo;
    }

    // ── Exposed LiveData ──────────────────────────────────────────────────────

    public LiveData<List<CartItem>> getCart()          { return _cart; }
    public LiveData<Double>         getTotal()         { return _total; }
    public LiveData<ScanState>      getScanState()     { return _scan; }
    public LiveData<CheckoutState>  getCheckoutState() { return _checkout; }

    // ── Barcode scan ──────────────────────────────────────────────────────────

    public void onBarcodeScan(String barcode) {
        if (barcode == null || barcode.trim().isEmpty()) return;
        _scan.setValue(ScanState.loading());

        executor.execute(() -> {
            Result<?> result = saleRepo.getItemByBarcode(barcode.trim());
            mainHandler.post(() -> {
                if (result instanceof Result.Success) {
                    ItemResponse item = (ItemResponse) ((Result.Success<?>) result).data;
                    addToCart(item);
                    _scan.setValue(ScanState.found(item));
                } else {
                    _scan.setValue(ScanState.error(((Result.Error<?>) result).message));
                }
            });
        });
    }

    public void resetScanState() { _scan.setValue(ScanState.idle()); }

    // ── Cart operations ───────────────────────────────────────────────────────

    private void addToCart(ItemResponse item) {
        List<CartItem> current = getMutableCart();
        for (int i = 0; i < current.size(); i++) {
            CartItem c = current.get(i);
            if (c.getItemId() == item.getId()) {
                // Replace with a NEW instance so DiffUtil detects the change
                current.set(i, new CartItem(c, c.getQuantity() + 1));
                postCart(current);
                return;
            }
        }
        current.add(new CartItem(item.getId(), item.getName(), item.getCategoryPath(), item.getPrice(), item.getStock()));
        postCart(current);
    }

    public void incrementQuantity(long itemId) {
        List<CartItem> current = getMutableCart();
        for (int i = 0; i < current.size(); i++) {
            CartItem c = current.get(i);
            if (c.getItemId() == itemId) {
                current.set(i, new CartItem(c, c.getQuantity() + 1));
                break;
            }
        }
        postCart(current);
    }

    public void decrementQuantity(long itemId) {
        List<CartItem> current = getMutableCart();
        for (int i = 0; i < current.size(); i++) {
            CartItem c = current.get(i);
            if (c.getItemId() == itemId) {
                if (c.getQuantity() <= 1) {
                    current.remove(i);
                } else {
                    current.set(i, new CartItem(c, c.getQuantity() - 1));
                }
                break;
            }
        }
        postCart(current);
    }

    public void removeFromCart(long itemId) {
        List<CartItem> current = getMutableCart();
        current.removeIf(c -> c.getItemId() == itemId);
        postCart(current);
    }

    public void clearCart() {
        _cart.setValue(new ArrayList<>());
        _total.setValue(0.0);
    }

    // ── Checkout ──────────────────────────────────────────────────────────────

    public void checkout() {
        List<CartItem> items = _cart.getValue();
        if (items == null || items.isEmpty()) {
            _checkout.setValue(CheckoutState.error("Cart is empty"));
            return;
        }
        _checkout.setValue(CheckoutState.loading());

        List<SaleItemRequest> lineItems = new ArrayList<>();
        for (CartItem c : items) {
            lineItems.add(new SaleItemRequest(c.getItemId(), c.getQuantity()));
        }
        SaleRequest request = new SaleRequest(lineItems, null);

        executor.execute(() -> {
            Result<?> result = saleRepo.processSale(request);
            mainHandler.post(() -> {
                if (result instanceof Result.Success) {
                    com.pos.cashier.data.model.SaleResponse sale =
                            (com.pos.cashier.data.model.SaleResponse) ((Result.Success<?>) result).data;
                    _checkout.setValue(CheckoutState.success(sale));
                    clearCart();
                } else {
                    _checkout.setValue(CheckoutState.error(((Result.Error<?>) result).message));
                }
            });
        });
    }

    public void resetCheckoutState() { _checkout.setValue(CheckoutState.idle()); }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private List<CartItem> getMutableCart() {
        List<CartItem> current = _cart.getValue();
        return current != null ? new ArrayList<>(current) : new ArrayList<>();
    }

    private void postCart(List<CartItem> items) {
        _cart.setValue(Collections.unmodifiableList(items));
        double total = 0;
        for (CartItem c : items) total += c.getSubtotal();
        _total.setValue(total);
    }

    @Override
    protected void onCleared() {
        super.onCleared();
        executor.shutdownNow();
    }
}
