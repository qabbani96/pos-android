# CLAUDE.md — pos-android

This file provides guidance when working with the native Java Android POS cashier app.

## Commands

```bash
# Debug build (installs on connected device / emulator)
./gradlew assembleDebug
./gradlew installDebug

# Release build
./gradlew assembleRelease

# Run unit tests
./gradlew test

# Clean build
./gradlew clean assembleDebug

# Check for dependency updates
./gradlew dependencyUpdates
```

**Before building for a real device:** update `BASE_URL` in `app/build.gradle.kts`:
```kotlin
buildConfigField("String", "BASE_URL", "\"http://YOUR_SERVER_IP:8080/\"")
```

---

## Tech Stack

- **Pure Java** — no Kotlin, no `-ktx` libraries, no coroutines
- **Min SDK 26** (Android 8.0) — covers all modern POS devices
- **Retrofit2 + OkHttp3** — network layer (`Call<T>`, not `suspend`)
- **Gson** — JSON serialisation
- **ViewModel + LiveData** — UI state (Java API, not Flow)
- **ExecutorService + Handler(Looper.getMainLooper())** — background threading
- **EncryptedSharedPreferences** — JWT token storage (AES256_GCM)
- **ZXing Android Embedded** (`zxing-android-embedded:4.3.0`) — camera barcode scanning
- **View Binding** — all layout access via `ActivityXxxBinding`
- **Material Components** — UI widgets

---

## Project Structure

```
app/src/main/
├── java/com/pos/cashier/
│   ├── data/
│   │   ├── model/
│   │   │   ├── ApiResponse.java       # Generic wrapper { success, message, data }
│   │   │   ├── CartItem.java          # itemId, name, categoryPath, price, quantity, maxStock
│   │   │   ├── ItemResponse.java      # Deserialised item from backend (includes categoryPath)
│   │   │   ├── LoginRequest/Response.java
│   │   │   ├── SaleRequest/Response.java
│   │   │   └── SaleItemRequest/Response.java
│   │   └── repository/
│   │       ├── AuthRepository.java    # login() — Call.execute() on background thread
│   │       ├── SaleRepository.java    # getItemByBarcode(), submitSale()
│   │       └── Result.java            # abstract Success<T> / Error<T>
│   ├── network/
│   │   ├── ApiClient.java             # Retrofit builder + JWT interceptor
│   │   └── ApiService.java            # Retrofit interface definitions
│   ├── ui/
│   │   ├── login/
│   │   │   ├── LoginActivity.java
│   │   │   ├── LoginViewModel.java
│   │   │   ├── LoginViewModelFactory.java
│   │   │   └── LoginState.java        # Idle / Loading / Success / Error
│   │   ├── pos/
│   │   │   ├── PosActivity.java       # Main cashier screen
│   │   │   ├── PosViewModel.java      # Cart logic, scan handling, checkout
│   │   │   ├── PosViewModelFactory.java
│   │   │   ├── CartAdapter.java       # RecyclerView adapter with DiffUtil
│   │   │   ├── ScanState.java         # Idle / Loading / Found / Error
│   │   │   └── CheckoutState.java     # Idle / Loading / Success / Error
│   │   └── receipt/
│   │       └── ReceiptActivity.java   # Shows receipt, triggers printing
│   └── util/
│       ├── BarcodeManager.java        # Hardware scanner broadcast receiver
│       ├── PrinterHelper.java         # Sunmi SDK (reflection) + ESC/POS USB fallback
│       └── TokenManager.java          # EncryptedSharedPreferences JWT storage
└── res/
    ├── layout/
    │   ├── activity_login.xml
    │   ├── activity_pos.xml           # Main POS screen
    │   ├── activity_receipt.xml
    │   └── item_cart.xml              # Cart row (name, categoryPath, price, qty controls)
    └── drawable/
        ├── ic_placeholder.xml
        └── ic_scan_camera.xml         # Barcode scan icon (end icon in search field)
```

---

## Key Architecture Decisions

### Threading
Never do network or disk I/O on the main thread. Pattern used throughout:
```java
executor.execute(() -> {
    Result<?> result = repository.someCall(); // runs on background thread
    mainHandler.post(() -> {
        // update LiveData / UI on main thread
        _liveData.setValue(result);
    });
});
```

