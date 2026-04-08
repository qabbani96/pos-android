package com.pos.cashier.util;

import android.content.Context;
import android.hardware.usb.UsbConstants;
import android.hardware.usb.UsbDevice;
import android.hardware.usb.UsbDeviceConnection;
import android.hardware.usb.UsbEndpoint;
import android.hardware.usb.UsbInterface;
import android.hardware.usb.UsbManager;
import android.util.Log;

import java.io.ByteArrayOutputStream;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.text.NumberFormat;
import java.util.Locale;
import java.util.Map;

/**
 * ESC/POS receipt printing helper.
 *
 * Strategy:
 *  1. Try Sunmi inner printer SDK via reflection (no hard SDK dependency — app compiles anywhere)
 *  2. Fall back to raw ESC/POS bytes over USB
 *  3. Return false if no printer available — caller shows a snackbar
 */
public class PrinterHelper {

    private static final String TAG = "PrinterHelper";

    private PrinterHelper() {}

    // ── Public API ────────────────────────────────────────────────────────────

    public static boolean printReceipt(
            Context context,
            String  storeName,
            String  cashier,
            String  dateTime,
            String  reference,
            double  total) {

        return tryPrintSunmi(storeName, cashier, dateTime, reference, total)
            || tryPrintEscPos(context, storeName, cashier, dateTime, reference, total);
    }

    // ── Sunmi inner printer (reflection — no SDK dependency) ──────────────────

    private static boolean tryPrintSunmi(
            String storeName, String cashier,
            String dateTime,  String reference, double total) {
        try {
            Class<?> managerClass = Class.forName("com.sunmi.peripheral.printer.InnerPrinterManager");
            Object manager = managerClass.getMethod("getInstance").invoke(null);
            if (manager == null) return false;

            Boolean hasPrinter = (Boolean) managerClass.getMethod("hasPrinter").invoke(manager);
            if (Boolean.FALSE.equals(hasPrinter)) return false;

            Object ps = managerClass.getMethod("getInnerPrinterService").invoke(manager);
            if (ps == null) return false;

            Class<?> psClass = ps.getClass();

            call(ps, psClass, "printerInit",    (Object) null);
            call(ps, psClass, "setAlignment",   1, null);          // center
            call(ps, psClass, "setFontSize",    30f, null);
            call(ps, psClass, "printText",      storeName + "\n", null);

            call(ps, psClass, "setFontSize",    22f, null);
            call(ps, psClass, "printText",      "─────────────────────\n", null);
            call(ps, psClass, "printText",      dateTime + "\n", null);
            call(ps, psClass, "printText",      "Cashier: " + cashier + "\n", null);
            call(ps, psClass, "printText",      "Ref: " + reference + "\n", null);
            call(ps, psClass, "printText",      "─────────────────────\n", null);

            call(ps, psClass, "setFontSize",    28f, null);
            call(ps, psClass, "printText",      "TOTAL: " + formatPrice(total) + "\n", null);

            call(ps, psClass, "setFontSize",    22f, null);
            call(ps, psClass, "printText",      "─────────────────────\n", null);
            call(ps, psClass, "printText",      "Thank you!\n\n\n", null);
            call(ps, psClass, "lineWrap",       3, null);
            call(ps, psClass, "cutPaper",       (Object) null);

            Log.d(TAG, "Sunmi print success");
            return true;

        } catch (ClassNotFoundException e) {
            Log.d(TAG, "Sunmi SDK not available on this device");
            return false;
        } catch (Exception e) {
            Log.w(TAG, "Sunmi print failed: " + e.getMessage());
            return false;
        }
    }

    /** Finds a method by name on the class and invokes it (ignores param types). */
    private static void call(Object target, Class<?> cls, String methodName, Object... args) {
        for (Method m : cls.getMethods()) {
            if (m.getName().equals(methodName)) {
                try { m.invoke(target, args); } catch (Exception ignored) {}
                return;
            }
        }
    }

    // ── Generic ESC/POS over USB ──────────────────────────────────────────────

