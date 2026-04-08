package com.pos.cashier.ui.pos;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import android.view.View;

import com.pos.cashier.data.model.CartItem;
import com.pos.cashier.databinding.ItemCartBinding;

import java.text.NumberFormat;
import java.util.Locale;

public class CartAdapter extends ListAdapter<CartItem, CartAdapter.CartViewHolder> {

    public interface CartItemListener {
        void onIncrement(long itemId);
        void onDecrement(long itemId);
        void onRemove(long itemId);
    }

    private final CartItemListener listener;

    public CartAdapter(CartItemListener listener) {
        super(DIFF_CALLBACK);
        this.listener = listener;
    }

    @NonNull
    @Override
    public CartViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemCartBinding binding = ItemCartBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new CartViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull CartViewHolder holder, int position) {
        holder.bind(getItem(position));
    }

    // ── ViewHolder ────────────────────────────────────────────────────────────

    class CartViewHolder extends RecyclerView.ViewHolder {
        private final ItemCartBinding b;

        CartViewHolder(ItemCartBinding binding) {
            super(binding.getRoot());
            this.b = binding;
        }

        void bind(CartItem item) {
            b.tvItemName.setText(item.getName());

            // Show category path (e.g. "Apple › Phones › iPhone 15 Pro") or hide the row
            String path = item.getCategoryPath();
            if (path != null && !path.isEmpty()) {
                b.tvCategoryPath.setText(path);
                b.tvCategoryPath.setVisibility(View.VISIBLE);
            } else {
                b.tvCategoryPath.setVisibility(View.GONE);
            }

            b.tvUnitPrice.setText(formatPrice(item.getPrice()));
            b.tvQuantity.setText(String.valueOf(item.getQuantity()));
            b.tvSubtotal.setText(formatPrice(item.getSubtotal()));

            b.btnIncrease.setOnClickListener(v -> listener.onIncrement(item.getItemId()));
            b.btnDecrease.setOnClickListener(v -> listener.onDecrement(item.getItemId()));
            b.btnRemove.setOnClickListener(  v -> listener.onRemove(item.getItemId()));
        }

        private String formatPrice(double value) {
            return NumberFormat.getCurrencyInstance(Locale.getDefault()).format(value);
        }
    }

    // ── DiffUtil ──────────────────────────────────────────────────────────────

    private static final DiffUtil.ItemCallback<CartItem> DIFF_CALLBACK =
            new DiffUtil.ItemCallback<CartItem>() {

                @Override
                public boolean areItemsTheSame(@NonNull CartItem old, @NonNull CartItem n) {
                    return old.getItemId() == n.getItemId();
                }

                @Override
                public boolean areContentsTheSame(@NonNull CartItem old, @NonNull CartItem n) {
                    return old.getQuantity() == n.getQuantity()
                            && old.getPrice()    == n.getPrice();
                }
            };
}
