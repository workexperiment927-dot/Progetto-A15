package it.cavo.stampa;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.graphics.pdf.PdfRenderer;
import android.hardware.usb.UsbConstants;
import android.hardware.usb.UsbDevice;
import android.hardware.usb.UsbDeviceConnection;
import android.hardware.usb.UsbEndpoint;
import android.hardware.usb.UsbInterface;
import android.hardware.usb.UsbManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.ParcelFileDescriptor;
import android.print.PrintAttributes;
import android.print.PrintManager;
import android.provider.OpenableColumns;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {
    private static final String ACTION_USB_PERMISSION = "it.cavo.stampa.USB_PERMISSION";
    private static final int PICK_DOCUMENT = 41;
    private static final int DPI = 300;
    private static final int BLUE = Color.rgb(36, 107, 253);
    private static final int INK = Color.rgb(23, 34, 56);
    private static final int MUTED = Color.rgb(106, 120, 143);
    private static final int PAGE_BG = Color.rgb(245, 247, 251);
    private static final Paper[] PAPERS = {
            new Paper("A4", 26, 0, 8.27f, 11.69f),
            new Paper("Letter", 2, 1, 8.5f, 11f),
            new Paper("Legal", 3, 2, 8.5f, 14f),
            new Paper("A5", 25, 3, 5.83f, 8.27f),
            new Paper("B5 (ISO)", 100, 4, 6.93f, 9.84f),
            new Paper("Oficio", -1, 5, 8.5f, 13.5f)
    };

    private UsbManager usbManager;
    private UsbDevice selectedDevice;
    private int diagnosedDeviceId = -1;
    private volatile String diagnosedLanguage = "";
    private Uri documentUri;
    private String documentName;
    private TextView printerText, documentText, stateText, connectionBadge, readinessText;
    private Button connectButton, diagnoseButton, printButton, documentButton, androidPrintButton;
    private Spinner paperSpinner, copiesSpinner;
    private ProgressBar progress;
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private boolean receiverRegistered;

    private final BroadcastReceiver usbReceiver = new BroadcastReceiver() {
        @Override public void onReceive(Context context, Intent intent) {
            String action = intent.getAction();
            if (ACTION_USB_PERMISSION.equals(action)) {
                UsbDevice device = getUsbDevice(intent);
                if (device != null && intent.getBooleanExtra(UsbManager.EXTRA_PERMISSION_GRANTED, false)) {
                    selectedDevice = device;
                    diagnosedDeviceId = -1;
                    diagnosedLanguage = "";
                    updateControls();
                    showState("Stampante collegata. Esegui la diagnostica per leggere VID/PID e i comandi dichiarati.", false);
                } else {
                    updateControls();
                    showState("Accesso USB non autorizzato. Riprova e consenti l'accesso.", true);
                }
            } else if (UsbManager.ACTION_USB_DEVICE_DETACHED.equals(action)) {
                UsbDevice device = getUsbDevice(intent);
                if (device != null && selectedDevice != null && device.getDeviceId() == selectedDevice.getDeviceId()) {
                    selectedDevice = null;
                    diagnosedDeviceId = -1;
                    diagnosedLanguage = "";
                    updateControls();
                    showState("Stampante scollegata.", true);
                }
            } else if (UsbManager.ACTION_USB_DEVICE_ATTACHED.equals(action)) {
                showState("Dispositivo USB rilevato. Tocca “Collega stampante”.", false);
            }
        }
    };

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setStatusBarColor(PAGE_BG);
        getWindow().setNavigationBarColor(PAGE_BG);
        if (Build.VERSION.SDK_INT >= 29) getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        usbManager = (UsbManager) getSystemService(Context.USB_SERVICE);
        buildInterface();
        registerUsbReceiver();
        handleIncomingShare(getIntent());
        updateControls();
    }

    @SuppressWarnings("deprecation")
    private UsbDevice getUsbDevice(Intent intent) {
        if (Build.VERSION.SDK_INT >= 33) return intent.getParcelableExtra(UsbManager.EXTRA_DEVICE, UsbDevice.class);
        return intent.getParcelableExtra(UsbManager.EXTRA_DEVICE);
    }

    private void registerUsbReceiver() {
        IntentFilter filter = new IntentFilter();
        filter.addAction(ACTION_USB_PERMISSION);
        filter.addAction(UsbManager.ACTION_USB_DEVICE_ATTACHED);
        filter.addAction(UsbManager.ACTION_USB_DEVICE_DETACHED);
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(usbReceiver, filter, Context.RECEIVER_NOT_EXPORTED);
        else registerReceiver(usbReceiver, filter);
        receiverRegistered = true;
    }

    @Override protected void onDestroy() {
        if (receiverRegistered) unregisterReceiver(usbReceiver);
        worker.shutdownNow();
        super.onDestroy();
    }

    private void buildInterface() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(PAGE_BG);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(22), dp(18), dp(22), dp(28));
        scroll.addView(page);

        LinearLayout brandRow = new LinearLayout(this);
        brandRow.setGravity(Gravity.CENTER_VERTICAL);
        TextView mark = new TextView(this);
        mark.setText("↗");
        mark.setTextColor(Color.WHITE);
        mark.setTextSize(22);
        mark.setGravity(Gravity.CENTER);
        mark.setBackground(round(BLUE, 15));
        brandRow.addView(mark, new LinearLayout.LayoutParams(dp(44), dp(44)));
        LinearLayout brandWords = new LinearLayout(this);
        brandWords.setOrientation(LinearLayout.VERTICAL);
        brandWords.setPadding(dp(12), 0, 0, 0);
        TextView brand = text("CAVO", 17, INK, true);
        TextView subbrand = text("STAMPA DIRETTA · USB", 10, MUTED, true);
        TextView credit = text("C.L. Soft by Arena", 9, MUTED, false);
        brandWords.addView(brand); brandWords.addView(subbrand); brandWords.addView(credit);
        brandRow.addView(brandWords);
        page.addView(brandRow);

        TextView headline = text("Stampa, senza\nperdere tempo.", 31, INK, true);
        headline.setLineSpacing(dp(1), 1f);
        LinearLayout.LayoutParams headlineLp = new LinearLayout.LayoutParams(-1, -2);
        headlineLp.topMargin = dp(27);
        page.addView(headline, headlineLp);
        TextView intro = text("Collega la stampante, scegli un file e invialo. Niente annunci, niente passaggi inutili.", 14, MUTED, false);
        intro.setLineSpacing(dp(3), 1f);
        LinearLayout.LayoutParams introLp = new LinearLayout.LayoutParams(-1, -2);
        introLp.topMargin = dp(9);
        introLp.bottomMargin = dp(23);
        page.addView(intro, introLp);

        LinearLayout printerCard = card();
        addSectionHeading(printerCard, "01", "STAMPANTE USB", "Serve un cavo o adattatore OTG");
        connectionBadge = text("●  NON COLLEGATA", 11, Color.rgb(117, 128, 146), true);
        connectionBadge.setPadding(dp(11), dp(7), dp(11), dp(7));
        connectionBadge.setBackground(round(Color.rgb(240, 243, 247), 20));
        LinearLayout.LayoutParams badgeLp = new LinearLayout.LayoutParams(-2, -2);
        badgeLp.topMargin = dp(16);
        printerCard.addView(connectionBadge, badgeLp);
        printerText = text("Nessuna stampante selezionata", 15, INK, true);
        LinearLayout.LayoutParams ptextLp = new LinearLayout.LayoutParams(-1, -2);
        ptextLp.topMargin = dp(18);
        printerCard.addView(printerText, ptextLp);
        readinessText = text("Collega la stampante per iniziare.", 12, MUTED, false);
        LinearLayout.LayoutParams readyLp = new LinearLayout.LayoutParams(-1, -2);
        readyLp.topMargin = dp(5);
        printerCard.addView(readinessText, readyLp);
        connectButton = button("Collega stampante", BLUE, Color.WHITE);
        LinearLayout.LayoutParams connectLp = new LinearLayout.LayoutParams(-1, dp(50));
        connectLp.topMargin = dp(15);
        printerCard.addView(connectButton, connectLp);
        connectButton.setOnClickListener(v -> chooseUsbDevice());
        diagnoseButton = button("Esegui diagnostica USB", Color.rgb(238, 243, 251), BLUE);
        LinearLayout.LayoutParams diagnoseLp = new LinearLayout.LayoutParams(-1, dp(46));
        diagnoseLp.topMargin = dp(8);
        printerCard.addView(diagnoseButton, diagnoseLp);
        diagnoseButton.setOnClickListener(v -> diagnoseSelectedPrinter());
        TextView diagnoseHint = text("Legge VID/PID, interfacce e linguaggio dichiarato dalla stampante.", 11, MUTED, false);
        diagnoseHint.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams diagnoseHintLp = new LinearLayout.LayoutParams(-1, -2);
        diagnoseHintLp.topMargin = dp(5);
        printerCard.addView(diagnoseHint, diagnoseHintLp);
        page.addView(printerCard);

        LinearLayout fileCard = card();
        addSectionHeading(fileCard, "02", "DOCUMENTO", "PDF o immagine · JPEG, PNG, WebP");
        documentText = text("Nessun file scelto", 15, INK, true);
        LinearLayout.LayoutParams dtextLp = new LinearLayout.LayoutParams(-1, -2);
        dtextLp.topMargin = dp(18);
        fileCard.addView(documentText, dtextLp);
        documentButton = button("Scegli un documento", Color.rgb(238, 243, 251), BLUE);
        LinearLayout.LayoutParams docLp = new LinearLayout.LayoutParams(-1, dp(50));
        docLp.topMargin = dp(15);
        fileCard.addView(documentButton, docLp);
        documentButton.setOnClickListener(v -> openDocumentPicker());
        LinearLayout.LayoutParams fileLp = new LinearLayout.LayoutParams(-1, -2);
        fileLp.topMargin = dp(14);
        page.addView(fileCard, fileLp);

        LinearLayout options = card();
        addSectionHeading(options, "03", "IMPOSTAZIONI", "Semplici e pronte all'uso");
        LinearLayout optionRow = new LinearLayout(this);
        optionRow.setOrientation(LinearLayout.HORIZONTAL);
        optionRow.setPadding(0, dp(18), 0, 0);
        options.addView(optionRow);
        LinearLayout paperBox = new LinearLayout(this); paperBox.setOrientation(LinearLayout.VERTICAL);
        TextView paperLabel = text("FORMATO CARTA", 10, MUTED, true);
        paperBox.addView(paperLabel);
        paperSpinner = spinner(new String[]{"Automatico", "A4", "Letter", "Legal", "A5", "B5 (ISO)", "Oficio"});
        paperBox.addView(paperSpinner);
        LinearLayout copiesBox = new LinearLayout(this); copiesBox.setOrientation(LinearLayout.VERTICAL);
        TextView copiesLabel = text("COPIE", 10, MUTED, true);
        copiesBox.addView(copiesLabel);
        copiesSpinner = spinner(new String[]{"1", "2", "3", "4", "5"});
        copiesBox.addView(copiesSpinner);
        optionRow.addView(paperBox, new LinearLayout.LayoutParams(0, -2, 1));
        LinearLayout.LayoutParams copiesLp = new LinearLayout.LayoutParams(0, -2, 1);
        copiesLp.leftMargin = dp(14);
        optionRow.addView(copiesBox, copiesLp);
        TextView note = text("Bianco e nero · resa ottimizzata per la stampante", 12, MUTED, false);
        LinearLayout.LayoutParams noteLp = new LinearLayout.LayoutParams(-1, -2); noteLp.topMargin = dp(11);
        options.addView(note, noteLp);
        TextView compatibility = text("Diagnostica USB + profilo SPL ufficiale per Samsung M2070FW.", 11, Color.rgb(155, 103, 35), false);
        compatibility.setLineSpacing(dp(2), 1f);
        LinearLayout.LayoutParams compatibilityLp = new LinearLayout.LayoutParams(-1, -2); compatibilityLp.topMargin = dp(8);
        options.addView(compatibility, compatibilityLp);
        LinearLayout.LayoutParams optionsLp = new LinearLayout.LayoutParams(-1, -2); optionsLp.topMargin = dp(14);
        page.addView(options, optionsLp);

        stateText = text("Collega una stampante USB per iniziare.", 13, MUTED, false);
        stateText.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams stateLp = new LinearLayout.LayoutParams(-1, -2);
        stateLp.topMargin = dp(19);
        page.addView(stateText, stateLp);
        progress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progress.setIndeterminate(true);
        progress.setVisibility(View.GONE);
        LinearLayout.LayoutParams progressLp = new LinearLayout.LayoutParams(-1, dp(3)); progressLp.topMargin = dp(10);
        page.addView(progress, progressLp);
        printButton = button("Stampa documento", INK, Color.WHITE);
        LinearLayout.LayoutParams printLp = new LinearLayout.LayoutParams(-1, dp(56)); printLp.topMargin = dp(12);
        page.addView(printButton, printLp);
        printButton.setOnClickListener(v -> startPrint());
        androidPrintButton = button("Usa un plugin di stampa Android", Color.rgb(238, 243, 251), BLUE);
        LinearLayout.LayoutParams androidPrintLp = new LinearLayout.LayoutParams(-1, dp(48));
        androidPrintLp.topMargin = dp(9);
        page.addView(androidPrintButton, androidPrintLp);
        androidPrintButton.setOnClickListener(v -> startAndroidPrint());
        TextView androidPrintHint = text("Apre i servizi installati sul telefono, se disponibili.", 11, MUTED, false);
        androidPrintHint.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams androidHintLp = new LinearLayout.LayoutParams(-1, -2);
        androidHintLp.topMargin = dp(5);
        page.addView(androidPrintHint, androidHintLp);
        TextView footer = text("Nessuna pubblicità. I file restano sul tuo telefono.", 11, MUTED, false);
        footer.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams footerLp = new LinearLayout.LayoutParams(-1, -2); footerLp.topMargin = dp(16);
        page.addView(footer, footerLp);
        scroll.setOnApplyWindowInsetsListener((view, insets) -> {
            page.setPadding(dp(22), dp(18) + insets.getSystemWindowInsetTop(), dp(22), dp(28) + insets.getSystemWindowInsetBottom());
            return insets;
        });
        setContentView(scroll);
        scroll.requestApplyInsets();
    }

    private void addSectionHeading(LinearLayout container, String number, String title, String subtitle) {
        LinearLayout row = new LinearLayout(this); row.setGravity(Gravity.CENTER_VERTICAL);
        TextView badge = text(number, 11, BLUE, true); badge.setGravity(Gravity.CENTER); badge.setBackground(round(Color.rgb(235, 242, 255), 20));
        row.addView(badge, new LinearLayout.LayoutParams(dp(34), dp(34)));
        LinearLayout words = new LinearLayout(this); words.setOrientation(LinearLayout.VERTICAL); words.setPadding(dp(11), 0, 0, 0);
        words.addView(text(title, 13, INK, true)); words.addView(text(subtitle, 11, MUTED, false));
        row.addView(words, new LinearLayout.LayoutParams(0, -2, 1));
        container.addView(row);
    }

    private LinearLayout card() {
        LinearLayout box = new LinearLayout(this); box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(17), dp(17), dp(17), dp(17)); box.setBackground(round(Color.WHITE, 19));
        return box;
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView t = new TextView(this); t.setText(value); t.setTextSize(size); t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        return t;
    }

    private Button button(String label, int background, int foreground) {
        Button b = new Button(this); b.setText(label); b.setTextSize(14); b.setTextColor(foreground); b.setAllCaps(false);
        b.setTypeface(Typeface.create("sans-serif", Typeface.BOLD)); b.setBackground(round(background, 14));
        b.setPadding(dp(10), 0, dp(10), 0); return b;
    }

    private Spinner spinner(String[] values) {
        Spinner s = new Spinner(this);
        ArrayAdapter<String> adapter = new ArrayAdapter<String>(this, android.R.layout.simple_spinner_item, values) {
            @Override public View getView(int position, View convertView, ViewGroup parent) {
                TextView view = (TextView) super.getView(position, convertView, parent); view.setTextColor(INK); view.setTextSize(15); return view;
            }
        };
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        s.setAdapter(adapter); return s;
    }

    private android.graphics.drawable.GradientDrawable round(int color, int radius) {
        android.graphics.drawable.GradientDrawable d = new android.graphics.drawable.GradientDrawable();
        d.setColor(color); d.setCornerRadius(dp(radius)); return d;
    }

    private int dp(float value) { return (int) (value * getResources().getDisplayMetrics().density + 0.5f); }

    private void chooseUsbDevice() {
        List<UsbDevice> devices = new ArrayList<>();
        for (UsbDevice device : usbManager.getDeviceList().values()) {
            devices.add(device);
        }
        if (devices.isEmpty()) {
            showState("Nessuna stampante USB trovata. Controlla OTG e cavo.", true);
            Toast.makeText(this, "Collega la stampante al telefono con un adattatore OTG.", Toast.LENGTH_LONG).show();
            return;
        }
        String[] names = new String[devices.size()];
        for (int i = 0; i < devices.size(); i++) names[i] = deviceLabel(devices.get(i));
        new AlertDialog.Builder(this).setTitle("Scegli stampante").setItems(names, (dialog, which) -> {
            UsbDevice device = devices.get(which);
            selectedDevice = device;
            diagnosedDeviceId = -1;
            diagnosedLanguage = "";
            updateControls();
            if (usbManager.hasPermission(device)) {
                showState("Stampante collegata. Esegui la diagnostica prima di scegliere il profilo di stampa.", false);
            } else {
                showState("Conferma la richiesta Android per accedere alla stampante.", false);
                Intent intent = new Intent(ACTION_USB_PERMISSION).setPackage(getPackageName());
                int flags = PendingIntent.FLAG_UPDATE_CURRENT;
                if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
                PendingIntent permissionIntent = PendingIntent.getBroadcast(this, device.getDeviceId(), intent, flags);
                usbManager.requestPermission(device, permissionIntent);
            }
        }).setNegativeButton("Annulla", null).show();
    }

    private String deviceLabel(UsbDevice device) {
        String manufacturer = device.getManufacturerName();
        String product = device.getProductName();
        String result = ((manufacturer == null || manufacturer.isEmpty()) ? "USB" : manufacturer) + " " +
                ((product == null || product.isEmpty()) ? "Dispositivo " + device.getDeviceId() : product);
        return result.trim();
    }

    private EndpointInfo findPrinterEndpoint(UsbDevice device) {
        for (int i = 0; i < device.getInterfaceCount(); i++) {
            UsbInterface usbInterface = device.getInterface(i);
            if (usbInterface.getInterfaceClass() != UsbConstants.USB_CLASS_PRINTER) continue;
            for (int j = 0; j < usbInterface.getEndpointCount(); j++) {
                UsbEndpoint endpoint = usbInterface.getEndpoint(j);
                if (endpoint.getDirection() == UsbConstants.USB_DIR_OUT && endpoint.getType() == UsbConstants.USB_ENDPOINT_XFER_BULK) {
                    return new EndpointInfo(usbInterface, endpoint);
                }
            }
        }
        return null;
    }

    private void diagnoseSelectedPrinter() {
        final UsbDevice device = selectedDevice;
        if (device == null) {
            showState("Collega prima la stampante via USB OTG.", true);
            return;
        }
        if (!usbManager.hasPermission(device)) {
            showState("Concedi prima l'accesso USB ad Android.", true);
            return;
        }
        diagnoseButton.setEnabled(false);
        connectButton.setEnabled(false);
        progress.setVisibility(View.VISIBLE);
        showState("Lettura delle informazioni USB della stampante…", false);
        worker.execute(() -> {
            String report = buildPrinterDiagnostic(device);
            runOnUiThread(() -> {
                progress.setVisibility(View.GONE);
                diagnosedDeviceId = diagnosedLanguage.isEmpty() ? -1 : device.getDeviceId();
                connectButton.setEnabled(true);
                diagnoseButton.setEnabled(selectedDevice != null && selectedDevice.getDeviceId() == device.getDeviceId()
                        && usbManager.hasPermission(device));
                updateControls();
                showState(diagnosedDeviceId == device.getDeviceId()
                        ? "Protocollo USB rilevato: " + diagnosedLanguage + "."
                        : "Diagnostica completata: linguaggio non dichiarato o non supportato.", diagnosedDeviceId != device.getDeviceId());
                showDiagnosticDialog(report);
            });
        });
    }

    private String buildPrinterDiagnostic(UsbDevice device) {
        diagnosedLanguage = "";
        StringBuilder report = new StringBuilder();
        report.append("DISPOSITIVO USB\n")
                .append("Modello/nome: ").append(deviceLabel(device)).append('\n')
                .append(String.format(Locale.ROOT, "VID:PID: %04X:%04X\n", device.getVendorId(), device.getProductId()))
                .append("ID decimali: ").append(device.getVendorId()).append(':').append(device.getProductId()).append('\n')
                .append(String.format(Locale.ROOT, "Classe USB dispositivo: %02X / sottoclasse %02X / protocollo %02X\n",
                        device.getDeviceClass(), device.getDeviceSubclass(), device.getDeviceProtocol()));

        EndpointInfo printer = findPrinterEndpoint(device);
        report.append("\nINTERFACCE\n");
        for (int i = 0; i < device.getInterfaceCount(); i++) {
            UsbInterface usbInterface = device.getInterface(i);
            report.append(String.format(Locale.ROOT, "• #%d: classe %02X, sottoclasse %02X, protocollo %02X, endpoint %d\n",
                    usbInterface.getId(), usbInterface.getInterfaceClass(), usbInterface.getInterfaceSubclass(),
                    usbInterface.getInterfaceProtocol(), usbInterface.getEndpointCount()));
            for (int j = 0; j < usbInterface.getEndpointCount(); j++) {
                UsbEndpoint endpoint = usbInterface.getEndpoint(j);
                report.append(String.format(Locale.ROOT, "  - %s, tipo %d, indirizzo 0x%02X\n",
                        endpoint.getDirection() == UsbConstants.USB_DIR_OUT ? "OUT" : "IN",
                        endpoint.getType(), endpoint.getAddress()));
            }
        }
        if (isKnownSplOnlyModel(device)) {
            report.append("\nPROFILO DA MANUALE HP/SAMSUNG · Xpress M207xFW\n")
                    .append("Linguaggio: SPL (il manuale elenca il driver SPL; PCL e PS non risultano disponibili per la serie).\n")
                    .append("Interfaccia: Hi-Speed USB 2.0. Risoluzione massima dichiarata: 1.200 × 1.200 dpi effettivi.\n")
                    .append("Formati dichiarati: A4, A5, B5 ISO/JIS, Oficio, buste DL/C5 e formati personalizzati.\n")
                    .append("Il modello non ha un sensore automatico del formato carta: Automatico in Cavo deriva dalle dimensioni del documento, non da un rilevamento della stampante.\n");
        }
        if (printer == null) {
            report.append("\nNessun endpoint di stampa bulk OUT trovato; il trasporto USB diretto non è confermato.\n");
            report.append("\nEsito: servono driver Android/plugin del produttore o verifica manuale del modello.");
            return report.toString();
        }

        String deviceId = readIeee1284DeviceId(device, printer.usbInterface);
        report.append("\nIDENTIFICAZIONE IEEE 1284\n");
        if (deviceId == null || deviceId.trim().isEmpty()) {
            report.append("La stampante non ha restituito un Device ID leggibile tramite la richiesta standard USB.\n");
            if (isKnownSplOnlyModel(device)) {
                diagnosedLanguage = "SPL";
                report.append("Profilo modello noto: Samsung Xpress M2070 Series → SPL. La stampante non ha dichiarato CMD via USB; il profilo deriva dal riconoscimento del modello, non dalla query IEEE 1284.\n")
                        .append("Driver diretto selezionato: SPL (supporto da convalidare con prova fisica).");
            } else {
                report.append("Il linguaggio di stampa non è stato determinato: VID/PID e nome modello da soli non bastano.\n")
                        .append("Profilo attuale: da verificare sul modello esatto; nessun linguaggio dichiarato.");
            }
            return report.toString();
        }

        String manufacturer = ieee1284Field(deviceId, "MFG");
        String model = ieee1284Field(deviceId, "MDL");
        String commands = ieee1284Field(deviceId, "CMD");
        String description = ieee1284Field(deviceId, "DES");
        report.append("Device ID IEEE 1284 grezzo: ").append(deviceId).append('\n');
        if (!manufacturer.isEmpty()) report.append("Produttore dichiarato: ").append(manufacturer).append('\n');
        if (!model.isEmpty()) report.append("Modello dichiarato: ").append(model).append('\n');
        if (!description.isEmpty()) report.append("Descrizione: ").append(description).append('\n');
        report.append("Linguaggi/comandi dichiarati (CMD): ").append(commands.isEmpty() ? "non specificati" : commands).append('\n');
        String lower = commands.toLowerCase(Locale.ROOT);
        if (isKnownSplOnlyModel(device) || model.toLowerCase(Locale.ROOT).contains("m2070")) {
            diagnosedLanguage = "SPL";
            report.append("Profilo manuale ufficiale Samsung Xpress M207xFW: SPL; il manuale elenca il driver SPL e non elenca driver PCL/PS per questa famiglia. Il profilo SPL ha priorità sui comandi generici dichiarati.");
        } else if (lower.contains("spl") || lower.contains("qpdl")) {
            diagnosedLanguage = "SPL";
            report.append("Indicazione: SPL/QPDL dichiarato; usare un driver compatibile con questo modello.");
        } else if (declaresPclRaster(commands)) {
            diagnosedLanguage = "PCL";
            report.append("Indicazione: PCL5/PCL5e dichiarato; profilo raster PCL plausibile, da convalidare con il modello esatto.");
        } else {
            report.append("Indicazione: linguaggio non classificato dal rapporto CMD; non selezionare PCL/SPL per supposizione.");
        }
        report.append("\n\nNota: i dati sono dichiarati dalla stampante e non provano che un job venga stampato. Confermare con documentazione del modello e prova fisica.");
        return report.toString();
    }

    private boolean declaresPclRaster(String commands) {
        for (String item : commands.toUpperCase(Locale.ROOT).split("[,;]")) {
            String token = item.trim();
            if ("PCL".equals(token) || "PCL5".equals(token) || "PCL5E".equals(token) || "PCL5C".equals(token)) return true;
        }
        return false;
    }

    private String readIeee1284DeviceId(UsbDevice device, UsbInterface usbInterface) {
        UsbDeviceConnection connection = usbManager.openDevice(device);
        if (connection == null) return null;
        boolean claimed = false;
        try {
            claimed = connection.claimInterface(usbInterface, true);
            if (!claimed) return null;
            byte[] header = new byte[2];
            int headerBytes = connection.controlTransfer(0xA1, 0, 0, usbInterface.getId(), header, header.length, 2500);
            if (headerBytes < 2) return null;
            int totalLength = ((header[0] & 0xff) << 8) | (header[1] & 0xff);
            if (totalLength < 2 || totalLength > 4096) return null;
            byte[] buffer = new byte[totalLength];
            int received = connection.controlTransfer(0xA1, 0, 0, usbInterface.getId(), buffer, totalLength, 3000);
            if (received <= 2) return null;
            int payloadLength = Math.min(received, totalLength) - 2;
            return new String(buffer, 2, payloadLength, StandardCharsets.ISO_8859_1).trim();
        } catch (RuntimeException ignored) {
            return null;
        } finally {
            if (claimed) {
                try { connection.releaseInterface(usbInterface); } catch (Exception ignored) { }
            }
            connection.close();
        }
    }

    private String ieee1284Field(String id, String key) {
        for (String field : id.split(";")) {
            int colon = field.indexOf(':');
            if (colon > 0 && field.substring(0, colon).trim().equalsIgnoreCase(key)) {
                return field.substring(colon + 1).trim();
            }
        }
        return "";
    }

    private void showDiagnosticDialog(String report) {
        TextView content = text(report, 12, INK, false);
        content.setPadding(dp(18), dp(16), dp(18), dp(16));
        content.setTextIsSelectable(true);
        content.setLineSpacing(dp(2), 1f);
        ScrollView scroll = new ScrollView(this);
        scroll.addView(content);
        new AlertDialog.Builder(this)
                .setTitle("Diagnostica stampante USB")
                .setView(scroll)
                .setPositiveButton("Chiudi", null)
                .show();
    }

    private void openDocumentPicker() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        intent.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{"application/pdf", "image/jpeg", "image/png", "image/webp"});
        startActivityForResult(intent, PICK_DOCUMENT);
    }

    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleIncomingShare(intent);
        updateControls();
    }

    private void handleIncomingShare(Intent intent) {
        if (intent == null || !Intent.ACTION_SEND.equals(intent.getAction())) return;
        Uri sharedUri = null;
        if (Build.VERSION.SDK_INT >= 33) {
            sharedUri = intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri.class);
        } else {
            //noinspection deprecation
            sharedUri = intent.getParcelableExtra(Intent.EXTRA_STREAM);
        }
        if (sharedUri == null && intent.getClipData() != null && intent.getClipData().getItemCount() > 0) {
            sharedUri = intent.getClipData().getItemAt(0).getUri();
        }
        if (sharedUri == null) {
            showState("L'app che ha condiviso il file non ha fornito un documento leggibile.", true);
            return;
        }
        setSelectedDocument(sharedUri);
    }

    private void setSelectedDocument(Uri uri) {
        documentUri = uri;
        documentName = queryDisplayName(uri);
        documentText.setText(documentName);
        updateControls();
        showState("Documento pronto. Controlla la stampante e tocca Stampa.", false);
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == PICK_DOCUMENT && resultCode == RESULT_OK && data != null && data.getData() != null) {
            setSelectedDocument(data.getData());
        }
    }

    private String queryDisplayName(Uri uri) {
        try (Cursor cursor = getContentResolver().query(uri, null, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                int index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (index >= 0) return cursor.getString(index);
            }
        } catch (Exception ignored) { }
        return "Documento selezionato";
    }

    private void updateControls() {
        if (printerText == null) return;
        printerText.setText(selectedDevice == null ? "Nessuna stampante selezionata" : deviceLabel(selectedDevice));
        boolean printerReady = selectedDevice != null && usbManager.hasPermission(selectedDevice);
        boolean diagnosed = printerReady && hasSupportedDiagnosis(selectedDevice);
        boolean directPrintReady = diagnosed && documentUri != null;
        if (!printerReady) {
            connectionBadge.setText("●  " + (selectedDevice == null ? "NON COLLEGATA" : "AUTORIZZAZIONE NECESSARIA"));
            connectionBadge.setTextColor(Color.rgb(117, 128, 146));
            connectionBadge.setBackground(round(Color.rgb(240, 243, 247), 20));
            readinessText.setText(selectedDevice == null
                    ? "Collega la stampante via USB OTG e autorizza l'accesso."
                    : "Conferma la richiesta USB di Android per continuare.");
            readinessText.setTextColor(MUTED);
        } else if (directPrintReady) {
            connectionBadge.setText("●  COLLEGATA · " + diagnosedLanguage);
            connectionBadge.setTextColor(Color.rgb(22, 132, 91));
            connectionBadge.setBackground(round(Color.rgb(229, 247, 239), 20));
            readinessText.setText("✓ Pronta per inviare “" + documentName + "” via USB. La stampa fisica dipende dalla compatibilità del modello.");
            readinessText.setTextColor(Color.rgb(22, 132, 91));
        } else if (diagnosed) {
            connectionBadge.setText("●  COLLEGATA · " + diagnosedLanguage);
            connectionBadge.setTextColor(Color.rgb(22, 132, 91));
            connectionBadge.setBackground(round(Color.rgb(229, 247, 239), 20));
            readinessText.setText("Connessione e profilo verificati. Scegli un documento per preparare la stampa.");
            readinessText.setTextColor(MUTED);
        } else {
            connectionBadge.setText("●  COLLEGATA · DIAGNOSI DA FARE");
            connectionBadge.setTextColor(Color.rgb(155, 103, 35));
            connectionBadge.setBackground(round(Color.rgb(255, 247, 229), 20));
            readinessText.setText("Stampante rilevata. Avvia la diagnostica USB prima dell'invio.");
            readinessText.setTextColor(Color.rgb(155, 103, 35));
        }
        connectButton.setText(printerReady ? "Cambia stampante" : "Collega stampante");
        diagnoseButton.setEnabled(printerReady);
        printButton.setText(directPrintReady ? "✓ Pronta · Stampa documento" : "Stampa documento");
        printButton.setEnabled(directPrintReady);
        printButton.setAlpha(printButton.isEnabled() ? 1f : 0.48f);
        androidPrintButton.setEnabled(documentUri != null);
        androidPrintButton.setAlpha(androidPrintButton.isEnabled() ? 1f : 0.55f);
    }

    private boolean isKnownSplOnlyModel(UsbDevice device) {
        String label = deviceLabel(device).toLowerCase(Locale.ROOT);
        return label.contains("m2070");
    }

    private boolean hasSupportedDiagnosis(UsbDevice device) {
        return device != null && diagnosedDeviceId == device.getDeviceId()
                && ("SPL".equals(diagnosedLanguage) || "PCL".equals(diagnosedLanguage));
    }

    private void showState(String message, boolean error) {
        if (stateText != null) { stateText.setText(message); stateText.setTextColor(error ? Color.rgb(185, 70, 59) : MUTED); }
    }

    private void startPrint() {
        if (selectedDevice == null || documentUri == null) return;
        final UsbDevice device = selectedDevice;
        if (diagnosedDeviceId != device.getDeviceId()) {
            showState("Esegui prima la diagnostica USB: non invierò dati a un linguaggio non verificato.", true);
            return;
        }
        if (!hasSupportedDiagnosis(device)) {
            showState("Il linguaggio non è stato identificato come SPL o PCL. Usa un plugin Android o verifica il modello.", true);
            return;
        }
        final String language = diagnosedLanguage;
        final Uri uri = documentUri;
        final int paperSelection = paperSpinner.getSelectedItemPosition();
        final int copies = Integer.parseInt((String) copiesSpinner.getSelectedItem());
        setBusy(true);
        showState("Preparazione del documento…", false);
        worker.execute(() -> {
            try {
                printDocument(device, uri, paperSelection, copies, language);
                runOnUiThread(() -> {
                    setBusy(false);
                    showState("Documento inviato alla stampante.", false);
                    Toast.makeText(this, "Stampa inviata", Toast.LENGTH_SHORT).show();
                });
            } catch (Exception e) {
                String message = e.getMessage() == null ? "Controlla cavo OTG, collegamento e compatibilità della stampante." : e.getMessage();
                runOnUiThread(() -> { setBusy(false); showState("Stampa non riuscita: " + message, true); });
            }
        });
    }

    private void startAndroidPrint() {
        if (documentUri == null) return;
        PrintManager manager = (PrintManager) getSystemService(Context.PRINT_SERVICE);
        if (manager == null) {
            showState("Il servizio di stampa Android non è disponibile su questo telefono.", true);
            return;
        }
        int selection = paperSpinner.getSelectedItemPosition();
        Paper paper = selection == 0 ? PAPERS[0] : PAPERS[Math.min(selection - 1, PAPERS.length - 1)];
        PrintAttributes.MediaSize media;
        if ("Letter".equals(paper.name)) media = PrintAttributes.MediaSize.NA_LETTER;
        else if ("Legal".equals(paper.name)) media = PrintAttributes.MediaSize.NA_LEGAL;
        else if ("A5".equals(paper.name)) media = PrintAttributes.MediaSize.ISO_A5;
        else if ("B5 (ISO)".equals(paper.name)) media = PrintAttributes.MediaSize.ISO_B5;
        else if ("Oficio".equals(paper.name)) media = new PrintAttributes.MediaSize("CAVO_OFICIO", "Oficio", 8500, 13500);
        else media = PrintAttributes.MediaSize.ISO_A4;
        PrintAttributes attributes = new PrintAttributes.Builder()
                .setMediaSize(media)
                .setResolution(new PrintAttributes.Resolution("cavo300", "300 dpi", 300, 300))
                .setMinMargins(new PrintAttributes.Margins(250, 250, 250, 250))
                .setColorMode(PrintAttributes.COLOR_MODE_MONOCHROME)
                .build();
        try {
            manager.print("Cavo - " + documentName,
                    new AndroidPrintAdapter(this, documentUri, documentName), attributes);
            showState("Menu di stampa Android aperto. Scegli il servizio o plugin disponibile.", false);
        } catch (RuntimeException error) {
            showState("Impossibile aprire i servizi di stampa Android: " +
                    (error.getMessage() == null ? "riprova tra poco." : error.getMessage()), true);
        }
    }

    private void setBusy(boolean busy) {
        progress.setVisibility(busy ? View.VISIBLE : View.GONE);
        printButton.setEnabled(!busy && selectedDevice != null && usbManager.hasPermission(selectedDevice)
                && documentUri != null && hasSupportedDiagnosis(selectedDevice));
        printButton.setText(busy ? "Invio in corso…" : "Stampa documento");
        connectButton.setEnabled(!busy);
        diagnoseButton.setEnabled(!busy && selectedDevice != null && usbManager.hasPermission(selectedDevice));
        documentButton.setEnabled(!busy);
        androidPrintButton.setEnabled(!busy && documentUri != null);
        paperSpinner.setEnabled(!busy); copiesSpinner.setEnabled(!busy);
        if (busy) {
            readinessText.setText("Invio del documento alla stampante in corso…");
            readinessText.setTextColor(BLUE);
        } else {
            updateControls();
        }
    }

    private void printDocument(UsbDevice device, Uri uri, int paperSelection, int copies, String language) throws Exception {
        EndpointInfo info = findPrinterEndpoint(device);
        if (info == null) throw new IOException("Nessuna interfaccia USB di stampa disponibile.");
        UsbDeviceConnection connection = usbManager.openDevice(device);
        if (connection == null) throw new IOException("Impossibile aprire la stampante USB.");
        if (!connection.claimInterface(info.usbInterface, true)) {
            connection.close(); throw new IOException("Impossibile riservare l'interfaccia USB.");
        }
        try {
            Paper paper = resolvePaper(uri, paperSelection);
            runOnUiThread(() -> showState("Formato " + paper.name + " · preparazione del documento…", false));
            PageOutput out;
            if ("SPL".equals(language)) {
                out = new SplixWriter(connection, info.endpoint, getCacheDir().getAbsolutePath());
            } else if ("PCL".equals(language)) {
                out = new PclWriter(connection, info.endpoint);
            } else {
                throw new IOException("Linguaggio di stampa non supportato o non diagnosticato.");
            }
            String mime = getContentResolver().getType(uri);
            String lowerName = documentName == null ? "" : documentName.toLowerCase(Locale.ROOT);
            boolean isPdf = "application/pdf".equalsIgnoreCase(mime) || lowerName.endsWith(".pdf");
            if (isPdf) printPdf(uri, paper, copies, out);
            else printImage(uri, paper, copies, out);
        } finally {
            try { connection.releaseInterface(info.usbInterface); } catch (Exception ignored) { }
            connection.close();
        }
    }

    private Paper resolvePaper(Uri uri, int selection) throws Exception {
        if (selection > 0) return PAPERS[Math.min(selection - 1, PAPERS.length - 1)];
        String mime = getContentResolver().getType(uri);
        String lowerName = documentName == null ? "" : documentName.toLowerCase(Locale.ROOT);
        boolean pdf = "application/pdf".equalsIgnoreCase(mime) || lowerName.endsWith(".pdf");
        if (!pdf) return PAPERS[0];
        try (ParcelFileDescriptor descriptor = getContentResolver().openFileDescriptor(uri, "r")) {
            if (descriptor == null) return PAPERS[0];
            try (PdfRenderer renderer = new PdfRenderer(descriptor)) {
                if (renderer.getPageCount() == 0) return PAPERS[0];
                PdfRenderer.Page page = renderer.openPage(0);
                try {
                    float width = page.getWidth(), height = page.getHeight();
                    if (width > height) { float swap = width; width = height; height = swap; }
                    Paper best = PAPERS[0];
                    double bestScore = Double.MAX_VALUE;
                    for (Paper candidate : PAPERS) {
                        double score = Math.abs(width - candidate.widthInches * 72.0) / (candidate.widthInches * 72.0)
                                + Math.abs(height - candidate.heightInches * 72.0) / (candidate.heightInches * 72.0);
                        if (score < bestScore) { bestScore = score; best = candidate; }
                    }
                    return bestScore < 0.18 ? best : PAPERS[0];
                } finally { page.close(); }
            }
        } catch (Exception ignored) {
            return PAPERS[0];
        }
    }

    private void printPdf(Uri uri, Paper paper, int copies, PageOutput out) throws Exception {
        try (ParcelFileDescriptor descriptor = getContentResolver().openFileDescriptor(uri, "r")) {
            if (descriptor == null) throw new IOException("Non riesco ad aprire il PDF.");
            try (PdfRenderer renderer = new PdfRenderer(descriptor)) {
                if (renderer.getPageCount() < 1) throw new IOException("Il PDF non contiene pagine.");
                for (int c = 0; c < copies; c++) {
                    for (int p = 0; p < renderer.getPageCount(); p++) {
                        final int pageNumber = p + 1;
                        final int pageCount = renderer.getPageCount();
                        runOnUiThread(() -> showState("Rasterizzazione pagina " + pageNumber + " di " + pageCount + "…", false));
                        PdfRenderer.Page page = renderer.openPage(p);
                        Bitmap bitmap = makePageBitmap(paper);
                        try {
                            float margin = DPI * 0.25f;
                            float availW = bitmap.getWidth() - 2 * margin;
                            float availH = bitmap.getHeight() - 2 * margin;
                            float scale = Math.min(availW / page.getWidth(), availH / page.getHeight());
                            float left = (bitmap.getWidth() - page.getWidth() * scale) / 2f;
                            float top = (bitmap.getHeight() - page.getHeight() * scale) / 2f;
                            Matrix matrix = new Matrix(); matrix.setScale(scale, scale); matrix.postTranslate(left, top);
                            page.render(bitmap, null, matrix, PdfRenderer.Page.RENDER_MODE_FOR_PRINT);
                            out.sendPage(bitmap, paper);
                        } finally { page.close(); bitmap.recycle(); }
                    }
                }
            }
        }
    }

    private void printImage(Uri uri, Paper paper, int copies, PageOutput out) throws Exception {
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        try (InputStream input = getContentResolver().openInputStream(uri)) {
            if (input == null) throw new IOException("Non riesco ad aprire l'immagine.");
            BitmapFactory.decodeStream(input, null, bounds);
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) throw new IOException("Formato non supportato. Scegli un PDF o un'immagine JPEG, PNG o WebP.");
        BitmapFactory.Options decode = new BitmapFactory.Options();
        int sample = 1;
        while (bounds.outWidth / sample > 2600 || bounds.outHeight / sample > 3600) sample *= 2;
        decode.inSampleSize = sample;
        Bitmap source;
        try (InputStream input = getContentResolver().openInputStream(uri)) {
            if (input == null) throw new IOException("Non riesco ad aprire l'immagine.");
            source = BitmapFactory.decodeStream(input, null, decode);
        }
        if (source == null) throw new IOException("Formato non supportato. Scegli un PDF o un'immagine JPEG, PNG o WebP.");
        try {
            Bitmap page = makePageBitmap(paper);
            try {
                Canvas canvas = new Canvas(page);
                Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG | Paint.DITHER_FLAG);
                float margin = DPI * 0.25f;
                float areaW = page.getWidth() - margin * 2;
                float areaH = page.getHeight() - margin * 2;
                float scale = Math.min(areaW / source.getWidth(), areaH / source.getHeight());
                float width = source.getWidth() * scale, height = source.getHeight() * scale;
                float left = (page.getWidth() - width) / 2f, top = (page.getHeight() - height) / 2f;
                canvas.drawBitmap(source, null, new Rect(Math.round(left), Math.round(top), Math.round(left + width), Math.round(top + height)), paint);
                for (int c = 0; c < copies; c++) out.sendPage(page, paper);
            } finally { page.recycle(); }
        } finally { source.recycle(); }
    }

    private Bitmap makePageBitmap(Paper paper) {
        // PdfRenderer requires a mutable ARGB_8888 destination bitmap; this format is also
        // accepted by the native SPL bridge and the generic PCL rasterizer.
        Bitmap bitmap = Bitmap.createBitmap(Math.round(paper.widthInches * DPI), Math.round(paper.heightInches * DPI), Bitmap.Config.ARGB_8888);
        bitmap.eraseColor(Color.WHITE);
        return bitmap;
    }

    private static final class Paper {
        final String name; final int pclCode, splixId; final float widthInches, heightInches;
        Paper(String name, int pclCode, int splixId, float widthInches, float heightInches) {
            this.name = name; this.pclCode = pclCode; this.splixId = splixId;
            this.widthInches = widthInches; this.heightInches = heightInches;
        }
    }

    private static final class EndpointInfo {
        final UsbInterface usbInterface; final UsbEndpoint endpoint;
        EndpointInfo(UsbInterface usbInterface, UsbEndpoint endpoint) { this.usbInterface = usbInterface; this.endpoint = endpoint; }
    }

    private interface PageOutput {
        void sendPage(Bitmap bitmap, Paper paper) throws IOException;
    }

    private static final class SplixWriter implements PageOutput {
        final UsbDeviceConnection connection;
        final UsbEndpoint endpoint;
        final String cacheDirectory;
        SplixWriter(UsbDeviceConnection connection, UsbEndpoint endpoint, String cacheDirectory) {
            this.connection = connection; this.endpoint = endpoint; this.cacheDirectory = cacheDirectory;
        }

        @Override public void sendPage(Bitmap bitmap, Paper paper) throws IOException {
            byte[] data = SplixDriver.renderPageNative(bitmap, paper.splixId, cacheDirectory);
            if (data == null || data.length == 0) throw new IOException("Il driver SPL non è riuscito a preparare la pagina.");
            int offset = 0;
            while (offset < data.length) {
                int length = Math.min(16 * 1024, data.length - offset);
                byte[] chunk = java.util.Arrays.copyOfRange(data, offset, offset + length);
                int sent = connection.bulkTransfer(endpoint, chunk, chunk.length, 15000);
                if (sent <= 0) throw new IOException("La stampante Samsung ha interrotto il trasferimento SPL.");
                offset += sent;
            }
        }
    }

    private static final class PclWriter implements PageOutput {
        final UsbDeviceConnection connection; final UsbEndpoint endpoint;
        final byte[] buffer = new byte[16 * 1024];
        int buffered = 0;
        PclWriter(UsbDeviceConnection connection, UsbEndpoint endpoint) { this.connection = connection; this.endpoint = endpoint; }

        @Override public void sendPage(Bitmap bitmap, Paper paper) throws IOException {
            if (paper.pclCode < 0) throw new IOException("Il formato Oficio è disponibile nel profilo SPL della Samsung M2070, non nel profilo PCL generico.");
            String esc = "\u001b";
            write((esc + "E" + esc + "&l0O" + esc + "&l" + paper.pclCode + "A" + esc + "&l0E" + esc + "*t" + DPI + "R" + esc + "*r" + bitmap.getWidth() + "S" + esc + "*r" + bitmap.getHeight() + "T" + esc + "*r1A" + esc + "*b0M").getBytes(StandardCharsets.US_ASCII));
            int width = bitmap.getWidth();
            int bytesPerRow = (width + 7) / 8;
            int[] pixels = new int[width];
            byte[] row = new byte[bytesPerRow];
            for (int y = 0; y < bitmap.getHeight(); y++) {
                bitmap.getPixels(pixels, 0, width, 0, y, width, 1);
                java.util.Arrays.fill(row, (byte) 0);
                for (int x = 0; x < width; x++) {
                    int color = pixels[x];
                    int luminance = ((Color.red(color) * 299) + (Color.green(color) * 587) + (Color.blue(color) * 114)) / 1000;
                    if (luminance < 178) row[x >> 3] |= (byte) (0x80 >> (x & 7));
                }
                write(("\u001b*b" + bytesPerRow + "W").getBytes(StandardCharsets.US_ASCII));
                write(row);
            }
            write(("\u001b*rB\f").getBytes(StandardCharsets.US_ASCII));
            flush();
        }

        private void write(byte[] bytes) throws IOException {
            int offset = 0;
            while (offset < bytes.length) {
                int length = Math.min(buffer.length - buffered, bytes.length - offset);
                System.arraycopy(bytes, offset, buffer, buffered, length);
                buffered += length;
                offset += length;
                if (buffered == buffer.length) flush();
            }
        }

        private void flush() throws IOException {
            int offset = 0;
            while (offset < buffered) {
                int length = buffered - offset;
                byte[] chunk = offset == 0 && length == buffer.length ? buffer : java.util.Arrays.copyOfRange(buffer, offset, buffered);
                int sent = connection.bulkTransfer(endpoint, chunk, chunk.length, 15000);
                if (sent <= 0) throw new IOException("La stampante ha interrotto la connessione USB.");
                offset += sent;
            }
            buffered = 0;
        }
    }
}