    private static boolean tryPrintEscPos(
            Context context,
            String  storeName, String cashier,
            String  dateTime,  String reference, double total) {
        try {
            UsbManager usbManager = (UsbManager) context.getSystemService(Context.USB_SERVICE);
            if (usbManager == null) return false;

            // Find first USB printer-class device (class 7)
            UsbDevice device = null;
            Map<String, UsbDevice> deviceList = usbManager.getDeviceList();
            for (UsbDevice d : deviceList.values()) {
                for (int i = 0; i < d.getInterfaceCount(); i++) {
                    if (d.getInterface(i).getInterfaceClass() == UsbConstants.USB_CLASS_PRINTER) {
                        device = d;
                        break;
                    }
                }
                if (device != null) break;
            }
            if (device == null || !usbManager.hasPermission(device)) return false;

            UsbInterface iface = null;
            for (int i = 0; i < device.getInterfaceCount(); i++) {
                if (device.getInterface(i).getInterfaceClass() == UsbConstants.USB_CLASS_PRINTER) {
                    iface = device.getInterface(i);
                    break;
                }
            }
            if (iface == null) return false;

            UsbEndpoint endpoint = null;
            for (int i = 0; i < iface.getEndpointCount(); i++) {
                if (iface.getEndpoint(i).getDirection() == UsbConstants.USB_DIR_OUT) {
                    endpoint = iface.getEndpoint(i);
                    break;
                }
            }
            if (endpoint == null) return false;

            UsbDeviceConnection connection = usbManager.openDevice(device);
            if (connection == null) return false;
            connection.claimInterface(iface, true);

            byte[] data = buildEscPosReceipt(storeName, cashier, dateTime, reference, total);
            connection.bulkTransfer(endpoint, data, data.length, 3000);
            connection.releaseInterface(iface);
            connection.close();

            Log.d(TAG, "ESC/POS USB print success");
            return true;

        } catch (Exception e) {
            Log.w(TAG, "ESC/POS print failed: " + e.getMessage());
            return false;
        }
    }

    // ── ESC/POS byte builder ──────────────────────────────────────────────────

    private static byte[] buildEscPosReceipt(
            String storeName, String cashier,
            String dateTime,  String reference, double total) {

        ByteArrayOutputStream buf = new ByteArrayOutputStream();
        try {
            // Initialize
            buf.write(new byte[]{0x1B, 0x40});

            // Center align
            buf.write(new byte[]{0x1B, 0x61, 0x01});

            // Double size — store name
            buf.write(new byte[]{0x1D, 0x21, 0x11});
            buf.write((storeName + "\n").getBytes(StandardCharsets.UTF_8));

            // Normal size
            buf.write(new byte[]{0x1D, 0x21, 0x00});
            buf.write("─────────────────────\n".getBytes(StandardCharsets.UTF_8));
            buf.write((dateTime + "\n").getBytes(StandardCharsets.UTF_8));
            buf.write(("Cashier: " + cashier + "\n").getBytes(StandardCharsets.UTF_8));
            buf.write(("Ref: " + reference + "\n").getBytes(StandardCharsets.UTF_8));
            buf.write("─────────────────────\n".getBytes(StandardCharsets.UTF_8));

            // Bold + double height — total
            buf.write(new byte[]{0x1B, 0x45, 0x01});
            buf.write(new byte[]{0x1D, 0x21, 0x01});
            buf.write(("TOTAL: " + formatPrice(total) + "\n").getBytes(StandardCharsets.UTF_8));

            buf.write(new byte[]{0x1B, 0x45, 0x00});
            buf.write(new byte[]{0x1D, 0x21, 0x00});
            buf.write("─────────────────────\n".getBytes(StandardCharsets.UTF_8));
            buf.write("Thank you!\n\n\n".getBytes(StandardCharsets.UTF_8));

            // Full cut
            buf.write(new byte[]{0x1D, 0x56, 0x42, 0x00});

        } catch (Exception e) {
            Log.w(TAG, "ESC/POS build error: " + e.getMessage());
        }
        return buf.toByteArray();
    }

    // ── Utility ───────────────────────────────────────────────────────────────

    private static String formatPrice(double value) {
        return NumberFormat.getCurrencyInstance(Locale.getDefault()).format(value);
    }
}
