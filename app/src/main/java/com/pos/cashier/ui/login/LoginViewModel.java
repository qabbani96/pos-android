package com.pos.cashier.ui.login;

import android.os.Handler;
import android.os.Looper;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.pos.cashier.data.repository.AuthRepository;
import com.pos.cashier.data.repository.Result;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class LoginViewModel extends ViewModel {

    private final AuthRepository           authRepo;
    private final MutableLiveData<LoginState> _state = new MutableLiveData<>(LoginState.idle());

    // Background thread for network calls; main-thread handler to post results back
    private final ExecutorService executor    = Executors.newSingleThreadExecutor();
    private final Handler         mainHandler = new Handler(Looper.getMainLooper());

    public LoginViewModel(AuthRepository authRepo) {
        this.authRepo = authRepo;
    }

    public LiveData<LoginState> getState() { return _state; }

    public void login(String username, String password) {
        if (username == null || username.trim().isEmpty()
                || password == null || password.trim().isEmpty()) {
            _state.setValue(LoginState.error("Username and password are required"));
            return;
        }

        _state.setValue(LoginState.loading());

        executor.execute(() -> {
            Result<?> result = authRepo.login(username.trim(), password);

            mainHandler.post(() -> {
                if (result instanceof Result.Success) {
                    _state.setValue(LoginState.success());
                } else {
                    String msg = ((Result.Error<?>) result).message;
                    _state.setValue(LoginState.error(msg));
                }
            });
        });
    }

    @Override
    protected void onCleared() {
        super.onCleared();
        executor.shutdownNow();
    }
}
