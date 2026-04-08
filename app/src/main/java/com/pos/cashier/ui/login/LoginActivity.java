package com.pos.cashier.ui.login;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.snackbar.Snackbar;
import com.pos.cashier.data.repository.AuthRepository;
import com.pos.cashier.databinding.ActivityLoginBinding;
import com.pos.cashier.network.ApiClient;
import com.pos.cashier.ui.pos.PosActivity;
import com.pos.cashier.util.TokenManager;

public class LoginActivity extends AppCompatActivity {

    private ActivityLoginBinding binding;
    private TokenManager         tokenManager;
    private LoginViewModel       viewModel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding      = ActivityLoginBinding.inflate(getLayoutInflater());
        tokenManager = new TokenManager(this);
        setContentView(binding.getRoot());

        // Already logged in — skip straight to POS screen
        if (tokenManager.isLoggedIn()) {
            goToPos();
            return;
        }

        // Build ViewModel manually (no Hilt/Dagger)
        AuthRepository authRepo = new AuthRepository(ApiClient.create(tokenManager), tokenManager);
        viewModel = new ViewModelProvider(this,
                new LoginViewModelFactory(authRepo))
                .get(LoginViewModel.class);

        binding.btnLogin.setOnClickListener(v -> {
            String username = binding.etUsername.getText() != null
                    ? binding.etUsername.getText().toString() : "";
            String password = binding.etPassword.getText() != null
                    ? binding.etPassword.getText().toString() : "";
            viewModel.login(username, password);
        });

        viewModel.getState().observe(this, state -> {
            if (state instanceof LoginState.Idle) {
                setLoading(false);
            } else if (state instanceof LoginState.Loading) {
                setLoading(true);
            } else if (state instanceof LoginState.Success) {
                goToPos();
            } else if (state instanceof LoginState.Error) {
                setLoading(false);
                String msg = ((LoginState.Error) state).message;
                Snackbar.make(binding.getRoot(), msg, Snackbar.LENGTH_LONG).show();
            }
        });
    }

    private void setLoading(boolean loading) {
        binding.progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.btnLogin.setEnabled(!loading);
    }

    private void goToPos() {
        startActivity(new Intent(this, PosActivity.class));
        finish();
    }
}
