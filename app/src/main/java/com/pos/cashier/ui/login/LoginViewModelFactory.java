package com.pos.cashier.ui.login;

import androidx.annotation.NonNull;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;

import com.pos.cashier.data.repository.AuthRepository;

public class LoginViewModelFactory implements ViewModelProvider.Factory {

    private final AuthRepository authRepo;

    public LoginViewModelFactory(AuthRepository authRepo) {
        this.authRepo = authRepo;
    }

    @NonNull
    @Override
    @SuppressWarnings("unchecked")
    public <T extends ViewModel> T create(@NonNull Class<T> modelClass) {
        if (modelClass.isAssignableFrom(LoginViewModel.class)) {
            return (T) new LoginViewModel(authRepo);
        }
        throw new IllegalArgumentException("Unknown ViewModel: " + modelClass.getName());
    }
}
