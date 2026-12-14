# Cavo — stampa USB semplice per Android

**[Italiano](#italiano) · [English](#english) · [Español](#español) · [Français](#français) · [Deutsch](#deutsch) · [Português](#português)**

<a id="italiano"></a>
## Italiano

Cavo è un'app Android nativa, senza pubblicità, per stampare documenti e immagini via USB OTG. È pensata per rendere semplice il flusso di stampa: collega la stampante, scegli un file e tocca **Stampa**. Il progetto non usa né replica codice o grafica di Noko Print; ne riprende soltanto l'idea generale di un flusso diretto.

Per provare subito l'interfaccia senza installare l'app, apri [`preview/index.html`](preview/index.html) oppure usa l'anteprima live di questa sessione. La versione web simula connessione e stampa; **non invia dati alla porta USB**.

### Come funziona

1. Collega la stampante al telefono con un cavo/adattatore OTG e autorizza l'accesso USB quando Android lo chiede.
2. Tocca **Collega stampante**, seleziona il dispositivo e avvia **Esegui diagnostica USB**.
3. La diagnostica mostra VID/PID, interfacce, endpoint e, se la stampante lo fornisce, il Device ID IEEE 1284 con i comandi dichiarati (`CMD`).
4. Apri un PDF o un'immagine JPEG, PNG o WebP dal selettore, oppure usa **Condividi / Stampa** da un'altra app per inviarlo a Cavo. Lascia **Automatico** per ricavare il formato dalle dimensioni della prima pagina PDF (A4, A5, B5 ISO, Letter, Legal o Oficio); per immagini e formati non riconosciuti viene usato A4.
5. **Stampa documento** si abilita solo quando il profilo diretto è identificato come SPL o PCL. Se il protocollo non è determinabile, non viene indovinato: puoi provare il servizio di stampa Android o verificare il modello esatto.

### Linee guida funzionali

La documentazione pubblica di [NokoPrint](https://www.nokoprint.com/?lang=en) descrive un flusso utile da cui prendere spunto, non un'architettura tecnica da copiare: importare file dal selettore o da **Condividi/Stampa**, controllare il job, scegliere opzioni essenziali e inviarlo tramite un trasporto compatibile. Non è pubblica una descrizione verificabile dei suoi driver interni. Per Cavo questo si traduce in un flusso senza pubblicità, file elaborati localmente, ingresso da selettore/condivisione, diagnostica prima dell'invio e driver scelti per il linguaggio reale del modello, non in base a una promessa di compatibilità universale.

### Diagnostica e compatibilità

La diagnostica legge gli identificativi e l'interfaccia USB, poi prova a ottenere il Device ID IEEE 1284 (`MFG`, `MDL`, `CMD`). Il campo `CMD` è una dichiarazione del dispositivo, non una prova che un job verrà stampato. Per la famiglia Samsung Xpress M207xFW il manuale HP/Samsung indica emulazione SPL e include il driver SPL, senza elencare driver PCL o PS: Cavo assegna quindi priorità al profilo SPL per M2070/M2070FW, anche se la query USB non risponde. Per altri modelli serve un `CMD` che dichiari SPL/QPDL o PCL5/PCL5e. PCL XL/PS, altri modelli SPL e interfacce USB proprietarie non sono inclusi. Il manuale riporta USB 2.0 e formati come A4, A5, B5 ISO/JIS, Oficio e buste DL/C5; Cavo offre A4, A5, B5 ISO, Letter, Legal e Oficio, ma non espone ancora B5 JIS, buste o formati personalizzati. La stampa va comunque validata sul dispositivo reale.

Riferimenti ufficiali: [Guida utente Samsung Xpress SL-M207x (PDF, HP)](http://h10032.www1.hp.com/ctg/Manual/c05790145.pdf), [pagina HP di manuali e guide](https://support.hp.com/it-it/product/setup-user-guides/samsung-xpress-sl-m2070-laser-multifunction-printer-series/16450377) e [specifiche prodotto HP](https://support.hp.com/rs-en/product/product-specs/samsung-xpress-sl-m2070-laser-multifunction-printer-series/model/16450379). Confermare sempre la compatibilità tramite prova fisica sul modello esatto.

Il pulsante secondario **Usa un plugin di stampa Android** apre il servizio di stampa di sistema e mostra i servizi abilitati/installati, compresi Samsung o Xiaomi se presenti e compatibili. Il supporto USB dipende dal plugin: alcuni servizi potrebbero funzionare solo via rete. Il motore M2070 deriva da SpliX 2.0.2 e include un adattatore Android per le pagine generate dall'app. Licenza GPL-2.0-only e attribuzioni sono in `LICENSE` e `app/src/main/cpp/splix/`.

### Sviluppo e stato dei test

Apri il progetto in Android Studio con JDK 17, Android SDK Platform 35, Android NDK 27.3.13750724 e CMake 3.31.5, oppure usa la build automatica GitHub Actions. Dopo aver pubblicato il branch, apri **Actions → Build Android APK** e scarica l'artifact `cavo-debug-apk` (oppure avvia manualmente **Run workflow**). È un APK debug installabile, non una release firmata per Google Play. Il telefono deve supportare USB host/OTG. L'encoder nativo ha superato un test host con job QPDL; la build Android e la stampa fisica su M2070FW restano da verificare.

---

<a id="english"></a>
## English

Cavo is a native, ad-free Android app for printing documents and images over USB OTG. Its short workflow is: connect a printer, choose a file, tap **Print**. It does not copy Noko Print's graphics or code; it uses only the general idea of a direct, interruption-free printing flow. To try the interface without installing the app, open [`preview/index.html`](preview/index.html) or use this session's live preview. The web version simulates connection and printing; it does **not** send data to USB.

### How it works

1. Connect the printer to the phone with a USB OTG cable/adapter and grant Android's USB access request.
2. Tap **Connect printer**, select the device, then run **USB diagnostics**.
3. Review its VID/PID, USB interfaces/endpoints, and IEEE 1284 `CMD` language declaration if provided.
4. Select a PDF or JPEG, PNG, or WebP image. **Automatic** detects the first PDF page size (A4, Letter, or Legal); images and unrecognized sizes default to A4.
5. **Print document** is enabled only when a supported SPL or PCL profile is identified. Unknown protocols are not guessed; use the Android print service or verify the exact model.

### Automatic setup and compatibility

Run **USB diagnostics** after connecting: the app reports VID/PID, interfaces/endpoints, and tries to read the IEEE 1284 Device ID (`MFG`, `MDL`, `CMD`). `CMD` is a printer declaration, not proof a job will print. Direct printing is enabled only for a recognized SPL/QPDL or PCL profile; the Samsung Xpress M2070/M2070FW has a known SPL/QPDL fallback if the query is unavailable. Unknown protocols are not guessed. PCL XL/PS, other Samsung SPL models, and proprietary USB interfaces are not included; validate each exact model with its manual and a physical print test.

The secondary **Use an Android print plugin** button opens the system print UI and lists enabled/installed services, including Samsung or Xiaomi services if present and compatible. USB support depends on each plugin; some may work only over a network. The M2070 engine is based on SpliX 2.0.2 with an Android adapter for app-rendered pages. The project is GPL-2.0-only; see `LICENSE` and `app/src/main/cpp/splix/` for license and attribution.

### Development and test status

Open the project in Android Studio with JDK 17, Android SDK Platform 35, Android NDK 27.3.13750724, and CMake 3.31.5, or use the GitHub Actions build. After pushing the branch, open **Actions → Build Android APK** and download the `cavo-debug-apk` artifact (or run **Run workflow** manually). This is an installable debug APK, not a Google Play-signed release. The phone must support USB host/OTG. The native encoder passed a host smoke test and produced a QPDL test job; the Android build and physical M2070FW print still need verification.

---

<a id="español"></a>
## Español

Cavo es una aplicación nativa de Android, sin anuncios, para imprimir documentos e imágenes por USB OTG. El flujo es sencillo: conecta la impresora, elige un archivo y pulsa **Imprimir**. No copia los gráficos ni el código de Noko Print; solo adopta la idea general de una impresión directa y sin interrupciones. Para probar la interfaz, abre [`preview/index.html`](preview/index.html) o usa la vista previa en directo de esta sesión; la web simula la impresión y **no envía datos por USB**.

### Funcionamiento

1. Conecta la impresora al teléfono con un cable/adaptador USB OTG y concede el acceso USB cuando Android lo solicite.
2. Pulsa **Conectar impresora** y selecciona el dispositivo detectado.
3. Elige un PDF o una imagen JPEG, PNG o WebP.
4. Deja **Automático** para detectar el tamaño de la primera página PDF (A4, Letter o Legal). Para imágenes o tamaños PDF no reconocidos se usa A4. También puedes elegir el papel y el número de copias manualmente.
5. Pulsa **Imprimir documento**. Las páginas se rasterizan en el teléfono y se envían directamente en blanco y negro.

### Configuración automática y compatibilidad

Ejecuta **Diagnóstico USB** tras conectar: muestra VID/PID e interfaces, e intenta leer el Device ID IEEE 1284 (`MFG`, `MDL`, `CMD`). `CMD` es una declaración de la impresora, no una prueba de impresión. La impresión directa solo se habilita para perfiles SPL/QPDL o PCL reconocidos; Samsung Xpress M2070/M2070FW tiene un perfil SPL/QPDL conocido como alternativa si falla la consulta. No se adivinan protocolos desconocidos. PCL XL/PS, otros modelos Samsung SPL e interfaces USB propietarias no están incluidos; valida cada modelo exacto con su manual y una prueba física.

El botón secundario **Usar un plugin de impresión Android** abre el diálogo de impresión del sistema y muestra los servicios habilitados/instalados, incluidos los de Samsung o Xiaomi si están disponibles y son compatibles. El soporte USB depende de cada plugin; algunos solo funcionan por red. El motor M2070 se basa en SpliX 2.0.2 e incorpora un adaptador Android para las páginas generadas por la aplicación. El proyecto utiliza GPL-2.0-only; consulta `LICENSE` y `app/src/main/cpp/splix/` para la licencia y atribuciones.

### Desarrollo y pruebas

Abre el proyecto en Android Studio con JDK 17, Android SDK Platform 35, Android NDK 27.3.13750724 y CMake 3.31.5, o utiliza GitHub Actions. Después de publicar la rama, abre **Actions → Build Android APK** y descarga el artefacto `cavo-debug-apk` (o ejecuta **Run workflow** manualmente). Es un APK debug instalable, no una versión firmada para Google Play. El teléfono debe admitir USB host/OTG. El codificador nativo superó una prueba local y generó un trabajo QPDL; aún falta verificar la compilación Android y la impresión física con una M2070FW.

---

<a id="français"></a>
## Français

Cavo est une application Android native, sans publicité, permettant d'imprimer des documents et des images par USB OTG. Le parcours est volontairement court : connectez l'imprimante, choisissez un fichier et appuyez sur **Imprimer**. L'application ne reprend ni les graphismes ni le code de Noko Print, seulement l'idée générale d'une impression directe sans interruption. Pour tester l'interface, ouvrez [`preview/index.html`](preview/index.html) ou utilisez l'aperçu en direct de cette session ; la page web simule l'impression et **n'envoie aucune donnée à l'USB**.

### Fonctionnement

1. Connectez l'imprimante au téléphone avec un câble/adaptateur USB OTG et autorisez l'accès USB demandé par Android.
2. Appuyez sur **Connecter l'imprimante**, puis choisissez le périphérique détecté.
3. Sélectionnez un PDF ou une image JPEG, PNG ou WebP.
4. Laissez **Automatique** pour détecter le format de la première page PDF (A4, Letter ou Legal). Les images et les formats PDF non reconnus utilisent A4. Le papier et le nombre de copies peuvent aussi être choisis manuellement.
5. Appuyez sur **Imprimer le document**. Les pages sont rasterisées sur le téléphone puis envoyées directement en noir et blanc.

### Configuration automatique et compatibilité

Lancez le **diagnostic USB** après la connexion : l'application affiche VID/PID et interfaces, puis tente de lire l'identifiant IEEE 1284 (`MFG`, `MDL`, `CMD`). `CMD` est une déclaration de l'imprimante, pas une preuve d'impression. L'impression directe n'est activée que pour un profil SPL/QPDL ou PCL reconnu ; Samsung Xpress M2070/M2070FW dispose d'un profil SPL/QPDL connu en repli si la requête échoue. Les protocoles inconnus ne sont pas devinés. PCL XL/PS, les autres modèles Samsung SPL et les interfaces USB propriétaires ne sont pas inclus ; vérifiez chaque modèle exact avec son manuel et un test physique.

Le bouton secondaire **Utiliser un service d'impression Android** ouvre l'interface d'impression du système et affiche les services activés/installés, notamment Samsung ou Xiaomi s'ils sont présents et compatibles. La prise en charge USB dépend de chaque extension ; certaines fonctionnent uniquement en réseau. Le moteur M2070 est basé sur SpliX 2.0.2, avec un adaptateur Android pour les pages générées par l'application. Le projet est sous GPL-2.0-only ; voir `LICENSE` et `app/src/main/cpp/splix/` pour la licence et les attributions.

### Développement et tests

Ouvrez le projet dans Android Studio avec JDK 17, Android SDK Platform 35, Android NDK 27.3.13750724 et CMake 3.31.5, ou utilisez GitHub Actions. Après avoir publié la branche, ouvrez **Actions → Build Android APK** et téléchargez l'artifact `cavo-debug-apk` (ou lancez **Run workflow** manuellement). Il s'agit d'un APK debug installable, pas d'une version signée pour Google Play. Le téléphone doit prendre en charge USB host/OTG. L'encodeur natif a réussi un test local et produit un travail QPDL ; la compilation Android et l'impression réelle avec une M2070FW restent à vérifier.

---

<a id="deutsch"></a>
## Deutsch

Cavo ist eine native, werbefreie Android-App zum Drucken von Dokumenten und Bildern über USB-OTG. Der Ablauf ist bewusst einfach: Drucker verbinden, Datei auswählen und auf **Drucken** tippen. Die App übernimmt weder Grafik noch Code von Noko Print, sondern nur die allgemeine Idee eines direkten Druckablaufs ohne Unterbrechungen. Die Oberfläche lässt sich über [`preview/index.html`](preview/index.html) oder die Live-Vorschau dieser Sitzung testen; das Web-Demo simuliert den Druck und **sendet keine Daten an USB**.

### Bedienung

1. Drucker per USB-OTG-Kabel/Adapter mit dem Telefon verbinden und die Android-Abfrage für den USB-Zugriff bestätigen.
2. Auf **Drucker verbinden** tippen und das erkannte Gerät auswählen.
3. Ein PDF oder ein JPEG-, PNG- oder WebP-Bild auswählen.
4. **Automatisch** erkennt das Papierformat der ersten PDF-Seite (A4, Letter oder Legal). Bilder und nicht erkannte PDF-Formate werden auf A4 gedruckt. Papierformat und Kopienzahl lassen sich auch manuell einstellen.
5. Auf **Dokument drucken** tippen. Die Seiten werden auf dem Telefon gerastert und direkt monochrom an den Drucker gesendet.

### Automatische Einrichtung und Kompatibilität

Führen Sie nach dem Verbinden die **USB-Diagnose** aus: Sie zeigt VID/PID und Schnittstellen an und versucht, die IEEE-1284-Gerätekennung (`MFG`, `MDL`, `CMD`) auszulesen. `CMD` ist eine Druckerangabe, kein Nachweis für einen erfolgreichen Druck. Direktdruck wird nur für erkannte SPL/QPDL- oder PCL-Profile freigegeben; für Samsung Xpress M2070/M2070FW gibt es bei nicht verfügbarer Abfrage ein bekanntes SPL/QPDL-Profil. Unbekannte Protokolle werden nicht geraten. PCL XL/PS, weitere Samsung-SPL-Modelle und proprietäre USB-Schnittstellen sind nicht enthalten; prüfen Sie jedes genaue Modell anhand des Handbuchs und eines physischen Drucktests.

Die zweite Schaltfläche **Android-Druckdienst verwenden** öffnet die System-Druckansicht und zeigt aktivierte/installierte Dienste, darunter Samsung oder Xiaomi, sofern vorhanden und kompatibel. USB-Unterstützung hängt vom jeweiligen Plugin ab; manche funktionieren nur über das Netzwerk. Der M2070-Druckpfad basiert auf SpliX 2.0.2 und enthält einen Android-Adapter für die von der App gerasterten Seiten. Das Projekt steht unter GPL-2.0-only; Lizenz und Hinweise stehen in `LICENSE` und `app/src/main/cpp/splix/`.

### Entwicklung und Tests

Das Projekt in Android Studio mit JDK 17, Android SDK Platform 35, Android NDK 27.3.13750724 und CMake 3.31.5 öffnen oder GitHub Actions verwenden. Nach dem Push des Branches **Actions → Build Android APK** öffnen und das Artifact `cavo-debug-apk` herunterladen (oder **Run workflow** manuell starten). Es ist ein installierbares Debug-APK, keine für Google Play signierte Release-Version. Das Telefon muss USB-Host/OTG unterstützen. Der native Encoder hat einen lokalen Smoke-Test bestanden und einen QPDL-Testauftrag erzeugt; Android-Build und echter Druck mit M2070FW müssen noch geprüft werden.

---

<a id="português"></a>
## Português

Cavo é uma aplicação Android nativa, sem anúncios, para imprimir documentos e imagens por USB OTG. O fluxo é simples: ligue a impressora, escolha um ficheiro e toque em **Imprimir**. A aplicação não copia os gráficos nem o código do Noko Print; aproveita apenas a ideia geral de impressão direta e sem interrupções. Para testar a interface, abra [`preview/index.html`](preview/index.html) ou use a pré-visualização ao vivo desta sessão; a versão web simula a impressão e **não envia dados por USB**.

### Como funciona

1. Ligue a impressora ao telemóvel com um cabo/adaptador USB OTG e autorize o acesso USB quando o Android pedir.
2. Toque em **Ligar impressora** e escolha o dispositivo detetado.
3. Selecione um PDF ou uma imagem JPEG, PNG ou WebP.
4. Deixe **Automático** para detetar o formato da primeira página do PDF (A4, Letter ou Legal). Imagens e formatos PDF não reconhecidos usam A4. Também pode escolher manualmente o papel e o número de cópias.
5. Toque em **Imprimir documento**. As páginas são rasterizadas no telemóvel e enviadas diretamente a preto e branco.

### Configuração automática e compatibilidade

Execute o **Diagnóstico USB** após ligar: a aplicação mostra VID/PID e interfaces e tenta ler o Device ID IEEE 1284 (`MFG`, `MDL`, `CMD`). `CMD` é uma declaração da impressora, não prova que a impressão funcione. A impressão direta só é ativada para perfis SPL/QPDL ou PCL reconhecidos; Samsung Xpress M2070/M2070FW tem um perfil SPL/QPDL conhecido como alternativa se a consulta não estiver disponível. Protocolos desconhecidos não são adivinhados. PCL XL/PS, outros modelos Samsung SPL e interfaces USB proprietárias não estão incluídos; confirme o modelo exato no manual e com um teste físico.

O botão secundário **Usar serviço de impressão Android** abre o painel de impressão do sistema e mostra os serviços ativos/instalados, incluindo Samsung ou Xiaomi se estiverem disponíveis e forem compatíveis. O suporte USB depende de cada plugin; alguns funcionam apenas pela rede. O motor M2070 baseia-se no SpliX 2.0.2 e inclui um adaptador Android para as páginas geradas pela aplicação. O projeto está sob GPL-2.0-only; consulte `LICENSE` e `app/src/main/cpp/splix/` para a licença e atribuições.

### Desenvolvimento e testes

Abra o projeto no Android Studio com JDK 17, Android SDK Platform 35, Android NDK 27.3.13750724 e CMake 3.31.5, ou utilize o GitHub Actions. Depois de publicar o branch, abra **Actions → Build Android APK** e descarregue o artifact `cavo-debug-apk` (ou execute **Run workflow** manualmente). É um APK debug instalável, não uma versão assinada para a Google Play. O telemóvel tem de suportar USB host/OTG. O codificador nativo passou num teste local e gerou um trabalho QPDL; ainda falta validar a compilação Android e a impressão física numa M2070FW.