### State classes
State is represented by abstract classes with `static final` inner classes (Java equivalent of Kotlin sealed classes):
```java
// Example: ScanState
public abstract class ScanState {
    public static final class Idle    extends ScanState { }
    public static final class Loading extends ScanState { }
    public static final class Found   extends ScanState { public final ItemResponse item; ... }
    public static final class Error   extends ScanState { public final String message; ... }
}
```

### Result type
```java
public abstract class Result<T> {
    public static final class Success<T> extends Result<T> { public final T data; ... }
    public static final class Error<T>   extends Result<T> { public final String message; ... }
}
```

---

## Barcode Scanning — 3 Modes

| Mode | Trigger | Implementation |
|------|---------|----------------|
| A — Hardware scanner | Physical scan button on POS device | `BarcodeManager.java` — `BroadcastReceiver` supporting Sunmi, Newland, Zebra DataWedge, generic |
| B — Keyboard emulation | Hardware scanner emulates keyboard; Enter key terminates | `etBarcode` `OnEditorActionListener` + `btnManualSearch` |
| C — Camera button | Tap scan icon inside search field | `ActivityResultLauncher<ScanOptions>` (ZXing) registered in `PosActivity` |

All 3 modes feed into the same entry point:
```java
viewModel.onBarcodeScan(barcodeString);
```

`BarcodeManager` registers/unregisters in `onResume()` / `onPause()` to avoid leaking the receiver.

---

## Cart — DiffUtil Rules

**Critical:** `CartAdapter` uses `DiffUtil`. For `DiffUtil.areContentsTheSame()` to detect quantity changes, you **must** produce a new `CartItem` object on every mutation — never mutate in place.

`CartItem` has a copy constructor specifically for this:
```java
// CartItem.java
public CartItem(CartItem source, int newQuantity) {
    this.itemId       = source.itemId;
    this.name         = source.name;
    this.categoryPath = source.categoryPath;
    this.price        = source.price;
    this.maxStock     = source.maxStock;
    this.quantity     = newQuantity;
}
```

All mutation sites in `PosViewModel` use it:
```java
// ✅ Correct — creates new object, DiffUtil sees the change
current.set(i, new CartItem(c, c.getQuantity() + 1));

// ❌ Wrong — mutates existing object, DiffUtil sees no change
c.increment();
```

---

## Category Hierarchy in Android

`ItemResponse` includes `categoryPath` — a pre-built breadcrumb string from the backend (e.g. `"Apple › Phones › iPhone 15"`). The app does not build this path itself.

It is shown:
- In **`item_cart.xml`** as `tvCategoryPath` (hidden when null/empty via `View.GONE`)
- In the **last-scanned info bar** (`tvLastScannedPath`) in `activity_pos.xml`

---

## Printing

`PrinterHelper.printReceipt()` tries two strategies in order:

1. **Sunmi inner printer** — via Java reflection (`Class.forName("com.sunmi.peripheral.printer.InnerPrinterManager")`). No SDK AAR needed; if the class doesn't exist the `ClassNotFoundException` is caught and it falls through.
2. **ESC/POS over USB** — raw bytes sent to the first USB device with interface class 7 (printer). USB permission must already be granted.

**⚠️ Important:** `printReceipt()` is I/O-bound. Call it from a background thread in `ReceiptActivity` to avoid ANR:
```java
new Thread(() -> {
    boolean success = PrinterHelper.printReceipt(this, storeName, cashier, dateStr, ref, total);
    runOnUiThread(() -> {
        // update UI
    });
}).start();
```

Receipt format: store name (double size, centred) → divider → date / cashier / reference → divider → TOTAL (bold, double height) → "Thank you!" → full cut (`GS V 42 00`).

---

## Known Gotchas

- **`BuildConfig.BASE_URL`** requires `buildConfig = true` in `build.gradle.kts` (needed since AGP 8+). If it doesn't resolve, run `./gradlew clean assembleDebug`.
- **Kotlin plugin must NOT be present** — removing it was required to get `BuildConfig` to generate under the correct `applicationId` package. Never re-add `id("org.jetbrains.kotlin.android")` or any `-ktx` dependency.
- **USB printer permission** — `UsbManager.hasPermission(device)` must return `true` before `PrinterHelper` can open the device. Request permission via `UsbManager.requestPermission()` with a `PendingIntent` if needed.
- **ZXing camera permission** — `android.permission.CAMERA` is declared in the manifest. ZXing's `ScanActivity` handles the runtime permission dialog automatically on first launch.
- **Receipt screen `printReceipt()` runs on main thread** — this works but will ANR on slow USB printers. Move to a background thread for production robustness (see Printing section above).
