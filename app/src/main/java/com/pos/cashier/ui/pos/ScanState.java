package com.pos.cashier.ui.pos;

import com.pos.cashier.data.model.ItemResponse;

public abstract class ScanState {

    private ScanState() {}

    public static final class Idle    extends ScanState {}
    public static final class Loading extends ScanState {}

    public static final class Found extends ScanState {
        public final ItemResponse item;
        public Found(ItemResponse item) { this.item = item; }
    }

    public static final class Error extends ScanState {
        public final String message;
        public Error(String message) { this.message = message; }
    }

    public static ScanState idle()               { return new Idle(); }
    public static ScanState loading()            { return new Loading(); }
    public static ScanState found(ItemResponse i){ return new Found(i); }
    public static ScanState error(String msg)    { return new Error(msg); }
}
