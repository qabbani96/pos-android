package com.pos.cashier.util;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;

import androidx.core.content.ContextCompat;

/**
 * Handles hardware barcode scanner input via BroadcastReceiver (Mode A).
 *
 * Supports:
 *  - Sunmi devices     : "com.sunmi.scanner.ACTION_DATA_CODE_RECEIVED"
 *  - Newland devices   : "nlscan.action.SCANNER_RESULT"
 *  - Zebra DataWedge   : "com.symbol.datawedge.api.RESULT_ACTION"
 *  - Generic (fallback): "android.intent.ACTION_DECODE_DATA"
 *
 * Mode B (keyboard emulation) is handled directly in PosActivity via the
 * barcode EditText + Enter key listener — no extra code needed here.
 *
 * Usage:
 *   BarcodeManager bm = new BarcodeManager(context, barcode -> { ... });
 *   bm.register();    // in onResume()
 *   bm.unregister();  // in onPause()
 */
public class BarcodeManager {

    public interface BarcodeListener {
        void onBarcodeScanned(String barcode);
    }

    // ── Broadcast actions per manufacturer ───────────────────────────────────
    private static final String ACTION_SUNMI   = "com.sunmi.scanner.ACTION_DATA_CODE_RECEIVED";
    private static final String ACTION_NEWLAND = "nlscan.action.SCANNER_RESULT";
    private static final String ACTION_ZEBRA   = "com.symbol.datawedge.api.RESULT_ACTION";
    private static final String ACTION_GENERIC = "android.intent.ACTION_DECODE_DATA";

    // Extra key names used by each manufacturer
    private static final String EXTRA_SUNMI   = "data";
    private static final String EXTRA_NEWLAND = "SCAN_BARCODE1";
    private static final String EXTRA_ZEBRA   = "com.symbol.datawedge.data_string";
    private static final String EXTRA_GENERIC = "barcode_string";

    private final Context         context;
    private final BarcodeListener listener;
    private final BroadcastReceiver receiver;

    public BarcodeManager(Context context, BarcodeListener listener) {
        this.context  = context;
        this.listener = listener;
        this.receiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context ctx, Intent intent) {
                String barcode = extractBarcode(intent);
                if (barcode != null && !barcode.trim().isEmpty()) {
                    listener.onBarcodeScanned(barcode.trim());
                }
            }
        };
    }

    public void register() {
        IntentFilter filter = new IntentFilter();
        filter.addAction(ACTION_SUNMI);
        filter.addAction(ACTION_NEWLAND);
        filter.addAction(ACTION_ZEBRA);
        filter.addAction(ACTION_GENERIC);

        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_EXPORTED);
    }

    public void unregister() {
        try {
            context.unregisterReceiver(receiver);
        } catch (IllegalArgumentException ignored) {
            // receiver was not registered — safe to ignore
        }
    }

    // ── Extract barcode string from any manufacturer's Intent ─────────────────

    private String extractBarcode(Intent intent) {
        if (intent == null) return null;
        String action = intent.getAction();
        if (action == null) return null;

        switch (action) {
            case ACTION_SUNMI:   return intent.getStringExtra(EXTRA_SUNMI);
            case ACTION_NEWLAND: return intent.getStringExtra(EXTRA_NEWLAND);
            case ACTION_ZEBRA:   return intent.getStringExtra(EXTRA_ZEBRA);
            case ACTION_GENERIC: return intent.getStringExtra(EXTRA_GENERIC);
            default:             return null;
        }
    }
}
