package com.pos.cashier.ui.pos;

import com.pos.cashier.data.model.SaleResponse;

public abstract class CheckoutState {

    private CheckoutState() {}

    public static final class Idle    extends CheckoutState {}
    public static final class Loading extends CheckoutState {}

    public static final class Success extends CheckoutState {
        public final SaleResponse sale;
        public Success(SaleResponse sale) { this.sale = sale; }
    }

    public static final class Error extends CheckoutState {
        public final String message;
        public Error(String message) { this.message = message; }
    }

    public static CheckoutState idle()               { return new Idle(); }
    public static CheckoutState loading()            { return new Loading(); }
    public static CheckoutState success(SaleResponse s){ return new Success(s); }
    public static CheckoutState error(String msg)    { return new Error(msg); }
}
