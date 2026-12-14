# Cavo — stampa USB semplice per Android

**[Italiano](#italiano) · [English](#english) · [Español](#español) · [Français](#français) · [Deutsch](#deutsch) · [Português](#português)**

<a id="italiano"></a>
## Italiano

Cavo è un'app Android nativa, senza pubblicità, per stampare documenti e immagini via USB OTG. È pensata per rendere semplice il flusso di stampa: collega la stampante, scegli un file e tocca **Stampa**. Il progetto non usa né replica codice o grafica di Noko Print; ne riprende soltanto l'idea generale di un flusso diretto.

Per provare subito l'interfaccia senza installare l'app, apri [`preview/index.html`](preview/index.html) oppure usa l'anteprima live di questa sessione. La versione web simula connessione e stampa; **non invia dati alla porta USB**.

### Come funziona

1. Collega la stampante al telefono con un cavo/adattatore OTG e autorizza l'accesso USB quando Android lo chiede.
2. Tocca **Collega stampante** e seleziona il dispositivo rilevato.
3. Scegli un PDF o un'immagine JPEG, PNG o WebP.
4. Lascia **Automatico** per rilevare il formato della prima pagina PDF (A4, Letter o Legal); per le immagini o i formati PDF non riconosciuti viene usato A4. Se vuoi, scegli carta e numero di copie.
5. Tocca **Stampa documento**. Le pagine vengono rasterizzate sul telefono e inviate direttamente alla stampante in bianco e nero.

### Configurazione automatica e compatibilità

Il profilo viene selezionato in base al nome modello esposto dal dispositivo USB: Samsung Xpress M2070/M2070FW usa il motore SPL/QPDL integrato; gli altri modelli usano il motore PCL raster e devono supportare PCL5e/PCL raster. Il supporto non è universale: SPL per altri modelli Samsung, PCL XL/PS e interfacce USB proprietarie non sono inclusi. La serie HP/Samsung va verificata modello per modello.

Il pulsante secondario **Usa un plugin di stampa Android** apre il servizio di stampa di sistema e mostra i servizi abilitati/installati, compresi Samsung o Xiaomi se presenti e compatibili. Il supporto USB dipende dal plugin: alcuni servizi potrebbero funzionare solo via rete. Il motore M2070 deriva da SpliX 2.0.2 e include un adattatore Android per le pagine generate dall'app. Licenza GPL-2.0-only e attribuzioni sono in `LICENSE` e `app/src/main/cpp/splix/`.

### Sviluppo e stato dei test

Apri il progetto in Android Studio con JDK 17, Android SDK Platform 35, Android NDK 27.3.13750724 e CMake 3.31.5, oppure usa la build automatica GitHub Actions. Dopo aver pubblicato il branch, apri **Actions → Build Android APK** e scarica l'artifact `cavo-debug-apk` (oppure avvia manualmente **Run workflow**). È un APK debug installabile, non una release firmata per Google Play. Il telefono deve supportare USB host/OTG. L'encoder nativo ha superato un test host con job QPDL; la build Android e la stampa fisica su M2070FW restano da verificare.

---

<a id="english"></a>
## English

Cavo is a native, ad-free Android app for printing documents and images over USB OTG. Its short workflow is: connect a printer, choose a file, tap **Print**. It does not copy Noko Print's graphics or code; it uses only the general idea of a direct, interruption-free printing flow. To try the interface without installing the app, open [`preview/index.html`](preview/index.html) or use this session's live preview. The web version simulates connection and printing; it does **not** send data to USB.

### How it works

1. Connect the printer to the phone with a USB OTG cable/adapter and grant Android's USB access request.
2. Tap **Connect printer** and choose the detected device.
3. Select a PDF or a JPEG, PNG, or WebP image.
4. Leave **Automatic** to detect the first PDF page's paper size (A4, Letter, or Legal). Images and unrecognized PDF sizes default to A4. Paper size and copy count can also be selected manually.
5. Tap **Print document**. Pages are rasterized on the phone and sent directly to the printer in monochrome.

### Automatic setup and compatibility

The app selects a print engine from the model name reported over USB: Samsung Xpress M2070/M2070FW uses the bundled SPL/QPDL engine; other models use the PCL raster engine and must support PCL5e/PCL raster. Compatibility is not universal: SPL for other Samsung models, PCL XL/PS, and proprietary USB interfaces are not included. Check HP/Samsung compatibility by exact model.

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

La aplicación selecciona el motor según el nombre de modelo comunicado por USB: Samsung Xpress M2070/M2070FW utiliza el motor SPL/QPDL incluido; los demás modelos usan el motor PCL raster y deben admitir PCL5e/PCL raster. La compatibilidad no es universal: no se incluye SPL para otros modelos Samsung, PCL XL/PS ni interfaces USB propietarias. Comprueba cada modelo HP/Samsung por separado.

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

L'application choisit le moteur selon le nom de modèle déclaré par USB : Samsung Xpress M2070/M2070FW utilise le moteur SPL/QPDL intégré ; les autres modèles utilisent le moteur raster PCL et doivent prendre en charge PCL5e/PCL raster. La compatibilité n'est pas universelle : SPL pour les autres Samsung, PCL XL/PS et les interfaces USB propriétaires ne sont pas inclus. Vérifiez chaque modèle HP/Samsung séparément.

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

Die App wählt den Druckpfad anhand des vom USB-Gerät gemeldeten Modellnamens: Samsung Xpress M2070/M2070FW verwendet den integrierten SPL/QPDL-Treiber; andere Modelle verwenden den PCL-Rasterpfad und müssen PCL5e/PCL-Raster unterstützen. Die Kompatibilität ist nicht universell: SPL für weitere Samsung-Modelle, PCL XL/PS und proprietäre USB-Schnittstellen sind nicht enthalten. Bitte jedes HP-/Samsung-Modell einzeln prüfen.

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

A aplicação escolhe o motor com base no nome do modelo comunicado por USB: Samsung Xpress M2070/M2070FW usa o motor SPL/QPDL incluído; os outros modelos usam o motor raster PCL e têm de suportar PCL5e/PCL raster. A compatibilidade não é universal: SPL para outros modelos Samsung, PCL XL/PS e interfaces USB proprietárias não estão incluídos. Confirme cada modelo HP/Samsung separadamente.

O botão secundário **Usar serviço de impressão Android** abre o painel de impressão do sistema e mostra os serviços ativos/instalados, incluindo Samsung ou Xiaomi se estiverem disponíveis e forem compatíveis. O suporte USB depende de cada plugin; alguns funcionam apenas pela rede. O motor M2070 baseia-se no SpliX 2.0.2 e inclui um adaptador Android para as páginas geradas pela aplicação. O projeto está sob GPL-2.0-only; consulte `LICENSE` e `app/src/main/cpp/splix/` para a licença e atribuições.

### Desenvolvimento e testes

Abra o projeto no Android Studio com JDK 17, Android SDK Platform 35, Android NDK 27.3.13750724 e CMake 3.31.5, ou utilize o GitHub Actions. Depois de publicar o branch, abra **Actions → Build Android APK** e descarregue o artifact `cavo-debug-apk` (ou execute **Run workflow** manualmente). É um APK debug instalável, não uma versão assinada para a Google Play. O telemóvel tem de suportar USB host/OTG. O codificador nativo passou num teste local e gerou um trabalho QPDL; ainda falta validar a compilação Android e a impressão física numa M2070FW.
