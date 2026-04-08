package com.pos.cashier.ui.pos;

import androidx.annotation.NonNull;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;

import com.pos.cashier.data.repository.SaleRepository;

public class PosViewModelFactory implements ViewModelProvider.Factory {

    private final SaleRepository saleRepo;

    public PosViewModelFactory(SaleRepository saleRepo) {
        this.saleRepo = saleRepo;
    }

    @NonNull
    @Override
    @SuppressWarnings("unchecked")
    public <T extends ViewModel> T create(@NonNull Class<T> modelClass) {
        if (modelClass.isAssignableFrom(PosViewModel.class)) {
            return (T) new PosViewModel(saleRepo);
        }
        throw new IllegalArgumentException("Unknown ViewModel: " + modelClass.getName());
    }
}
