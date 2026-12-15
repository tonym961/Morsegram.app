# Morsegram — inventario delle patch sull'upstream

Fork sottile di [DrKLO/Telegram](https://github.com/DrKLO/Telegram) (GPL-2.0-or-later). Base: `upstream/13.4.6-7421` (commit 4a0740dc2, 08/12/2026; portata dalla 13.0.2-7175, commit f32ffeec, con un merge il 15/12/2026 per la 0.1.17 — vedi «Rebase 13.0.2 → 13.4.6»). Branch di lavoro: `morsegram`.

## Mission di prodotto (Tony, 19/10/2026)
1. **Velocissimo** — avvio e scorrimento senza attese; niente feed/commerce/AI a rallentare.
2. **Pin illimitati** — pinna tutte le chat che vuoi (pin locali, oltre il limite server di 5/10).
3. **Focus privacy** — zero telemetria propria, tutto on-device; MAI ghost mode / manomissione di spunte, online, 'sta scrivendo' (ToS 1.4).
4. **Chat nascoste** — chat protette da PIN + biometria, notifiche mascherate (niente mittente/testo) per quelle chat.
5. **Trascrizione vocali** — convertitore voce→testo on-device (Android SpeechRecognizer offline con audio da file su API 33+), senza Premium e senza server terzi.
6. **Super ottimizzato per i foldable** — due pannelli sullo schermo interno (lista + chat), continuità aprendo/chiudendo, postura tabletop/book (Jetpack WindowManager), cerniera rispettata.
7. **Funziona anche su Wear OS (app propria, TDLib) e Android Auto** — vedi ../WEAR-AUTO.md.
8. **Modalità aereo in-app** — un toggle che sospende la connettività dell'app (niente rete, niente notifiche) senza toccare quella del telefono; al ritorno online le letture in sospeso si sincronizzano come in upstream. NON è un ghost mode: non sopprime né ritarda artificialmente le spunte (ToS 1.4).

Ogni mission è una feature cliente-side compatibile con i Termini API; il costo vero è il perimetro di patch sui file caldi (DialogsActivity, ChatActivity, LaunchActivity, NotificationsController): va misurato a ogni rebase.

## Regola del perimetro
- Ogni modifica a un file upstream è racchiusa tra marcatori `<morsegram> … </morsegram>` (commento del linguaggio del file), così resta greppabile dopo un drop upstream di 300 file.
- Budget: **≤ 36 file upstream / ≤ 300 righe cambiate** (tetto alzato esplicitamente il 21/10/2026, vedi sotto; v1 era ≤ 22 file / ≤ 150 righe). Formula (esclude le nostre risorse, questo file, i placeholder Firebase, i moduli nostri Wear/CarLabs/Baseline e i file nostri aggiunti alla radice; il package `it.iotatec.morsegram` è untracked finché non viene committato, poi va escluso esplicitamente):
  `git diff --numstat --diff-filter=M 4a0740dc2 -- . ':!MORSEGRAM.md' ':!TMessagesProj_App/src/main/res' ':!**/google-services.json' ':!TMessagesProj_Wear' ':!TMessagesProj_CarLabs' ':!TMessagesProj_Baseline' ':!TMessagesProj/src/main/java/it' ':!TMessagesProj_App/src/main/java/it' ':!README.md' ':!BUILD-upstream.md' ':!.gitignore' ':!docs' ':!dist' ':!Tools'`
  (`--diff-filter=M`: contano i file upstream **modificati**, non i nostri file nuovi; senza quel filtro la formula v1 conta anche `docs/`, `dist/`, `Tools/` e dà 91 file, ed è il motivo per cui la riga "26 file" di ieri non si riproduce più.)
  Stato al **21/10/2026** (S0 aereo + S1 pin locali + S2 velocissimo A + S3 foldable + S6 chat nascoste + S4 trascrizione + S5 baseline profile + 0.1.4 assistente/vetro/vocali): **35 file, +257 / −45 righe**, di cui 28 file di codice con **78 righe marcate** (`grep -c '<morsegram>'` su `*/java/org/telegram/**` + `ApplicationLoaderImpl`) e 7 file di build/manifest (`TMessagesProj/build.gradle`, `TMessagesProj/src/main/AndroidManifest.xml`, `TMessagesProj_App/build.gradle`, `TMessagesProj_App/src/main/AndroidManifest.xml`, `build.gradle`, `settings.gradle`, `gradle.properties`). Le +90 righe del manifest dell'app sono dichiarazioni di componenti **nostri** (widget, tile, receiver), non patch su logica upstream.
  Ingressi nuovi del giro 0.1.4, con la motivazione di ciascuno:
  - `ui/MainTabsActivity.java` **+1 riga modificata** (:366): il provider del fondo della barra a quattro voci avvolto da `MorsegramGlass.mainTabs(...)`. Tutta la logica sta nel nostro file; senza questa riga i testi della barra restano illeggibili con i temi Morsegram. Ancoraggio distintivo (`iBlur3FactoryGlass.create(tabsView, …)`).
  - `ui/Components/ChatActivityEnterView.java` **+1 riga** (:3112): blocco della modalità di registrazione. Risolve un fastidio quotidiano di chi registra molti vocali; la guardia è stretta a `sendVoiceEnabled && sendRoundEnabled`, così dove i vocali sono vietati il tocco ricade sul `needShowMediaBanHint()` di upstream.
  - `TMessagesProj/src/main/AndroidManifest.xml` **1 riga upstream estesa** (:89): `tools:overrideLibrary` con `com.google.mlkit.genai.prompt` e `.genai.common`. Obbligata: il modulo sta a minSdk 24, la libreria dichiara 26 e senza quei due nomi il merger del manifest **non passa**.
  - `ui/ProfileActivity.java` **da 1 a 8 righe** (riga "Morsegram" nelle Impostazioni di Telegram): è l'unica voce del giro il cui valore è discutibile — dà una SECONDA via a una pagina che si apre già dal menu `⋯` della lista chat. **Decisione 21/10/2026: si tengono**, con i due controlli di rebase del punto 14 della checklist (due righe stanno in liste chiuse di posizioni e si rompono in silenzio). Non si aggiungono le due righe ulteriori già valutate e respinte (`SearchAdapter.searchArray`, `DiffCallback.fillPositions`).
  Oltre 50 file o 800 righe si tolgono feature, non si spinge.
- Tutto ciò che è nostro e nuovo vive fuori dai file upstream: risorse in `TMessagesProj_App/src/main/res/`, codice in `TMessagesProj/src/main/java/it/iotatec/morsegram/**` (modulo libreria: può referenziare `org.telegram.*`, non vede `R` del modulo app).
- Rebase: `git rebase --onto upstream/<nuovo> upstream/<vecchio> morsegram`, poi ricontare il budget.

## Patch v1 (righe 1-12: identità, Auto, Wear; 13-17: S0 modalità aereo; 18-21: S1 pin locali; 22-25: S2 velocissimo A; 26-41: S6 chat nascoste; 42-43: S4 trascrizione on-device; 44-46: S5 baseline profile; S3 foldable: righe da aggiungere dall'agente fold — `AndroidUtilities.getTabletLeftFragmentSize`, `LaunchActivity` ×4 (`FoldLayout.twoPanes` ×3, `FoldContinuity.capture/restore`), `TMessagesProj/build.gradle` dipendenza `androidx.window:window-java`)
| # | File upstream | Cosa | Perché |
|---|---|---|---|
| 1 | `gradle.properties` | `APP_PACKAGE=it.morsegram.app` | applicationId proprio (debug: `.beta`) |
| 2 | `TMessagesProj_App/build.gradle` (2 righe) | `storeFile` da `RELEASE_STORE_FILE` in `~/.gradle/gradle.properties`, fallback al keystore dummy upstream | keystore e password fuori dal repo pubblico |
| 3 | `settings.gradle` | tolti `AppHuawei`, `AppHockeyApp`, `AppStandalone` | non servono a Play; meno config |
| 4 | `TMessagesProj/build.gradle` (defaultConfig) | `buildConfigField APP_ID/APP_HASH` da `MORSEGRAM_APP_ID`/`MORSEGRAM_APP_HASH` (proprietà Gradle utente), default = valori di test upstream | api_id segreto fuori dal repo; ToS 2.1 |
| 5 | `BuildVars.java` | `APP_ID/APP_HASH = BuildConfig.*`; `CHECK_UPDATES=false`; `SAFETYNET_KEY=""`; `PLAYSTORE_APP_URL` nostro; `IS_BILLING_UNAVAILABLE=true`; `SUPPORTS_PASSKEYS=false` | fork: niente update check ufficiali, niente SafetyNet con chiave altrui, zero IAP (store Premium/Stars non disponibili ai terzi), passkey da verificare |
| 7 | `TMessagesProj_App/src/main/AndroidManifest.xml` (+7 righe) | meta-data `com.google.android.gms.car.application` → `@xml/morsegram_auto_desc` (nostro, solo `notification`) + guard `tools:node="remove"` su `TelegramCarAppService` e `minCarApiLevel` | Android Auto via notifiche (unico percorso GA su Play); upstream tiene la sua dichiarazione commentata dal 12.7.0; il templated (Car App Library) è labs e respinto in produzione — vedi ../WEAR-AUTO.md |
| 8 | `NotificationsController.java` (+1 riga) | `wearableExtender.addAction(readAction)` | "Segna come letto" anche sull'orologio Wear OS (DrKLO PR #2196) |
| 6 | `TMessagesProj/google-services.json`, `TMessagesProj_App/google-services.json` | placeholder con i package Morsegram (+ org.telegram.messenger per il namespace della libreria) | il plugin google-services pretende un client con il package; **da sostituire col file Firebase reale** |
| 9 | `settings.gradle` (+7 righe) | `include ':TMessagesProj_CarLabs'` solo se la proprietà Gradle `MORSEGRAM_CAR_LABS` è presente e ≠ `false` | Android Auto labs opt-in: il modulo templated non entra mai in una build normale — vedi "Android Auto labs" |
| 10 | `TMessagesProj_App/build.gradle` (+17 righe) | `morsegramCarLabs = findProject(':TMessagesProj_CarLabs') != null` → `implementation project(':TMessagesProj_CarLabs')` e `manifestPlaceholders[morsegramAutoDesc]` = `morsegram_auto_desc` / `morsegram_auto_desc_labs` | unica fonte di verità = settings.gradle; il descriptor con `template` esce solo insieme al modulo |
| 11 | `TMessagesProj_App/src/main/AndroidManifest.xml` (2 righe modificate, +7 righe di commento) | resource `@xml/${morsegramAutoDesc}`; guard `minCarApiLevel` con nome `${morsegramMinCarApiLevelGuard}` | il merger abbina il `remove` per nome: senza placeholder il guard cancellerebbe anche il `minCarApiLevel=7` del modulo labs (`tools:selector` scartato: lascia un meta-data vuoto nel manifest fuso) |
| 12 | `build.gradle` (radice, 2 righe) + `settings.gradle` (`include ':TMessagesProj_Wear'`) | Kotlin `2.3.21` (upstream 2.1.0) + `compose-compiler-gradle-plugin` | modulo Wear OS in Compose — vedi ../WEAR-AUTO.md |
| 13 | `TMessagesProj/build.gradle` (+1 riga nel blocco api_id) | `buildConfigField "boolean" MORSEGRAM_PERF` da `-PMORSEGRAM_PERF` (default `on`) | gate compile-time `MorsegramGates` (costanti `static final`, R8 elimina i rami morti); `-PMORSEGRAM_PERF=off` = build A/B per le misure |
| 14 | `ApplicationLoader.java` (+1 riga, :604) | `if (AirplaneMode.isOn()) return false;` come **prima** istruzione di `isNetworkOnline()` | modalità aereo: unico oracolo rete, letto da `ConnectionsManager.checkConnection()` (:641 → `native_setNetworkAvailable`), `native_init` (:691) e dal fallback DNS (:878) |
| 15 | `LaunchActivity.java` (+1 riga, :8220) | nel ramo `ConnectionStateWaitingForNetwork` di `updateCurrentConnectionState`: `title="MorsegramAirplaneMode"`, `titleId=0`, `action=AirplaneMode.askTurnOff(this)`, `AirplaneMode.syncIndicator()` | titolo "Modalità aereo" al posto di "In attesa della rete…", tap = conferma e disattiva; `ActionBar` risolve la chiave con `LocaleController.getString(title, 0)` → `localization_*.bin`; `action` è riassegnata solo nel ramo Connecting |
| 16 | `TMessagesProj_App/src/main/java/org/telegram/messenger/ApplicationLoaderImpl.java` (+4 righe) | override one-line con FQN (niente import): `onCreate` → `MorsegramApp.onCreate(this, R.drawable.morsegram_airplane, morsegram_logo, morsegram_pin_local, morsegram_hide, morsegram_unhide, morsegram_lock)` (7 argomenti da S6); `addItemOptions` → `MorsegramApp.addItemOptions`; `consumePush` → `return AirplaneMode.isOn()`; `onResume` → `MorsegramApp.onResume()` | unico bootstrap Morsegram: gli id drawable del modulo app entrano nella libreria solo da qui (vietato `getIdentifier`); extension point upstream già esistenti (`DialogsActivity:13736`, `PushListenerController:159`, `LaunchActivity:7051`) |
| 17 | `TMessagesProj_App/src/main/AndroidManifest.xml` (+7 righe, secondo blocco) | `<service it.iotatec.morsegram.AirplaneTileService>` (`QS_TILE`, `BIND_QUICK_SETTINGS_TILE`, `TOGGLEABLE_TILE`, icona `morsegram_airplane`, label `@string/morsegram_tile_label`) + `<receiver it.iotatec.morsegram.AirplaneReceiver exported=false>` | tile Quick Settings passiva e azione "Disattiva" della notifica persistente della modalità aereo |
| 18 | `MessagesController.java` (+2 righe, :1460-1461) | in `dialogComparator`, dopo il blocco dei pin server e prima del confronto per data: `MorsegramDialogs.compare(currentAccount, d1, d2)`, se `!= 0` ritorna | pin locali (poi chat nascoste): un solo comparatore ordina `allDialogs` e `sortDialogs()` copia l'ordine in `dialogsByFolder`/`dialogsForward`… |
| 19 | `DialogsAdapter.java` (1 riga modificata, :369) | `ItemInternal.pinned = dialog.pinned \|\| MorsegramDialogs.isLocalPinGlyph(currentAccount, dialog)` | DiffUtil (`areItemsTheSame` confronta `pinned`) ribinda la cella al toggle del pin locale |
| 20 | `DialogCell.java` (2 righe modificate, :3316 e :4171) | `drawPin` anche per i pin locali; in `onDraw` il drawable del pin è `LocalPins.glyph()` (push_pin ambra) se il pin è locale | pill e glifo anche per i pin locali, distinguibili dal pin server grigio pieno |
| 21 | `DialogsActivity.java` (+4 righe, :4010 / :6747 / :8772 / :9246) | handler `id == LocalPins.ACTION_ID` nell'action mode; `LocalPins.actionModeItem(otherItem, …)` nell'overflow ⋯ (usa `setSubMenuDelegate`); `LocalPins.previewMenuItem(…)` nel menu anteprima long-press; `LocalPins.pinSelected(…)` prima di `LimitReachedBottomSheet.TYPE_PIN_DIALOGS` | entry point UX dei pin locali: overflow multi-selezione (unico disponibile su tablet/Fold aperto), anteprima (Fold chiuso), limite server raggiunto → pin locale + bulletin invece del paywall Premium (copre pinItem, pin2Item e swipe-to-pin) |
| 22 | `MediaDataController.java` (+2 righe, :2677 / :2710) | prima istruzione di `checkPremiumGiftStickers()` e `checkTonGiftStickers()`: `if (MorsegramGates.GIFTS_HIDDEN) return;` | unico lavoro Stars/regali raggiunto da `checkAllMedia` (:8789-8790) a ogni apertura della lista chat: −2 `messages.getStickerSet` + `processLoadedDiceStickers`. Effetto solo locale: le action cell dei messaggi regalo (`ChatActionCell` :924-931) chiamano il check e ritornano senza lo sticker animato del pack |
| 23 | `ImageLoader.java` (1 riga modificata, :2082) | `cacheSize = DEBUG_MODE ? 1 : MorsegramPerf.imageCacheBytes(memoryClass, maxSize)` | cache bitmap su `getLargeMemoryClass()/8` (l'app ha `largeHeap=true`, manifest upstream :103), pavimento = formula upstream `min(maxSize, memoryClass/7)` (≤ 30 MB), tetto 96 MB; low-RAM o `-PMORSEGRAM_PERF=off` = upstream identico |
| 24 | `BuildVars.java` (1 riga modificata, :65) | `useInvoiceBilling()` = `IS_BILLING_UNAVAILABLE \|\| …` (file già in patch 5) | `BillingController.startConnection` (:150) non binda Play Billing al cold start (`ApplicationLoader.postInitApplication` :275); tutta la UI Premium prende coerentemente il percorso invoice, lo stesso della build standalone upstream. Policy zero-IAP, quindi NON gated da `MORSEGRAM_PERF` |
| 25 | `TMessagesProj_App/src/main/AndroidManifest.xml` (+12 righe, terzo blocco) | `<profileable android:shell="true" tools:targetApi="29"/>`; `androidx.startup.InitializationProvider` `tools:node="merge"` con meta-data `EmojiCompatInitializer` `tools:node="remove"`; `MlKitInitProvider` `tools:node="remove"` | profilazione da shell anche in release (Perfetto/simpleperf callstack, ammesso da Play); due ContentProvider in meno al process start: EmojiCompat è peso morto (Telegram ha il proprio renderer emoji, zero riferimenti in TMessagesProj), ML Kit viene inizializzato da `StartupReporter` 1,5 s dopo il primo resume. `FirebaseInitProvider`, `ProcessLifecycleInitializer`, `ProfileInstallerInitializer` restano |
| 26 | `MessagesController.java` (+1 riga, :22447, hook H1) | loop principale di `sortDialogs`, subito dopo `TLRPC.Dialog d = allDialogs.get(a);`: `if (MorsegramDialogs.hide(currentAccount, this, d, a)) continue;` | chat nascoste fuori da `dialogsByFolder`/community/`dialogsForward`/`dialogsServerOnly`/users/groups/channels/`dialogsForBlock` e da `unreadUnmutedDialogs`; accumulate in `HiddenChats.hidden[]` (mai in `dialogsByFolder`: `ChatPullingDownDrawable` ne itera le chiavi), `a == 0` = inizio pass. Prima di tutto il resto del loop, incluso il `continue` per `dialogsLoadedTillDate` |
| 27 | `MessagesController.java` (+1 riga, :1311, H2) | prima istruzione di `DialogFilter.includesDialog(accountInstance, dialogId, d)`: `return false` se `MorsegramDialogs.isHidden(account, d.id)` (l'overload a 2 argomenti delega a questo) | cartelle: `sortDialogs` (liste per filtro), `getDialogsForFilter`, `MainTabsActivity`, `FiltersListBottomSheet`, `DialogCellTags`, `UsersSelectActivity`; `d.id` perché `dialogId` è lo user id per le segrete |
| 28 | `MessagesController.java` (+1 riga, :9645, H3) | prima istruzione di `getAllDialogs()`: se `hasHidden` ritorna `MorsegramDialogs.visible(currentAccount, allDialogs)` (copia filtrata con cache per pass, `add()` inoltrato alla lista viva per `DialogsSearchAdapter:1049`) | `ShareAlert`, `QuickShareSelectorOverlayLayout`, `MentionsAdapter`, `GroupCreateActivity`, `UsersSelectActivity`, `MultiContactsSelectorBottomSheet`, `GroupCallActivity`, `MainTabsActivity`, `DialogsChannelsAdapter`, `BoostRepository`, `StoryPrivacyBottomSheet`, `TelegramMediaSession`, `DialogsActivity:3716`. `allDialogs` resta la lista viva (nessun chiamante in `ui/` fa `remove/clear` sulla copia) |
| 29 | `MessagesController.java` (2 righe modificate, :17205 / :17451, aggiunte dalla review S6) | in `reorderPinnedDialogs` (ramo `order == null`) e nel loop di riallineamento di `loadPinnedDialogs`: `dialogs = MorsegramDialogs.pinnedSource(currentAccount, this, folderId)` al posto di `getDialogs(folderId)` = lista viva se nessuna chat nascosta è pinnata in quel folder, altrimenti copia ordinata da `sortDialogsList` con le nascoste pinnate al loro `pinnedNum` | **ToS 1.4**: `messages.reorderPinnedDialogs` parte con `force=true` dopo ogni pin/unpin/riordino dalla lista (`DialogsActivity` :8759/:9095/:9518): senza l'hook il server toglieva il pin a ogni chat nascosta pinnata; il secondo punto azzera anche i pin nascosti tolti da un'altra sessione (altrimenti il riordino successivo li ripinnerebbe). In entrambi i punti upstream itera soltanto (nessuna `remove` sulla lista) |
| 30 | `NotificationsController.java` (+1 riga, :4958, H5) | in `NotificationHolder.call()`, nel `try` prima di `notificationManager.notify(id, notification.build())`: `MorsegramNotifications.mask(currentAccount, notification, story ? storyPushMessages.stream().anyMatch(s -> isHidden(s.dialogId)) : isHidden(dialogId))` | notifica per chat/storia nascosta = titolo `AppName`, testo `MorsegramNewMessage`, niente `MessagingStyle`/persone/avatar/azioni/`RemoteInput`/bolla/shortcut/locus; restano gruppo, sortKey, canale, `contentIntent` upstream (tap → chat → gate H4 → lucchetto) e bridge Wear (`bridgeTag` senza azioni). `stream()` ok: minSdk 23 + desugaring, già usato in upstream |
| 31 | `NotificationsController.java` (+1 riga, :4889, H5s) | in `showExtraNotifications` prima di `Notification mainNotification = notificationBuilder.build();`: `MorsegramNotifications.maskSummary(currentAccount, pushDialogs, notificationBuilder)` | riepilogo (SDK ≤ 27 o più chat) con almeno una chat nascosta tra `pushDialogs`: titolo `AppName`, niente avatar/persone/azioni; le righe `InboxStyle` sono già mascherate dalla 32 |
| 32 | `NotificationsController.java` (+1 riga, :2544, H6) | prima istruzione di `getStringForMessage`: ritorna `MorsegramNotifications.maskedText()` se il messaggio è di una chat nascosta (`text[0]`/`preview` non impostati: i chiamanti :4355/:4384 li usano solo per togliere `name: ` dal testo, no-op sul testo mascherato) | righe del riepilogo, testo Samsung, story push, popup legacy |
| 33 | `NotificationsController.java` (+1 riga, :3658, H5c) | in `createNotificationShortcut`, dopo il gate unsupported/canale e prima del `try`: `return null` se la chat è nascosta (il chiamante :5800 gestisce già il `null`) | nessuno shortcut conversazione/bolla con nome e avatar reali per le chat nascoste |
| 34 | `MessagesStorage.java` (+1 riga, :2783, H8) | in `calcUnreadCounters`, dopo `long did = cursor.longValue(0);`: `continue` se nascosta | contatori tab Chat/cartelle/archivio/badge account senza chat nascoste (`mainUnreadCount`, `filter.unreadCount`); refresh da `HiddenChats.commit` via `resetAllUnreadCounters(false)` sulla storageQueue |
| 35 | `MessagesStorage.java` (+1 riga, :18497, H9) | in `localSearch`, dopo `DialogSearchResult dialogSearchResult = searchResults.get(a);`: `continue` se `MorsegramDialogs.isHiddenPeer(currentAccount, dialogSearchResult.object)` (User/Chat/EncryptedChat/Dialog) | ricerca locale chat: `DialogsSearchAdapter`, `FilteredSearchView`, `ChatAttachAlertDocumentLayout` |
| 36 | `DialogsSearchAdapter.java` (+1 riga, :631, H10) | nel loop della risposta `messages.searchGlobal`, prima di `MessageObject msg = messageObjects.get(a);`: `continue` se `did` nascosto | messaggi di chat nascoste fuori dalla ricerca globale (la request parte identica, filtro solo sui risultati mostrati) |
| 37 | `FilteredSearchView.java` (+1 riga, :705, H11) | nel loop `searchGlobal`, dopo `new MessageObject(...)`: `continue` se `messageObject.getDialogId()` è nascosto | media/link/file/musica di chat nascoste fuori dai tab di ricerca |
| 38 | `ChatActivity.java` (+1 riga, :2717, H4) | prima istruzione di `onFragmentCreate`: `if (HiddenGate.intercept(this, arguments)) return false;` (solo `chatMode == 0`) | chat nascosta con sezione bloccata: nessun fragment e nessun I/O; `HiddenLock.authenticate` e poi la **stessa** `ChatActivity` con copia degli stessi argomenti (letture, typing, online identici). Copre lista, ricerca, profilo, link t.me, tap notifica, bolla, anteprima, picker. Sbloccata → `FLAG_SECURE` e `false` |
| 39 | `TopicsFragment.java` (+1 riga, :2690, H4b) | prima istruzione di `onFragmentCreate`, prima di `loadFullChat`: `HiddenGate.interceptTopics(this, arguments)` → ripresenta via `TopicsFragment.getTopicsOrChat(fragment, copia)` | i forum si aprono qui, non in `ChatActivity`; `channels.getFullChannel` parte dopo lo sblocco come per un forum normale |
| 40 | `ProfileActivity.java` (+1 riga, :2092, H12) | prima istruzione di `onFragmentCreate`: `HiddenGate.interceptProfile(this, arguments)` | profilo di una chat nascosta dietro il lucchetto (Contatti, membri di un gruppo, link, gruppi in comune) |
| 41 | `TMessagesProj_App/src/main/java/org/telegram/messenger/ApplicationLoaderImpl.java` (riga 16 modificata) | `MorsegramApp.onCreate` riceve anche `R.drawable.morsegram_hide / morsegram_unhide / morsegram_lock`; `MorsegramApp.onCreate` registra `HiddenLock.install(app)` (auto-lock) e `HiddenLockSheet.install()` (presenter sblocco/setup PIN) | 0 nuove righe upstream: le voci menu di S6 passano dalle 3 righe S1 di `DialogsActivity` (patch 21) tramite `LocalPins.previewMenuItem/actionModeItem` → `MorsegramMenu`, e la voce "Chat nascoste" dal `⋯` tramite `addItemOptions` (patch 16) |
| 42 | `TranscribeButton.java` (+3 righe, :664 / :688 / :842) | `isTranscribing`: primo termine dell'espressione `LocalTranscriber.isTranscribing(messageObject) \|\|`; `transcribePressed`, ramo `} else {` di rete, prima del `LOGS_ENABLED`/`new TLRPC.TL_messages_transcribeAudio()`: `if (LocalTranscriber.start(messageObject, delegate)) return;`; `isFreeTranscribeInChat` dopo il null check: `if (LocalTranscriber.canTranscribe(messageObject)) return true;` | trascrizione on-device (mission 5): bottone visibile e trial "aperto" per i non-Premium senza lucchetto/bulletin Premium (`canTranscribeTrial`/`showTranscribeLock` passano da `isFreeTranscribeInChat`), motore locale al posto della request server (Premium in modalità AUTO: `canTranscribe` è `false` → upstream intatto), spinner e bolla aperta durante il lavoro (`MessageObject.isVoiceTranscriptionOpen` richiede `final \|\| isTranscribing`) |
| 43 | `TMessagesProj_App/src/main/AndroidManifest.xml` (+1 riga, livello `<manifest>`, prima di `<application>`) | `<queries><intent><action android:name="android.speech.RecognitionService"/></intent></queries>` | package visibility (target ≥ 30) per `SpeechRecognizer.isOnDeviceRecognitionAvailable`/`isRecognitionAvailable`/`checkRecognitionSupport`; il merger la unisce alle `<queries>` della libreria (:89) |
| 44 | `TMessagesProj_App/build.gradle` (+4 righe) | `apply plugin: 'androidx.baselineprofile'`; `implementation 'androidx.profileinstaller:profileinstaller:1.4.1'`; nel `variantFilter` prima del filtro upstream: `if (variant.buildType.name in ["nonMinifiedRelease", "benchmarkRelease"]) return`; one-liner `baselineProfile { mergeIntoMain; saveInSrc; automaticGenerationDuringBuild = false; dexLayoutOptimization; variants { afatRelease { from(project(':TMessagesProj_Baseline')) } } }` prima di `apply plugin: 'com.google.gms.google-services'` | velocissimo B (S5): profilo committato in `src/main/generated/baselineProfiles`, mai generato in build; il plugin registra callback per ogni variante dei build type che crea e fallisce a configurazione se `bundleAfat*` vengono filtrate; producer solo su `afatRelease` (la forma globale `baselineProfile project(…)` rompe `mergeBaselineProfile` su standalone/bundle) |
| 45 | `settings.gradle` (+1 riga, dentro il blocco `<morsegram>` esistente) | `include ':TMessagesProj_Baseline'` | modulo `com.android.test` del baseline profile / macrobenchmark |
| 46 | `build.gradle` (radice, +1 riga) | `classpath "androidx.benchmark:benchmark-baseline-profile-gradle-plugin:1.5.0"` | plugin `androidx.baselineprofile` per app e modulo test (min AGP 8.0, testato fino a 9.x) |

Non modificati di proposito: `GOOGLE_AUTH_CLIENT_ID` (vuoto farebbe crashare `requestIdToken` nel login con Google), `USE_CLOUD_STRINGS`, hash SMS (solo app ufficiali), account type `org.telegram.messenger` del sync adapter contatti (vedi TODO).

## Risorse nostre (nessun file upstream toccato)
- `TMessagesProj_App/src/main/res/values*/strings.xml` — `AppName=Morsegram`, `AppNameBeta=Morsegram Beta` per la locale di default e le 9 locale in cui upstream ridefinisce `AppName` (ar, de, it, es, ko, nl, pt-rBR, ru, uk). Il modulo app vince sulla libreria in fase di merge. Nota: `TMessagesProj_App/build.gradle` ha `localeFilters += ["zz"]`, quindi oggi le risorse localizzate Android vengono comunque scartate dall'APK (Telegram usa i propri language pack); i file per locale restano come assicurazione se upstream togliesse il filtro. I testi in-app che citano `AppName` possono arrivare dal language pack cloud di Telegram e dire "Telegram": accettabile (usiamo le API Telegram), la ToS 2.3 riguarda solo il titolo dell'app.
- **Stringhe Morsegram** (vincolante): tutte le chiavi con prefisso `Morsegram` stanno in `values/strings.xml` (inglese, default) **e** in `values-it/strings.xml` (98 chiavi al 20/10/2026 dopo S6 + S4: le 24 `MorsegramSettingsVoice`/`MorsegramVoice*` della trascrizione, set identico; verificato: ogni chiave usata nel codice esiste in entrambi, `MorsegramAutoLockInfo`, `MorsegramSettingsVoice`, `MorsegramVoiceMode`, `MorsegramVoiceLanguage`, `MorsegramVoiceAllowSystem[Info]`, `MorsegramVoiceStatus`, `MorsegramVoiceInfo` sono definite per la pagina impostazioni, ancora da cablare). `TelegramStringsTask` (buildSrc) raccoglie solo i file chiamati `strings.xml` di `values/` e `values-*/` dei due moduli e li impacchetta in `assets/localization_<lingua>.bin`; il codice libreria le legge **per chiave** con `LocaleController.getString("MorsegramKey")` / `formatString("MorsegramKey", 0, …)` (mai `R.string`: il namespace del modulo app non è visibile dalla libreria; mai altri nomi di file: non vengono raccolti). La build fallisce su collisione di `String.hashCode` tra chiavi. Niente apostrofi nei testi italiani (`normalizeXmlString` rimuove i backslash).
- `TMessagesProj_App/src/main/res/values/morsegram_manifest.xml` — solo `morsegram_tile_label` ("Airplane mode"), referenziata dal manifest (`android:label` della tile). Non sta in `strings.xml` di proposito: `TelegramStringsTask` mette tutte le chiavi di `strings.xml` in `res/raw/strings_discard.xml` (`tools:discard`) e con `shrinkResources true` (release) un riferimento dal manifest resterebbe vuoto. A runtime la tile usa comunque `MorsegramAirplaneMode` (localizzata); l'etichetta nel pannello di modifica QS è in inglese (per localizzarla: `values-it/morsegram_manifest.xml` + `it` in `localeFilters`).
- `TMessagesProj_App/src/main/res/drawable/morsegram_airplane.xml` (Material `airplanemode_active`: jet generico, non l'aeroplanino di carta, ToS 2.4), `morsegram_logo.xml` (motivo "· —" dell'icona), `morsegram_pin_local.xml` (Material `push_pin` outlined, 14dp come `msg_pin_mini`, tinta ambra `#F5A623` a runtime — **e' davvero cosi' in codice** (`LocalPins.GLYPH_COLOR`), cioe' l'ambra VECCHIA: e' l'ultimo punto rimasto fuori da `MorsegramPalette.AMBER` `#F0A020`, da allineare), `morsegram_hide.xml` / `morsegram_unhide.xml` / `morsegram_lock.xml` (Material `visibility_off` / `visibility` / `lock`, S6: voci menu, `⋯`, foglio di sblocco, impostazioni) — path Material Icons, Apache-2.0 citata nell'header. Gli id entrano nella libreria **solo** via `ApplicationLoaderImpl.onCreate` → `MorsegramApp.onCreate(app, …ids)`.
- `TMessagesProj/src/main/java/it/iotatec/morsegram/**` — codice nostro nel modulo libreria: `MorsegramApp` (bootstrap, menu ⋯, onResume), `MorsegramPrefs` (`SharedPreferences` "morsegram" globale e "morsegram_u<userId>" per account, null-safe), `MorsegramGates` (gate compile-time da `BuildConfig.MORSEGRAM_PERF`), `MorsegramPerf` (cache immagini, helper di misura, log `MorsegramPerf`) + `perf/StartupReporter` (`reportFullyDrawn`, ML Kit differito; mission 1), `AirplaneMode` + `AirplaneTileService` + `AirplaneReceiver` (mission 8), `LocalPins` + `MorsegramDialogs` (mission 2; `MorsegramDialogs` è anche la superficie degli hook di mission 4), `MorsegramMenu` (voci "Fissa in alto (locale)" + "Nascondi/Mostra chat" costruite per le 3 righe S1 di `DialogsActivity`), `MorsegramNotifications` (maschera locale delle notifiche), `hidden/` (`HiddenChats` stato + commit, `HiddenLock` PIN/biometria/sessione/auto-lock, `HiddenGate` gate dei fragment, `HiddenChatsActivity` sezione, `HiddenLockSheet` foglio di sblocco, `HiddenPinDialog` setup PIN; mission 4), `fold/` (mission 6, agente S3), `voice/` (`LocalTranscriber`, `SpeechSession`, `PcmDecoder`, `VoiceSettings`; mission 5, vedi la sezione «Trascrizione vocali on-device»), `ui/MorsegramSettingsActivity` (pagina "Morsegram": Connessione, Chat, Privacy, Info con dichiarazione client non ufficiale, ToS 2.2).
- `TMessagesProj_App/src/main/res/mipmap-anydpi-v26/ic_launcher*.xml` + `drawable/morsegram_icon_{bg,fg,mono}.xml` + `mipmap-*/ic_launcher*.png` — icona "· —" nera `#101010` su ambra `#F0A020`. Sostituisce l'icona adattiva, quella rotonda, la monocromatica (icona a tema Android 13+) e le PNG legacy (API 24-25). ToS 2.4: nessun aeroplanino, nessun blu Telegram. **Tutte generate** da `Tools/morsegram_assets_gen.py launcher` (job aggiunto il 30/10/2026): prima le PNG legacy erano fatte a mano e avevano ancora l'ambra vecchia `#F5A623` e il nero `#1D1D1F` mentre i vettori erano gia' `#F0A020`/`#101010` — l'unico pezzo dell'identita' che divergeva in silenzio.
- **Icone alternative** (`mipmap-anydpi-v26/icon_{2..6}_launcher*.xml`, `mipmap-*/icon_{2..6}_launcher*.png`, `drawable/morsegram_icon_{night,ivory,outline,key,em}_{bg,fg}.xml` + 3 monocromatiche, anteprime `icon*_{background,foreground}_sa`) — cinque varianti dello stesso segno: **Notte** (ambra su nero), **Avorio** (nero su avorio), **Contorno** (segno vuoto, tratto ambra su nero), **Tasto** (segno ruotato di un quarto, nero su sabbia), **Doppia linea** (la "M" del Morse, nero su ambra). Non si nasconde il selettore di upstream: si **sostituiscono, alla stessa configurazione, le risorse che i suoi sei `activity-alias` indossano**, quindi gli aeroplanini non entrano nemmeno nell'APK (ToS 2.4) e si risparmiano 486,9 KB. Mappatura: `DefaultIcon`→Ambra, `VintageIcon`→Notte, `AquaIcon`→Avorio, `PremiumIcon`→Contorno, `TurboIcon`→Tasto, `NoxIcon`→Doppia linea. Selettore nostro in `it/iotatec/morsegram/ui/MorsegramIcons.java` (sezione «Aspetto» di `MorsegramSettingsActivity`): avviso prima del cambio, nessun paywall (`LauncherIconController.setIcon` non guarda il flag `premium`), scelta persistita dal `PackageManager`. Zero righe upstream.
- `TMessagesProj_App/src/main/res/xml/morsegram_auto_desc_labs.xml` — `notification` + `template`; finisce nel manifest solo con `-PMORSEGRAM_CAR_LABS=true` (vedi "Android Auto labs").
- `TMessagesProj_CarLabs/` — modulo Gradle opt-in (namespace `it.iotatec.morsegram.carlabs`): `MorsegramCarAppService`, `MorsegramCarSession`, `HomeScreen`, `MusicSongsScreen` copiati dal package `car/` upstream e portati ad `androidx.car.app` 1.7.0; manifest con il service MESSAGING e `minCarApiLevel 7`.

## Segreti (mai nel repo)
`~/.gradle/gradle.properties`: `RELEASE_STORE_FILE`, `RELEASE_STORE_PASSWORD`, `RELEASE_KEY_ALIAS`, `RELEASE_KEY_PASSWORD`, `MORSEGRAM_APP_ID`, `MORSEGRAM_APP_HASH`. Keystore di upload: `~/.morsegram/morsegram-upload.keystore` (alias `morsegram`, RSA 4096, 30 anni). Con Play App Signing questa è la chiave di **upload**: se si perde si chiede il reset a Google, l'app non muore.

## Checklist di rebase (dopo ogni drop upstream)
1. `git rebase --onto upstream/<nuovo> upstream/<vecchio> morsegram`; ricontare il budget.
2. `grep -n "gms.car.application\|CarAppService\|minCarApiLevel\|AutoMessageHeardReceiver\|WearReplyReceiver" TMessagesProj/src/main/AndroidManifest.xml` — upstream ha toggolato questo blocco in 10.5.0, 10.6.1, 12.7.0, 12.8.0: se riattiva il CarAppService templated, i guard nel manifest app lo rimuovono; se ricompare un `gms.car.application` con resource diverso, vince il nostro `tools:replace`.
3. `grep -n "SEMANTIC_ACTION_MARK_AS_READ\|SEMANTIC_ACTION_REPLY\|setBridgeTag\|extend(wearableExtender)\|<morsegram>" TMessagesProj/src/main/java/org/telegram/messenger/NotificationsController.java` — la riga 8 deve stare prima di `.extend(wearableExtender)`.
4. Build, poi sul manifest fuso (`TMessagesProj_App/build/intermediates/merged_manifests/<variant>/*/AndroidManifest.xml`): esattamente 1 `gms.car.application` → `morsegram_auto_desc`, 0 `CarAppService`, 0 `minCarApiLevel`, `AutoMessageHeardReceiver` e `WearReplyReceiver` presenti. Per l'AAB: `bundletool dump manifest --bundle=<aab>` con gli stessi attesi. (Solo build labs `-PMORSEGRAM_CAR_LABS=true`: 1 `CarAppService` = `it.iotatec.morsegram.carlabs.car.MorsegramCarAppService`, `minCarApiLevel` 7, `morsegram_auto_desc_labs`.)
5. Smoke test: Desktop Head Unit (messaggio 1:1 e di gruppo letti, risposta vocale, segna come letto) + orologio Wear (Rispondi + Segna come letto, dismiss sincronizzato).
6. Conteggio marcatori (misurato il 30/10/2026, 0.1.15): `for f in $(grep -rl '<morsegram>' TMessagesProj/src/main/java/org/telegram TMessagesProj_App/src/main/java/org/telegram | sort); do echo "$(grep -c '<morsegram>' $f) $f"; done` → **43 file / 118 righe** marcate; restringendo al solo tronco della libreria (`rg -c '<morsegram>' TMessagesProj/src/main/java/org/telegram`) sono **42 file / 114 righe**, e le altre 4 stanno in `ApplicationLoaderImpl`. I due totali si rifanno con `grep -rl '<morsegram>' <percorsi> | wc -l` e `grep -rh '<morsegram>' <percorsi> | wc -l`. Ricontato il 30/10/2026 ad albero fermo, con i due comandi qui sopra, **dopo il rientro della modalità mancini** (decisione del proprietario: entra nella 0.1.15, vedi la sezione dedicata): i numeri di questo punto sono quelli veri di adesso. I numeri precedenti di questo punto — 42/114 e 41/110, misurati durante lo smontaggio — descrivevano uno stato dell'albero di lavoro che non esiste più, e non vanno usati come riferimento. Vanno comunque rifatti alla fine di ogni giro, perche' misurare mentre un altro agente aggiunge righe nello stesso albero da' totali che non si riproducono. Per file: AndroidUtilities 1, ApplicationLoader 1, BuildVars 7, ImageLoader 1, LocaleController 2, MediaDataController 2, MessagesController 7, MessagesStorage 5, NotificationsController 12, TelegramMediaSession 2, TranslateController 3, UserConfig 1, ActionBar/ThemeColors 1, Adapters/DialogsAdapter 1, Adapters/DialogsSearchAdapter 1, Adapters/MentionsAdapter 2, **Cells/AppIconsSelectorCell 3** (nuovo 0.1.15: icone alternative, vedi punto 14b), Cells/ChatMessageCell 1, Cells/DialogCell 2, Cells/StickerCell 1, Cells/StickerEmojiCell 1, ChatActivity 7, Components/AvatarConstructorFragment 3, **Components/ChatActivityEnterView 3** — il blocco della modalità vocale a :3112 piu' le due righe della modalità mancini, :8758 (`checkSendButton` in coda) e :14562 (`onMeasure`, dopo la catena dei leftMargin) —, Components/EmojiView 2, Components/InviteMembersBottomSheet 1, Components/Premium/DoubledLimitsBottomSheet 1, Components/TranscribeButton 3, Components/TranslateAlert3 1, Components/TranslateButton 3, ContentPreviewViewer 1, DialogsActivity 4, EditWidgetActivity 3, FilteredSearchView 1, IntroActivity 2, LanguageSelectActivity 2, LaunchActivity 5, MainTabsActivity 1, **MessageSendPreview 2** (nuovo 0.1.15: modalità mancini, :458 e la correzione di `pos[0]` prima di :1523), ProfileActivity 10, TopicsFragment 1, UserInfoActivity 1, ApplicationLoaderImpl 4. Fuori dal codice: `grep -c '<morsegram>' TMessagesProj/src/main/AndroidManifest.xml` → 1 (`uses-sdk tools:overrideLibrary`), `TMessagesProj_App/src/main/AndroidManifest.xml` → 5 (3 blocchi Auto/Wear + `<queries>` S4 + widget), `grep -c '<morsegram> S5' TMessagesProj_App/build.gradle` → 4 (13 marcatori in tutto quel file), `TMessagesProj_App/src/main/res/raw/morsegram_icons_discard.xml` → 1 (intestazione del file di scarto, nuovo 0.1.15). **La formula del budget sfonda il tetto dichiarato**: misurata il 30/10/2026 col perimetro definitivo della 0.1.15, modalità mancini compresa, dà **54 file, +309 / −85 righe** contro ≤ 36 file / ≤ 300 righe (43 file di codice + 11 di build/manifest, di cui le +90 righe del manifest dell'app sono dichiarazioni di componenti nostri). Va alzato il tetto con una decisione esplicita, come il 21/10/2026, oppure va tagliato qualcosa. Ricontato il **31/10/2026** (0.1.16, ponte di accesso rifatto + mappature dei percorsi nativi): **54 file, +329 / −86 righe**, e i marcatori nel codice upstream restano **42 file / 114 righe** nel tronco della libreria — identici alla 0.1.15. Le righe del giro sono **tutte fuori da `org/telegram`** (misurato: `git diff --numstat HEAD -- 'TMessagesProj/src/main/java/org/telegram' 'TMessagesProj_App/src/main/java/org/telegram'` non stampa niente): +8/−1 in `TMessagesProj/build.gradle` (il `-DCMAKE_PROJECT_INCLUDE` fra gli `arguments`) e +12 nel manifest del modulo app (la dichiarazione di `MorsegramWearAuthService`, componente nostro). Il resto sta in file nuovi nostri e nel modulo Wear, fuori dalla formula. **Nessun file upstream nuovo e' entrato nel perimetro.** Ricontato il **04/11/2026**, dopo il secondo gradino della modalita' mancini (vocali a sinistra): il tronco della libreria passa a **42 file / 120 righe** e il totale con `ApplicationLoaderImpl` a **43 file / 124 righe**. Le sei righe nuove stanno tutte in `Components/ChatActivityEnterView`, che passa da **3 a 9**: i due `cx` agganciati (`RecordCircle` e `ControlsView`), il `cx` locale della coda del fumetto e le tre di `MorsegramHand.corsaPerAnnullare`. Nessuna riga upstream modificata e nessun file upstream nuovo.
7. Modalità aereo: `grep -n 'isNetworkOnline()\|<morsegram>' TMessagesProj/src/main/java/org/telegram/messenger/ApplicationLoader.java` (l'hook deve restare la **prima** istruzione del metodo); `grep -n 'native_setNetworkAvailable\|native_init' TMessagesProj/src/main/java/org/telegram/tgnet/ConnectionsManager.java` (entrambi devono leggere `isNetworkOnline()`); `grep -n 'addItemOptions\|consumePush\|applicationLoaderInstance.onResume' TMessagesProj/src/main/java/org/telegram/ui/DialogsActivity.java TMessagesProj/src/main/java/org/telegram/messenger/PushListenerController.java TMessagesProj/src/main/java/org/telegram/ui/LaunchActivity.java` (extension point: se upstream li toglie, fallback 1 riga prima di `io.show()` e 1 riga in `PushListenerController.processRemoteMessage`); `grep -n 'public void discardConnection\|public void checkConnection\|public long getPauseTime\|public void resumeNetworkMaybe' ConnectionsManager.java`; `Defines.h`: `ConnectionTypeTemp=16`, `Proxy=32`, `GenericMedia=64`, `UPLOAD/PROXY_CONNECTIONS_COUNT=4` (costanti copiate in `AirplaneMode`).
8. Pin locali: `grep -n 'DIALOGS_LOAD_TYPE_UNKNOWN = ' MessagesController.java` (= 3, copiato in `LocalPins`); `grep -n 'public long clientUserId' UserConfig.java` (campo pubblico letto lock-free dal comparatore); `grep -n setSubMenuDelegate DialogsActivity.java` (solo la nostra riga); `grep -n TYPE_PIN_DIALOGS DialogsActivity.java` (il nostro hook deve precedere `new LimitReachedBottomSheet`); i loop upstream che assumono i pin server come prefisso contiguo (`pinDialog`, `reorderPinnedDialogs`, `loadPinnedDialogs`, `getPinnedCount`, `performSelectedDialogsAction`, `SwipeController`) devono ancora fare `break` al primo `!pinned`.
9. Manifest fuso: esattamente 1 `it.iotatec.morsegram.AirplaneTileService` (con `QS_TILE`, `BIND_QUICK_SETTINGS_TILE`, `TOGGLEABLE_TILE`) e 1 `it.iotatec.morsegram.AirplaneReceiver`. Stringhe: `grep -a -c 'Modalità aereo' assets/localization_it.bin` nell'APK ≥ 1 e `stable-ids.txt` con tutte le chiavi `Morsegram*`.
10. Velocissimo (patch 22-25 + `StartupReporter`): sul manifest fuso (il merger copia anche il nostro commento XML, quindi grep sugli attributi, non sui nomi nudi) `grep -c '<profileable android:shell="true"'` 1, `grep -c 'android:name="androidx.emoji2.text.EmojiCompatInitializer"'` 0, `grep -c 'android:name="com.google.mlkit.common.internal.MlKitInitProvider"'` 0, `grep -c 'android:name="com.google.firebase.provider.FirebaseInitProvider"'` 1, `grep -c 'android:name="androidx.profileinstaller.ProfileInstallerInitializer"'` 1, `grep -c 'android:name="androidx.lifecycle.ProcessLifecycleInitializer"'` 1, `grep -c 'android:name="com.google.mlkit.common.internal.MlKitComponentDiscoveryService"'` 1 (serve a `MlKitContext` per la discovery dei componenti), `grep -c 'android:largeHeap="true"'` 1. Verificato il 20/10/2026 su afatDebug. Codice: `grep -n 'checkPremiumGiftStickers() {\|checkTonGiftStickers() {' -A1 MediaDataController.java` (l'hook deve restare la **prima** istruzione), `grep -n 'int cacheSize' ImageLoader.java`, `grep -n 'useInvoiceBilling' -A1 BuildVars.java`, `grep -n 'startConnection' ApplicationLoader.java BillingController.java` (il bind deve ancora passare da `useInvoiceBilling()`), `grep -n 'MlKitContext.zza\|initializeFirst' LanguageDetector.java` (auto-init upstream ancora presente: se sparisce, togliere il ritardo di 1,5 s in `StartupReporter`), `grep -rn 'SubjectSegmentation.getClient\|ImageLabeling.getClient\|LanguageIdentification.getClient\|Generation.INSTANCE.getClient' TMessagesProj/src` (solo editor media, traduzione e assistente sul dispositivo: niente call site raggiungibile prima del primo resume di una activity, altrimenti rimettere `MlKitInitProvider`; `OnDeviceModel.create()` cattura il fallimento e chiama `MlKit.initialize` da se', e la sua sonda gira comunque su `globalQueue` alla prima lettura delle impostazioni o di una chat), `grep -rn EmojiCompat TMessagesProj/src` → 0, versione `com.google.mlkit:common` (`javap -c com.google.mlkit.common.MlKit` deve ancora delegare a `MlKitContext.zza`, non idempotente: `StartupReporter` cattura `IllegalStateException` "already initialized"). Il manifest fuso copia anche i commenti XML upstream (blocco Auto commentato dal 12.7.0): per il punto 4 usare `grep -c 'android:name="org.telegram.messenger.car.TelegramCarAppService"'` e `grep -c 'android:name="androidx.car.app.minCarApiLevel"'` → 1 ciascuno **dentro il commento** (verificare con il contesto `<!-- … -->`), e `grep -n 'android:name="com.google.android.gms.car.application"'` → 1 attivo (`morsegram_auto_desc`) + 1 commentato (`automotive_app_desc`). S5: rigenerare il baseline profile (`../wear-build.sh :TMessagesProj_App:generateBaselineProfile`, sezione «Velocissimo (B)») e ricommittare `src/main/generated/baselineProfiles/`; `grep -c "baselineprofile'" TMessagesProj_App/build.gradle` → 1 e `grep -c 'nonMinifiedRelease' TMessagesProj_App/build.gradle` → 2 (apply + variantFilter).
11. Chat nascoste (patch 26-41 + `hidden/`): `grep -c 'HiddenGate.intercept' ChatActivity.java TopicsFragment.java ProfileActivity.java` → 1 ciascuno e **prima istruzione** di `onFragmentCreate` (in `TopicsFragment` prima di `loadFullChat`); `grep -n 'MorsegramDialogs.hide(' MessagesController.java` → 1, subito dopo `TLRPC.Dialog d = allDialogs.get(a);` nel loop principale di `sortDialogs` e prima del `continue` su `dialogsLoadedTillDate`; `grep -n 'MorsegramDialogs.pinnedSource' MessagesController.java` → 2 (in `reorderPinnedDialogs` ramo `taskId == 0` e nel loop di `loadPinnedDialogs`), e `grep -n 'req.force = true' MessagesController.java` (se upstream togliesse `force`, l'hook :17205 diventa facoltativo); `grep -n 'MorsegramNotifications\.' NotificationsController.java` → 3 (`isHidden/maskedText` :2544, `maskSummary` :4889 prima di `notificationBuilder.build()`, `mask` :4958 prima di `notify`); `grep -n 'boolean includesDialog(' MessagesController.java` → l'overload a 2 argomenti deve ancora delegare a quello a 3; `grep -n 'public ArrayList<TLRPC.Dialog> getDialogsArray(' DialogsActivity.java` (overridabile, non static: `HiddenChatsActivity` lo sovrascrive) e `grep -n 'isPinnedDialogsLoaded(folderId)' MessagesController.java` (guardia di `loadPinnedDialogs`: la sezione la imposta a `true` per il folder 7777 prima di `super.onFragmentCreate`); `grep -n 'i_dialogsLoadOffsetId\] == Integer.MAX_VALUE' MessagesController.java` (early return di `loadDialogs(fromCache=false)`: nessun `messages.getDialogs folder_id=7777`); `grep -n 'public ArrayList<Action> mActions\|public ArrayList<Person> mPersonList\|public ArrayList<String> mPeople' <androidx.core NotificationCompat.java>` (campi RestrictedApi usati da `MorsegramNotifications.clearPeopleAndActions`, con fallback `clearActions/clearPeople`); manifest fuso invariato da S6.
12. Trascrizione on-device (patch 42-43 + `voice/`): `grep -c '<morsegram>' TMessagesProj/src/main/java/org/telegram/ui/Components/TranscribeButton.java` → 3; `grep -n 'public static boolean isTranscribing(MessageObject\|private static void transcribePressed(MessageObject messageObject, boolean open, ChatMessageCell.ChatMessageCellDelegate\|public static boolean isFreeTranscribeInChat(MessageObject\|public static boolean finishTranscription(MessageObject messageObject, long transcription_id, String text)\|public static void openVideoTranscription(MessageObject' TranscribeButton.java` → 5 firme invariate (l'hook `start` deve restare nel ramo di rete di `transcribePressed`, **prima** di `new TLRPC.TL_messages_transcribeAudio()`, e quello di `isFreeTranscribeInChat` prima di `MessagesController mc = …`); `grep -n 'public void updateMessageVoiceTranscription(long dialogId, int messageId, String text, TLRPC.Message\|public void updateMessageVoiceTranscriptionOpen(long' MessagesStorage.java` → 2 (persistenza identica al percorso server); `grep -n 'voiceTranscriptionId == transcriptionId ||' ChatActivity.java` → 1 (observer `voiceTranscriptionUpdate`: con `args[1] != null` cerca per `(dialogId, id)` → base di `LocalTranscriber.SENTINEL_ID`); `grep -n 'voiceTranscriptionFinal || TranscribeButton.isTranscribing(this)' MessageObject.java` → 1; `grep -n 'updateTranscriptionLock' NotificationCenter.java` → 1; `grep -n 'transcribePressed(parent.getMessageObject(), toOpen' TranscribeButton.java` → 2 (la chiusura della bolla deve ancora passare da `transcribePressed(open=false)` → `voiceTranscriptionUpdate` con `args[3] == false`, su cui si aggancia l'annullamento); manifest fuso: `grep -c 'android.speech.RecognitionService'` → 1 dentro `<queries>`; `stable-ids.txt` con le 24 chiavi `MorsegramSettingsVoice`/`MorsegramVoice*`; API SDK usate (`javap` su `android-36/android.jar` se cambia `compileSdk`): `RecognizerIntent.EXTRA_AUDIO_SOURCE[_CHANNEL_COUNT|_ENCODING|_SAMPLING_RATE]`, `EXTRA_SEGMENTED_SESSION`, `SpeechRecognizer.createOnDeviceSpeechRecognizer/isOnDeviceRecognitionAvailable/checkRecognitionSupport/triggerModelDownload`, `RecognitionListener.onSegmentResults/onEndOfSegmentedSession`, `Os.fcntlInt/write`.

13. Android Auto (mission 9, percorso produzione + labs): `grep -c '<morsegram>' TMessagesProj/src/main/java/org/telegram/messenger/TelegramMediaSession.java` → **2**, e devono essere la **prima istruzione** di `loadBrowseChildren(String, BrowseChildrenCallback)` e di `SessionCallback.onPlayFromMediaId(String, Bundle)` (`grep -n 'public void loadBrowseChildren\|public void onPlayFromMediaId\|public void onPrepareFromMediaId' TelegramMediaSession.java` → firme invariate e `onPrepareFromMediaId` che delega ancora a `onPlayFromMediaId`, altrimenti il "riprendi" dell'auto salta il nostro dispatcher); `grep -n 'args.length != 2\|__CHAT_' TelegramMediaSession.java` → lo `split("_")` upstream deve restare così, è lui a garantire che i nostri id `mgv:…` non collidano; `grep -n 'public ArrayList<MessageObject> getMusicMessages\|public boolean isChatsLoaded\|public void ensureLoaded\|getMusicDialogsSortedByVisibleOrder\|publishPlaybackState\|getAvailableActions\|interface BrowseChildrenCallback' TelegramMediaSession.java` → 7 firme pubbliche usate da `auto/` e dal labs; `grep -n 'private native int startRecord\|private native int writeFrame\|private native void stopRecord\|public static native byte\[\] getWaveform\|protected boolean isRecordingAudio' TMessagesProj/src/main/java/org/telegram/messenger/MediaController.java` → 5 firme invariate (le prime tre le chiama per reflection `CarVoiceRecorder`; se cambiano nome o tipi, al primo avvio in auto logcat stampa `morsegram/car: opus natives resolved …available=false`); `grep -n 'frame_size' TMessagesProj/jni/audio.c` → 960 (il frame resta 1920 B e `len/2 < frame_size` è ciò che chiude l'ogg); `grep -rn 'MorsegramDialogs' TMessagesProj_CarLabs/src TMessagesProj/src/main/java/it/iotatec/morsegram/auto | grep -v MorsegramAutoCommon` → **0** (il filtro delle chat per l'head unit deve restare l'unico punto) e `grep -rn 'MorsegramAutoCommon.allowed(' TMessagesProj_CarLabs/src TMessagesProj/src/main/java/it/iotatec/morsegram/auto | wc -l` → **8** (7 superfici labs + il ricontrollo dei media id in `MorsegramAutoBrowser`); `grep -c 'SendMessageParams.of' TMessagesProj/src/main/java/org/telegram/messenger/SendMessagesHelper.java` e l'overload a 17 argomenti usato da `CarVoiceRecorder.send()`; API Car App Library se si alza la versione (`javap` su `app-<ver>.aar`): `TabContentsConstraints.API_7` (template ammessi nelle schede), `ACTIONS_CONSTRAINTS_CONVERSATION_ITEM.maxActions` = 1 (uno slot solo: ce lo mette `CarRecordActions.install()`), `ACTIONS_CONSTRAINTS_BODY_WITH_PRIMARY_ACTION` = 2, `TabsConstraints` 2-4 schede, `CarAudioRecord.AUDIO_CONTENT_SAMPLING_RATE` = 16000. Manifest fuso: vedi punto 4. Smoke test DHU: scheda Chat → chat → vocale ascoltato (ricevuta sul telefono) → `Registra vocale` → Invia; e nell'app media: `Vocali` → chat → `Riproduci tutti`.
14b. Icone alternative (0.1.15) — quattro controlli, i primi tre a rottura **silenziosa**.
    - **I sei alias di upstream esistono ancora e indossano ancora i nostri slot**: `grep -c '<activity-alias' TMessagesProj/src/main/AndroidManifest.xml` → **7** (6 icone + `CallsActivity`), e `grep -E 'android:name="org\.telegram\.messenger\.[A-Za-z]+Icon"|android:icon="@mipmap/' TMessagesProj/src/main/AndroidManifest.xml` deve stampare in quest'ordine: `DefaultIcon` (senza `android:icon`: eredita quella dell'applicazione, `ic_launcher`), `VintageIcon` → `icon_6_launcher`, `AquaIcon` → `icon_4_launcher`, `PremiumIcon` → `icon_3_launcher`, `TurboIcon` → `icon_5_launcher`, `NoxIcon` → `icon_2_launcher`.
    - **Nessuna nostra sovrascrittura è rimasta orfana e nessuno slot è rimasto scoperto.** Questo comando deve stampare **niente**:
      ```bash
      comm -3 <(grep -oE 'android:(icon|roundIcon)="@mipmap/[a-z0-9_]+"' TMessagesProj/src/main/AndroidManifest.xml | sed 's/.*mipmap\///;s/"//' | sort -u) \
              <(ls TMessagesProj_App/src/main/res/mipmap-anydpi-v26/ | sed 's/\.xml$//' | sort -u)
      ```
      Una riga nella prima colonna = uno slot del manifest che nessuna nostra icona adattiva copre, e **torna l'aeroplanino sulla schermata iniziale**; una riga nella seconda = una nostra icona che nessun alias indossa più. Se upstream rinomina o aggiunge una serie **non c'è errore di compilazione**: solo questo comando lo vede.
    - **L'ordine dell'enum non si è mosso**, perché `MorsegramIcons.ORDER` e la riga marcata di `AppIconsSelectorCell` passano `icon.ordinal()`: `grep -nE '^\s+(DEFAULT|VINTAGE|AQUA|PREMIUM|TURBO|NOX)\("' TMessagesProj/src/main/java/org/telegram/ui/LauncherIconController.java` → righe **37-42** in quest'ordine. Una **rinomina** di una costante non compila (`MorsegramIcons` le nomina tutte e sei); un **riordino** resterebbe silenzioso e scambierebbe le icone fra gli slot.
    - Generatore: `python3 Tools/morsegram_assets_gen.py launcher --check` → **exit 0** (misurato il 30/10/2026: 118 file, **13,2 s**, perché da 0.1.15 rende davvero ogni bitmap e ne confronta i pixel — non è più un passo istantaneo). `icons --check` → 0. `wordmarks --check` → 0 ma **richiede Pillow**; **`all --check` → 2 e si ignora**: fallisce sempre, e sulle sole due righe `morsegram.attheme`/`morsegram_night.attheme`, per un difetto **preesistente** del job themes — `main()` applica `tools/contrasto_fix.py` ai due temi **dopo** averli scritti e **solo** quando `--check` non c'è (`Tools/morsegram_assets_gen.py:1190-1199`), quindi in verifica il confronto avviene contro l'uscita *prima* della correzione di contrasto e non può tornare uguale. Il cancello buono per le icone è `launcher --check`, che esce **0** (riverificato il 30/10/2026, 13,2 s). Entrambi vanno lanciati col `python3` normale: con `python3 -I`, senza i pacchetti utente, muoiono con exit 1 su `ModuleNotFoundError: No module named 'PIL'`.
    - Sull'APK release, `aapt2 dump resources <apk>`: nessuna delle 25 risorse elencate in `TMessagesProj_App/src/main/res/raw/morsegram_icons_discard.xml`, tutti e 12 gli slot `mipmap/{ic_launcher,icon_2..6_launcher}[_round]`, tutte e 10 le anteprime `*_sa`. Verificato il 30/10/2026 su `TMessagesProj_App/build/outputs/apk/afat/release/app.apk` (36.720.678 byte, **3935** risorse): 0 delle 25, 12 slot, 10 anteprime, 16 `drawable/morsegram_icon_*`, e il file di scarto non entra nell'APK (0 occorrenze nel dump). `aapt2 dump xmltree --file <res/...>` su ognuna delle 12 icone adattive deve risolvere solo a `drawable/morsegram_icon_*` esistenti.
14. Assistente e 0.1.4 (`ai/`, `theme/MorsegramGlass`, `voice/VoiceSettings.recordModeLocked`): `grep -c '<morsegram>' ProfileActivity.java` → **10**, lo stesso numero che il punto 6 riporta per file: **7** sono la riga «Morsegram» (`morsegramRow` dichiarato :636, `presentFragment` :4543, azzeramento in `updateRowsIds` :10490, `rowCount++` :10652, `setTextAndIcon` :13852, e **due in liste chiuse di posizioni**: `isEnabled` :14302 e `getItemViewType` :14348), le altre **3** sono di altre missioni e stanno in due gruppi: gli **sblocchi locali** della nota privata e della bio (`LocalUnlocks.profileNoteLinks` :13519 e `profileBioLinks` :13678, solo edizione sideload) e l'**intercettazione del profilo di una chat nascosta** (`HiddenGate.interceptProfile` :2093, punto 11). Le ultime due sono il punto fragile del giro: upstream rimescola quelle liste a ogni ristrutturazione di `ProfileActivity` e la rottura è **silenziosa** (riga disegnata ma non cliccabile, oppure cella del tipo sbagliato), non un errore di compilazione — vanno ricontrollate entrambe a ogni rebase aprendo la pagina Impostazioni di Telegram e toccando la riga Morsegram. `grep -n 'sendVoiceEnabled && sendRoundEnabled' ChatActivityEnterView.java` → la nostra riga :3112 deve restare **prima** del ramo upstream con lo stesso test e con `delegate.needShowMediaBanHint()` nel ramo else (se upstream cambia quel test, il blocco della modalità va riallineato o avviso e tocco si perdono). `grep -n 'iBlur3FactoryGlass.create(tabsView' MainTabsActivity.java` → 1 (se upstream cambia sorgente o factory, il fondo opaco va riagganciato lì; `blur3_invalidateBlur()` tocca il solo `iBlur3SourceTabGlass`, vedi il javadoc di `MorsegramGlass`). `grep -rn 'tools:overrideLibrary' TMessagesProj/src/main/AndroidManifest.xml` → deve contenere ancora `com.google.mlkit.genai.prompt` e `com.google.mlkit.genai.common`, altrimenti il merger non passa. Manifest fuso: la dipendenza `genai-prompt` porta `uses-permission com.google.android.apps.aicore.service.BIND_SERVICE` e la `<queries>` su `com.google.android.aicore` **anche con `-PMORSEGRAM_LOCALAI=off`** (il gate è solo un `buildConfigField`): da decidere prima di pubblicare su Play, vedi «Assistente».
15. Ponte di accesso dall'orologio (0.1.16, `it.iotatec.morsegram.wear/`): `grep -c '<morsegram>' TMessagesProj_App/src/main/AndroidManifest.xml` → **6** (il sesto blocco e' `MorsegramWearAuthService`), e nel manifest fuso devono comparire **due** servizi con `MESSAGE_RECEIVED`: `.WearAuthListenerService` di upstream su `/tg-wear-auth/` (intatto, non riceve nulla) e il nostro su `/mg-wear-auth/`. Se upstream cambia `TL_auth_acceptLoginToken` o `AuthorizationStateWaitOtherDeviceConfirmation.link`, **non compila** (e' voluto). Le tre tabelle SAS vanno ricontrollate elemento per elemento — nostre due piu' quella di upstream, 200 voci — con lo script della sezione del ponte: se divergono, telefono e orologio mostrano emoji diverse e l'utente annulla un accesso buono. Controllare anche che le costanti duplicate a mano coincidano: i sette percorsi `/mg-wear-auth/*`, i tre `RESULT_*` e le due stringhe di AAD.
16. Percorsi della macchina nei binari nativi (0.1.16): `-DCMAKE_PROJECT_INCLUDE` negli `arguments` del blocco cmake di `TMessagesProj/build.gradle` + `TMessagesProj/jni/morsegram-percorsi.cmake`. Se il file sparisce, cmake **si ferma** (percorso assoluto inesistente): guasto rumoroso, come si vuole. Dopo un drop upstream va **rimisurato sull'APK**, non sui sorgenti: `unzip -qq -o <apk> 'lib/*' -d <cartella vuota> && strings -a <cartella>/lib/arm64-v8a/libtmessages.49.so | grep -c '/Users/'`. Verifica rapida senza ricompilare (un minuto invece di mezz'ora): `configureCMakeRelWithDebInfo[arm64-v8a]` e poi contare quante voci di `compile_commands.json` hanno `ffile-prefix-map` — devono essere **tutte**.


## Build
```bash
export JAVA_HOME="$HOME/Library/Java/JavaVirtualMachines/temurin-21.jdk/Contents/Home" ANDROID_HOME="$HOME/Library/Android/sdk"
./gradlew :TMessagesProj_App:assembleAfatDebug -Pandroid.injected.build.abi=arm64-v8a   # debug, solo arm64
./gradlew :TMessagesProj_App:bundleAfatRelease                                           # AAB per Play (tutte le ABI)
# con più agenti/terminali in parallelo: ../wear-build.sh <task…> (stessi task, lock serializzato, daemon condiviso)
```

## Modalità aereo (mission 8)
Interruttore app-scoped: `it.iotatec.morsegram.AirplaneMode` agisce **solo** sull'oracolo `ApplicationLoader.isNetworkOnline()` (patch 14). `set(on)` persiste `airplane.on`/`airplane.since` in `MorsegramPrefs.global()` (cache `volatile` per la lettura calda), poi replica il loop del receiver `CONNECTIVITY_ACTION` upstream: per ogni slot account `ConnectionsManager.checkConnection()` → `native_setNetworkAvailable(false)`; siccome tgnet non chiude i socket già aperti, segue uno sweep `discardConnection(dc, tipo)` (→ `reconnect` → `suspendConnection`, null-safe su DC/tipo ignoti) su DC 1..5 + `INT_MAX` × {Generic, GenericMedia, Push, Temp, 8 Download, 4 Upload, 4 Proxy}. OFF: `checkConnection()` e, se `getPauseTime() != 0` (app in background), `resumeNetworkMaybe()` come farebbe una push; niente `getDifference` manuale (arriva da `onSessionCreated`). Rifiutata con toast se c'è una chiamata VoIP (`VoIPService.getSharedInstance() != null`).
- Entry point: voce nel menu ⋯ della lista chat (`addItemOptions`, sottotesto "Attiva dalle hh:mm"), pagina Morsegram (toggle + "Aggiungi tile" API 33+), tile Quick Settings passiva (`AirplaneTileService`, `requestListeningState` dopo ogni cambio), titolo overlay "Modalità aereo" (tap → conferma → OFF, patch 15), notifica persistente silenziosa su canale proprio `morsegram_airplane` con azione "Disattiva" (`AirplaneReceiver`; il tap sul corpo apre solo l'app). Push FCM ignorate con `consumePush` (patch 16): al rientro `getDifference` rigenera le notifiche, come dopo la modalità aereo di sistema.
- ToS 1.4 (NON ghost mode): nessuna richiesta viene cancellata o filtrata (vietati `native_cleanUp`/`cancelRequest`), le `messages.readHistory` delle chat lette offline restano in coda tgnet e partono alla riconnessione, `account.updateStatus`/typing/autodistruzione non sono toccati: per il server è indistinguibile dalla modalità aereo del telefono. Mai aggiungere opzioni "solo ricezione", "ritarda le spunte" o "scarta le letture al rientro". Caveat ereditato da upstream: le ReadTask vivono in memoria, se il processo muore prima della riconnessione si perdono anche in upstream.
- Limiti noti: i canali HTTP non-MTProto (anteprime http, WebView/mini app, traduzione, YouTube embed) non vengono tagliati; `consumePush` inghiotte anche `PHONE_CALL_REQUEST`/`SESSION_REVOKE`/`DC_UPDATE` (recuperati dal normale ciclo di connessione); se il telefono era già offline quando si attiva, il titolo resta "In attesa della rete…" fino al prossimo `onResume`. Test sul dispositivo ancora da fare (vedi MISSIONI-piano-agenti.txt, DEVICE TESTS): il test (a) decide se servono i 3 righe C++ opzionali in `ConnectionsManager.cpp setNetworkAvailable` per i socket residui (DC CDN ≥ 200).

## Pin locali (mission 2)
`it.iotatec.morsegram.LocalPins`: puro ordinamento client-side, nessuna `messages.toggleDialogPin`/`reorderPinnedDialogs` (restano ai pin server upstream), nessuna spunta/online/typing toccati. Ordine finale della lista principale: **[riga Archivio] → [pin server per `pinnedNum`] → [pin locali, ultimo fissato in alto] → [resto per data]**. Il blocco locale sta SOTTO i pin server e non si fonde con loro perché almeno sei punti upstream assumono che i pin server siano un prefisso contiguo di `getDialogs(folderId)` e fanno `break` al primo `!dialog.pinned`: un pin locale non è `pinned`, quindi quei loop restano validi senza altri hook. Un dialogo sia pin server sia locale: vince il server finché `dialog.pinned`. Archivio (`folder_id != 0`), cartelle (`dialogsType` 7/8) e community collassate ignorano i pin locali.
- Stato: `MorsegramPrefs.account(slot)` chiave `pins.order` (CSV di dialog id, chiave per **user id** non per slot), in memoria uno `State` immutabile per slot in `AtomicReferenceArray` (copy-on-write a ogni modifica): il comparatore (patch 18, n log n a ogni messaggio) fa letture lock-free O(1) senza allocazioni; la prima lettura delle prefs avviene al primo confronto (una `SharedPreferences` piccola). Ogni modifica = un solo `commit`: `sortDialogs(null)` + rimozione dell'elemento in coda alla finestra come `pinDialog(unpin)` + `NotificationCenter.dialogsNeedReload` → DiffUtil ribinda le celle (patch 19).
- UI: glifo `push_pin` ambra `#F5A623` al posto di `msg_pin_mini` (patch 20); voce "Fissa in alto (locale)"/"Rimuovi pin locale" nel menu anteprima long-press (solo `!isTablet()`, quindi Fold chiuso) e nell'overflow ⋯ dell'action mode (unica via su tablet/Fold aperto); al limite dei pin server (`LimitReachedBottomSheet.TYPE_PIN_DIALOGS`, l'unico punto in cui upstream lo mostra) le chat selezionate vengono fissate localmente con bulletin "solo su questo dispositivo" invece del paywall Premium (patch 21). `ensureLoaded`: le chat fissate ma fuori dalla finestra caricata vengono recuperate con `messages.getPeerDialogs` + `processLoadedDialogs(loadType UNKNOWN)` (replica di `loadUnknownDialog`, peer da memoria/DB su `Utilities.globalQueue`), ritentato al resume.
- Limiti noti (da verificare sul Fold): swipe-to-pin sotto il limite server su una chat già locale la fissa anche sul server (doppio stato, vince il server; il glifo ambra torna quando il pin server viene tolto); in action mode la maniglia di riordino compare anche sulle celle locali ma `getMovementFlags` rifiuta lo spostamento (cosmetico); `loadPinnedDialogs` upstream marca `pinned=true` le chat segrete che incontra in testa alla lista (quirk upstream, con i pin locali può convertire una segreta fissata localmente in pin upstream: nessuna perdita dati).

## Velocissimo (mission 1)
Parte A (S2, questo stato): solo quick win senza Gradle pesante, tutto locale, nessun effetto sul wire. Parte B (S5, wiring fatto, profilo ancora da generare sul Fold): Baseline/Startup Profile + macrobenchmark (modulo `TMessagesProj_Baseline`), la leva più grande — vedi la sezione «Velocissimo (B) — Baseline profile».
- **Gate compile-time** `it.iotatec.morsegram.MorsegramGates`: costanti `static final` derivate da `BuildConfig.MORSEGRAM_PERF` (patch 13), R8 full mode elimina i rami morti → costo zero a runtime. `GIFTS_HIDDEN` (patch 22) e `PERF` (patch 23, cache immagini) sono attivi; `STORIES_HIDDEN` e `WALLET_HIDDEN` sono **riservati** (vedi sotto); `PERF_LOG = PERF && DEBUG_VERSION`.
- **Build A/B**: `../wear-build.sh :TMessagesProj_App:assembleAfatDebug -Pandroid.injected.build.abi=arm64-v8a -PMORSEGRAM_PERF=off` = M0 (gate spenti: gift pack caricati, cache immagini upstream, nessun log). Restano uguali in M0 perché non sono gate Java: il manifest (patch 25: profileable, provider EmojiCompat/ML Kit) e l'invoice billing (patch 24, policy zero-IAP). `reportFullyDrawn` e il differimento ML Kit sono strumentazione/necessità, non ottimizzazioni: attivi in entrambe.
- **`StartupReporter`** (`it.iotatec.morsegram.perf`, modulo libreria così `MorsegramApp.onResume` lo chiama senza nuove righe in `ApplicationLoaderImpl`): `install(app)` in `MorsegramApp.onCreate` (timestamp di fallback per API 23 + `ActivityLifecycleCallbacks`), `onFirstResume()` da `MorsegramApp.onResume` (= `LaunchActivity.onResume` :7051). Al primo resume: frame successivo → log TTID≈; se `MessagesController.dialogsLoaded` (o nessun account) → `LaunchActivity.instance.reportFullyDrawn()` al frame dopo, altrimenti osservatore `NotificationCenter.dialogsNeedReload` dell'account selezionato (una volta) con fallback a 10 s. ML Kit: `MlKit.initialize(applicationContext)` su `Utilities.globalQueue` 1,5 s dopo il primo resume di **qualsiasi** activity (`BubbleActivity` non passa da `ApplicationLoader.onResume` e da una bubble si arriva all'editor media, dove `SubjectSegmentation.getClient`/`ImageLabeling.getClient` NON si auto-inizializzano; `LanguageDetector` invece sì, via `MlKitContext.zza`, e se arriva prima la nostra chiamata riceve `IllegalStateException` "already initialized" e la ignora). Log solo su logcat locale, tag `MorsegramPerf`, se `MorsegramGates.PERF_LOG` o preferenza `perf.log` in `MorsegramPrefs.global()` (nessuna UI per ora). Nessuna telemetria.
- **Protocollo di misura** (SM-F971B schermo interno, Wi-Fi, schermo acceso, stesso account su tutte le build, scaldare ogni installazione allo stesso modo: apri le stesse 5 chat e scorri; `adb shell cmd package compile -m verify -f <pkg>` per azzerare il profilo prima di una serie, `-m speed-profile -f` con il baseline profile di S5; verifica `adb shell dumpsys package <pkg> | grep -A3 'Dexopt state'`). Build: U = upstream tag autocompilato (`git worktree add ../tg-upstream upstream/13.0.2-7175`, package `org.telegram.messenger`, side by side), M0 = `-PMORSEGRAM_PERF=off`, M1 = gate attivi, M1+BP = M1 + baseline profile (S5).
  ```bash
  PKG=it.morsegram.app.beta   # release: it.morsegram.app; upstream: org.telegram.messenger
  # cold start ×10 (scartare il primo): TTID = TotalTime di am start -W, TTFD da 'Fully drawn' (StartupReporter → reportFullyDrawn)
  for i in $(seq 0 10); do adb shell am force-stop $PKG; sleep 3; adb logcat -c; adb shell am start -W -n $PKG/org.telegram.messenger.DefaultIcon | grep -E 'TotalTime|WaitTime'; sleep 4; adb logcat -d -s ActivityTaskManager MorsegramPerf | grep -E 'Displayed|Fully drawn|TTID|TTFD|MlKit'; done
  # scroll lista chat / chat con media: 10 fling identici, poi jank % e percentili
  adb shell dumpsys gfxinfo $PKG reset; for i in $(seq 10); do adb shell input swipe 540 1600 540 400 300; sleep 0.7; done; adb shell dumpsys gfxinfo $PKG framestats | grep -E 'Janky|percentile|Number'
  # memoria prima/dopo la cache immagini (patch 23)
  adb shell dumpsys meminfo $PKG | grep -E 'TOTAL PSS|Java Heap|Graphics'
  # Perfetto (profileable: anche in release) → trace_processor --run-metrics android_startup; ui.perfetto.dev per bindApplication/activityStart/Choreographer#doFrame
  adb shell perfetto -o /data/misc/perfetto-traces/ms.pftrace -t 15s sched freq idle am wm gfx view binder_driver dalvik input res; adb pull /data/misc/perfetto-traces/ms.pftrace
  ```
  Riportare mediana e P90 di TTID/TTFD, jank % e P50/P90/P95/P99 dei frame per U / M0 / M1 / M1+BP; successo = M1+BP batte U su cold TTID, TTFD, apertura chat e jank % su entrambe le liste. Controllo di regressione a ogni rebase: stessa tabella M0 vs M1. Verificare anche l'assenza di `MlKitContext has not been initialized` usando l'editor media (ritaglio sticker, foto) entro 2 s dall'avvio e da una bubble.
- **Stato verifica (20/10/2026, review S2)**: build afatDebug ok, manifest fuso conforme al punto 10 della checklist (profileable 1, EmojiCompatInitializer 0, MlKitInitProvider 0, Firebase/ProfileInstaller/ProcessLifecycle/MlKitComponentDiscoveryService 1, largeHeap 1); call site ML Kit non auto-inizializzanti solo nell'editor media (`PhotoView.segmentImage` :170, `StickerMakerView` :933/:969), raggiungibili solo dopo un resume → coperti dal differimento 1,5 s di `StartupReporter` (safety net `ActivityLifecycleCallbacks` anche per `BubbleActivity`). Da verificare sul dispositivo: TTFD/"Fully drawn" in logcat, assenza di `MlKitContext has not been initialized` usando l'editor entro 2 s dall'avvio e da una bolla; `bundleAfatRelease` (R8 full mode sui gate) non ancora eseguito; `GIFTS_HIDDEN` lascia le action cell dei messaggi regalo (`ChatActionCell` :924-931) senza lo sticker animato del pack (solo locale). `PERF_LOG` runtime (`perf.log`) senza UI.
- **Differito al patch "feature hiding"** (tetto file del perimetro, 22 file): gating Stories (`StoriesController.loadAllStories/loadStories/loadHiddenStories`, +3 righe: salva la lettura DB + 3 richieste a ogni apertura lista chat, ma per non far ricomparire la cella storie serve anche forzare la visibilità in `DialogsActivity` e ignorare gli update in `processUpdate/putStories`, quindi va fatto insieme alla UI) e wallet (`AppGlobalConfig.ConfigBoolean.get` → `MorsegramGates.configBoolean`, +1 riga: `GramWallet` è già lazy, 0 ms all'avvio, serve solo a nascondere le voci). Opzionali da misurare prima: skip degli slot account vuoti in `ApplicationLoader.postInitApplication` (`SKIP_EMPTY_ACCOUNTS`, 3× MessagesController/ConnectionsManager in meno per chi ha un solo account, rischio medio) e `LiteMode` default senza blur chat (`defaultLiteFlags`, scelta visibile all'utente). ToS: anche quando arriverà, il gating Stories equivale a un client senza supporto storie (nessuna visualizzazione simulata né soppressa); regali/billing = questo utente non compra, gli altri non vedono nulla di diverso; da rivedere prima della pubblicazione la policy Play per app con flusso d'acquisto non-Play (in dubbio nascondere del tutto la UI d'acquisto Premium, già in TODO).

## Velocissimo (B) — Baseline profile
Modulo nostro `TMessagesProj_Baseline` (`com.android.test` su `:TMessagesProj_App`, Kotlin; `androidx.benchmark:benchmark-macro-junit4:1.5.0` + `uiautomator:2.4.0` + `androidx.test.ext:junit:1.3.0`; plugin `androidx.baselineprofile` = `benchmark-baseline-profile-gradle-plugin:1.5.0` nel root `build.gradle`, min AGP 8.0, testato fino a 9.x; `androidx.profileinstaller:profileinstaller:1.4.1` esplicito nell'app). 0 righe Java upstream; perimetro (patch 44-46): `TMessagesProj_App/build.gradle` +4 (apply plugin, profileinstaller, one-liner nel `variantFilter`, one-liner `baselineProfile {}` con marcatore in coda), `settings.gradle` +1, `build.gradle` +1 (tot. +6 righe, 0 file nuovi nel perimetro). Sorgenti: `TMessagesProj_Baseline/src/main/java/it/iotatec/morsegram/baseline/` — `BaselineProfileGenerator` (test `startup` → startup-prof, `chatListAndChat` → baseline-prof), `StartupBenchmark`, `ChatListScrollBenchmark`, `MorsegramUi` (gesti condivisi: la lista chat è il primo nodo `scrollable` della finestra, le view upstream non hanno id risorsa).
- **Cosa crea il plugin** (verificato a configurazione, 20/10/2026): nell'app i build type `nonMinifiedRelease` (copia di `release` senza R8/shrink, `profileable`, firma `signingConfigs.debug` = stesso keystore di release → l'APK si installa sopra l'app già loggata senza perdere l'account) e `benchmarkRelease` (R8 come release, profileable). Li crea per **ogni** build type non-debuggable, quindi anche `nonMinifiedStandalone`/`benchmarkStandalone`; il manifest release (`AndroidManifest_SDK23.xml`) viene copiato nei nuovi source set. Varianti app risultanti: `afat{NonMinified,Benchmark}{Release,Standalone}` + `bundleAfat{NonMinified,Benchmark}Release`: il `variantFilter` upstream deve lasciarle passare (il plugin registra callback per variante e fallisce a configurazione con "Callbacks for application variants [bundleAfatBenchmarkRelease] were not executed" se le filtra); nessuna viene costruita se non richiesta. Il producer è agganciato alla sola `afatRelease` (`variants { afatRelease { from(project(':TMessagesProj_Baseline')) } }`): con `mergeIntoMain` il profilo finisce in `src/main/generated/baselineProfiles/` e vale per tutti i flavor/build type; la forma globale `baselineProfile project(…)` fa fallire `mergeBaselineProfile` su `afatStandalone`/`bundleAfatRelease` (il modulo test ha solo il flavor `afat`, build type release). Il modulo test disabilita da sé le proprie varianti debug/release: resta `afatNonMinifiedRelease` (profilo) e `afatBenchmarkRelease` (misure).
- **Costo build**: la generazione costruisce `afatNonMinifiedRelease` dell'app → libreria `:TMessagesProj` in `release` (CMake RelWithDebInfo per le 4 ABI, **condiviso** con release/benchmarkRelease: nessuna build NDK in più rispetto a una release; la prima volta è comunque la build nativa completa, 30-60 min). Con `-Pandroid.injected.build.abi=arm64-v8a` solo l'ABI del device. La build debug del telefono (`assembleAfatDebug`) non costruisce nulla di nuovo; la generazione NON parte mai durante una build (`automaticGenerationDuringBuild = false`, `saveInSrc = true`).
- **Generazione** (non eseguita in questo stato: nessun device telefono; due strade, equivalenti nel risultato):
  ```bash
  # A) Z Fold collegato via adb (API ≥ 33: senza root; con l'account già loggato il profilo copre lista chat + prima chat, senza account solo avvio + login).
  #    ATTENZIONE: spegnere prima l'emulatore Wear (emulator-5556): con useConnectedDevices il plugin installerebbe l'app telefono lì.
  adb devices; adb shell getprop ro.build.version.sdk          # un solo device, ≥ 33
  ../wear-build.sh :TMessagesProj_App:generateBaselineProfile -Pandroid.injected.build.abi=arm64-v8a
  # B) Gradle Managed Device: emulatore headless "Pixel 6" API 34 immagine aosp (arm64 su Apple Silicon), creato e scaricato da Gradle al primo run
  #    (serve ~/Library/Android/sdk/emulator, presente; licenze SDK accettate). Nessun account → profilo solo avvio + schermata di login.
  ../wear-build.sh :TMessagesProj_App:generateBaselineProfile -PMORSEGRAM_GMD=true -Pandroid.injected.build.abi=arm64-v8a
  # output (committare, contengono solo firme di classi/metodi): TMessagesProj_App/src/main/generated/baselineProfiles/{baseline-prof,startup-prof}.txt
  ```
  Catena interna: `:TMessagesProj_Baseline:connectedAfatNonMinifiedReleaseAndroidTest` (GMD: `pixel6Api34AfatNonMinifiedReleaseAndroidTest`) → `collectAfatNonMinifiedReleaseBaselineProfile` → `:TMessagesProj_App:mergeBaselineProfile` → `copyBaselineProfileIntoSrc` → `generateBaselineProfile` (con `mergeIntoMain` non esistono task per variante tipo `generateAfatReleaseBaselineProfile`). UiAutomator non può fare il login: per un profilo utile usare il Fold già loggato; `BaselineProfileRule` resetta solo la compilazione ART dell'app (`cmd package compile --reset`), non i dati.
- **Macrobenchmark** (solo device fisico: su emulatore `MacrobenchmarkRule` rifiuta di girare; variante `afatBenchmarkRelease` = R8 come release, profileable):
  ```bash
  ../wear-build.sh :TMessagesProj_Baseline:connectedAfatBenchmarkReleaseAndroidTest -Pandroid.injected.build.abi=arm64-v8a -Pandroid.testInstrumentationRunnerArguments.class=it.iotatec.morsegram.baseline.StartupBenchmark
  ../wear-build.sh :TMessagesProj_Baseline:connectedAfatBenchmarkReleaseAndroidTest -Pandroid.injected.build.abi=arm64-v8a -Pandroid.testInstrumentationRunnerArguments.class=it.iotatec.morsegram.baseline.ChatListScrollBenchmark
  # risultati: TMessagesProj_Baseline/build/outputs/connected_android_test_additional_output/**/*-benchmarkData.json (+ tracce Perfetto)
  ```
  `StartupBenchmark` (StartupMode.COLD ×10): `coldStartNoProfile` (CompilationMode.None = install adb senza dexopt) vs `coldStartBaselineProfile` (Partial(BaselineProfileMode.Require): fallisce finché l'APK non contiene il profilo) vs `coldStartFullAot` (limite teorico); metriche `timeToInitialDisplayMs` (TTID) e `timeToFullDisplayMs` (TTFD, da `reportFullyDrawn` di `StartupReporter`). `ChatListScrollBenchmark` (WARM ×5, `FrameTimingMetric`): `frameDurationCpuMs`/`frameOverrunMs` P50/P90/P95/P99 su fling lista chat + apertura prima chat + fling messaggi, stessi gesti del generatore. Sono la riga M1+BP del protocollo di misura qui sopra.
- **Come arriva all'utente**: Play → `assets/dexopt/baseline.prof` nell'AAB → DM all'installazione (API ≥ 28), ART compila `speed-profile` subito; install adb/sideload → `ProfileInstallerInitializer` (manifest fuso, punto 10 della checklist) scrive il profilo al primo avvio e ART lo compila al prossimo bg-dexopt (forzare: `adb shell cmd package compile -r bg-dexopt it.morsegram.app`; verifica `adb shell dumpsys package it.morsegram.app | grep -A3 'Dexopt state'` → `speed-profile`). `dexLayoutOptimization = true`: R8 mette le classi di `startup-prof.txt` nel dex primario (solo release/benchmarkRelease). Build debug: profilo ignorato.
- **Guadagni attesi** (da misurare M1 vs M1+BP con il protocollo sopra): i numeri tipici pubblicati da Google sono −15…−30 % sul cold start (TTID) e jank quasi azzerato al primo scroll (niente JIT di `DialogCell`/`ChatMessageCell`/`RecyclerListView` al primo bind), prima apertura chat più rapida. Per Telegram l'avvio è dominato da cose che il profilo non tocca (dlopen di libtmessages 43 MB, `postInitApplication` per 4 slot account, `Theme`): attendersi la fascia bassa su TTID (−10…−20 %) e il grosso su TTFD e sui percentili alti dei frame. Un profilo generato senza account (solo login) vale ~metà.
- **Rebase**: rigenerare dopo ogni drop upstream (regole con firme sparite vengono ignorate in silenzio: il profilo decade senza crash) e ricontrollare che `variantFilter` e i `sourceSets.release` dell'app esistano ancora con lo stesso nome; `grep -c '<morsegram> S5' TMessagesProj_App/build.gradle` → 4.
- Non fatto: generazione e misure (nessun device telefono in questo stato), `bundleAfatRelease` con il profilo dentro (verificare `assets/dexopt/baseline.prof` nell'AAB con bundletool quando il profilo esiste). Verificato (review S4/S5, 20/10/2026): `assembleAfatDebug` con il plugin applicato (il `TelegramBuildAppPlugin`/`TelegramStringsTask` di buildSrc è per-variante e generico: nessun task baseline nella build debug), `compileAfatNonMinifiedReleaseKotlin` del modulo test, dry-run di `generateBaselineProfile` (adb e GMD) e di `connectedAfatBenchmarkReleaseAndroidTest`.

## Trascrizione vocali on-device (mission 5)
Package `it.iotatec.morsegram.voice` (modulo libreria), patch 42-43 (+4 righe): `LocalTranscriber` (API statica dei 3 hook + coda dei job, uno alla volta: `SpeechRecognizer` è single-session), `SpeechSession` (una sessione `SpeechRecognizer` su un intervallo di PCM alimentata via `ParcelFileDescriptor.createPipe()` + `RecognizerIntent.EXTRA_AUDIO_SOURCE`, `@RequiresApi(33)`), `PcmDecoder` (`MediaExtractor` + `MediaCodec` sincrono → PCM16 mono 16 kHz su file + RMS per frame da 100 ms), `VoiceSettings` (prefs `voice.*` in `MorsegramPrefs.global()`). Solo Android 13+: sotto, `canTranscribe` è `false` e tutto resta upstream (nessun percorso API 33 raggiungibile; lint `NewApi` soppresso a livello classe in `LocalTranscriber`).
- **Flusso**: bind della bolla → `isFreeTranscribeInChat` (42a, O(1) su flag statici: motore e probe calcolati una volta su `globalQueue`, `updateTranscriptionLock` quando il check finisce) → bottone visibile, trial "aperto", niente lucchetto. Tap → `transcribePressed` ramo di rete → `LocalTranscriber.start` (42b): bolla aperta subito con «Trascrizione in corso…» (persistita con `MessagesStorage.updateMessageVoiceTranscription(dialogId, id, "", owner)`, `open=true`, `final=false`), download se manca il file (`FileLoader.loadFile` PRIORITY_HIGH, timeout 60 s, **senza riproduzione**: il vocale non viene marcato come ascoltato), decodifica su thread proprio in `cache/morsegram_stt_<key>_<t>.pcm`, probe di sicurezza (una volta per motore/fingerprint), `checkRecognitionSupport` (cache 1 h; modello mancante → bulletin «Modello lingua non installato» + «Scarica» → `triggerModelDownload`, con esito su API 34+), sessioni per segmenti ≤ 50 s tagliati sul frame più silenzioso degli ultimi 15 s (ripartenza dall'offset consumato se il riconoscitore chiude prima: `accepted − pipeCapacity`, overlap ≤ 128 ms con `F_SETPIPE_SZ` 4 KB, ≤ 2 s se il fcntl è rifiutato), parziali nella bolla con throttle 300 ms, segmenti finali persistiti, chiusura con `TranscribeButton.finishTranscription(m, SENTINEL_ID, testo)` = stesso percorso del server (`voiceTranscriptionFinal`, persistenza, `voiceTranscriptionUpdate`). `isTranscribing` (42c) tiene spinner e bolla aperta. `voiceTranscriptionId` resta 0 (niente «Valuta trascrizione»); `SENTINEL_ID` (−0x4D6F727365) viaggia solo come `args[1]` perché l'observer di `ChatActivity` con `args[1] != null` ricerca il messaggio per `(dialogId, id)` quando l'istanza non è in lista (chat riaperta a metà lavoro); con `0` aggancerebbe il primo messaggio con `voiceTranscriptionId == 0`.
- **Modalità** (`voice.mode`): AUTO (default) = on-device per i non-Premium, server Telegram per i Premium (percorso `messages.transcribeAudio` intatto, zero cambi sul wire); LOCAL = sempre on-device; TELEGRAM = solo upstream. Lingua `voice.lang` ("" = lingua dell'app normalizzata a lingua-REGIONE, `it`→`it-IT`; fallback alla lingua di sistema se il modello manca). `voice.allowSystem` (default **off**): riconoscitore di sistema `createSpeechRecognizer` + `EXTRA_PREFER_OFFLINE` quando manca quello on-device, **può usare la rete** (dichiarato in `MorsegramVoiceAllowSystemInfo`/`MorsegramVoiceInfo`). `voice.probe`: `<hash(FINGERPRINT)|pkg:versione…|od/sys>=ok|ko`.
- **Privacy / ToS (verificato 20/10/2026, review S4)**: nessuna request nuova né modificata, nessun upload (`grep -n 'sendRequest\|ConnectionsManager\|Http\|Socket\|TL_\|upload' voice/*.java` → solo javadoc); audio elaborato da `SpeechRecognizer.createOnDeviceSpeechRecognizer`, mai riprodotto (`FileLoader.getPathToMessage`, mai `MediaController`); PCM temporanei cancellati a fine/errore/annullamento, file di silenzio dopo la probe, orfani al bootstrap con `warmUp()`; il microfono non viene mai aperto dall'app: l'audio entra solo da `EXTRA_AUDIO_SOURCE` (descrittore di pipe), `checkRecognitionSupport`/`triggerModelDownload` non avviano sessioni. ToS 1.5 (no training) non implicato: sola inferenza on-device sull'audio ricevuto dall'utente; 1.4: stato «ascoltato», letture, typing, online identici a upstream. Nessun permesso nuovo (`RECORD_AUDIO` già presente, serve solo al servizio di sistema per aprire la sessione). Play Data safety: dichiarare «audio elaborato sul dispositivo».
- **Probe di sicurezza** (`SpeechSession` + `LocalTranscriber.probe`): 3 s di silenzio PCM nella pipe (96 KB: più della pipe di fallback da 64 KB, così «EOF accettato» implica letture del servizio); «letto» = byte accettati oltre la capacità della pipe (il buffer assorbe i primi `pipeCapacity` byte anche senza lettore) oppure EOF. `ERR_NO_PROGRESS` (6 s senza letture dopo `onReadyForSpeech`, 20 s se il servizio non diventa mai pronto: cold start del modello) **o** sessione conclusa (NO_MATCH/SPEECH_TIMEOUT/risultati) senza aver letto il descrittore ⇒ il servizio ha ascoltato altro (microfono): `voice.probe=<key>=ko`, motore spento per quel key (riga di stato «non disponibile», bottone upstream), job in coda chiusi. Timeout senza letture né `ready` = inconclusiva (non persistita, il prossimo job ripete). Reset: `LocalTranscriber.resetProbe()` (da cablare sul tap della riga di stato) o cambio fingerprint/versione dei pacchetti (`voice_recognition_service`, `com.google.android.tts`, `com.google.android.as`); un ko del riconoscitore di sistema non blocca quello on-device e viceversa (suffisso `|od`/`|sys`).
- **Annullamento**: chiusura della bolla (tap → `transcribePressed(open=false)` → `voiceTranscriptionUpdate` con `args[3] == false`; i nostri post hanno sempre `open=true` finché il job esiste) ⇒ job abortito, nessun bulletin, PCM cancellato. Chiusura della **chat** non annulla (comportamento identico alla request server upstream: continua, persiste, il testo compare alla riapertura via `SENTINEL_ID`); API disponibili: `cancel(m)`, `cancelDialog(dialogId)`, `cancelAll()` — l'hook opzionale di 1 riga in `ChatActivity.onFragmentDestroy` è fuori budget e **non** applicato.
- **Decoder**: nessun reader Opus nativo in `MediaController`/`jni/audio.c` (solo startRecord/writeFrame/stopRecord/isOpusFile/cropOpusFile/joinOpusFiles/getWaveform): `MediaExtractor` + `MediaCodec` (OGG/Opus → 48 kHz, videomessaggi rotondi → traccia AAC), downmix mono, FIR passa-basso 63 tap Hamming (taglio 6,4 kHz) + interpolazione lineare (48→16 kHz = decimazione 3:1 esatta), timeout 30 s + 2× durata, cancellabile. Durata massima 20 min (`MAX_SECONDS`, ≈ 38 MB di PCM in cache). File OGG esotici → «Trascrizione non riuscita».
- **Pagina impostazioni** (sezione «Vocali» fra Pieghevole e Privacy in `MorsegramSettingsActivity`, da cablare; stringhe già presenti): `HeaderCell` `MorsegramSettingsVoice`; `TextSettingsCell` `MorsegramVoiceMode` valore `VoiceSettings.modeLabel(VoiceSettings.mode())` → `AlertsCreator.createSingleChoiceDialog(activity, VoiceSettings.modeLabels(), …, VoiceSettings.mode(), (d, which) -> { VoiceSettings.setMode(which); refresh(); })`; `TextSettingsCell` `MorsegramVoiceLanguage` valore `VoiceSettings.languageLabel()` → scelta singola con `languageChoiceLabels()` / `languageChoiceIndex()` / `setLanguageChoice(which)`; `TextCheckCell` `MorsegramVoiceAllowSystem` ↔ `VoiceSettings.allowSystem()` / `setAllowSystem(!…)`; `TextSettingsCell` `MorsegramVoiceStatus` valore `VoiceSettings.probeStatus()` (asincrono: `refresh()` in `onResume`; tap → `LocalTranscriber.resetProbe()`); `TextInfoPrivacyCell` `MorsegramVoiceInfo` + " " + `MorsegramVoiceAllowSystemInfo`. Sotto Android 13 nascondere la sezione o lasciare solo lo stato (`probeStatus()` = «Richiede Android 13»).
- **Bootstrap**: `LocalTranscriber.warmUp()` in `MorsegramApp.onCreate` (check motore su `globalQueue` + pulizia dei `morsegram_stt_*.pcm` orfani); senza, il check parte al primo bind di una bolla vocale (bottone in stato upstream finché non arriva `updateTranscriptionLock`) e gli orfani restano in cache.
- **Spike go/no-go sul Fold (SM-F971B, Android 13+; log tag `[morsegram-voice]` con `BuildVars.LOGS_ENABLED`) — da fare prima di spedire**: (1) `SpeechRecognizer.isOnDeviceRecognitionAvailable()` deve essere `true` (log `engine check: onDevice=…`; `adb shell settings get secure voice_recognition_service`, `adb shell dumpsys speech_recognition`); se `false` e `voice.allowSystem` off il bottone resta upstream. (2) `EXTRA_AUDIO_SOURCE` onorato: il primo job esegue la probe → atteso `probe ok`; `watchdog: no progress` o `probe finished without reading` ⇒ `voice.probe=…=ko`, bulletin «Trascrizione non disponibile»: **no-go** (il fallback al riconoscitore di sistema può usare la rete Google, contro la mission privacy); verificare che l'indicatore privacy del microfono non si accenda mai. (3) modello `it-IT` offline installato (Impostazioni › Google › Speech Services by Google › lingue offline): log `support for it-IT: installed=[…]`; mancante ⇒ bulletin + «Scarica». (4) sessione segmentata onorata? attesi `onSegmentResults`/`onEndOfSegmentedSession`; altrimenti `onResults` chiude presto e il loop riparte da `accepted − pipeCapacity` (overlap ≤ 128 ms, parola doppia possibile al confine). (5) Matrice: vocale it 10 s / 90 s (taglio sui silenzi) / 10 min; vocale en con app in italiano (override lingua); videomessaggio rotondo (AAC); vocale non scaricato (Wi-Fi off → on, timeout 60 s); account Premium ⇒ percorso server intatto in AUTO e on-device in LOCAL; chiusura della bolla a metà ⇒ job abortito; chiusura della chat a metà ⇒ job continua, testo alla riapertura; rotazione/piega durante il lavoro; modello rimosso ⇒ bulletin + `triggerModelDownload` (API 34+: bulletin «Modello lingua installato»). (6) `RECORD_AUDIO` negato ⇒ `ERROR_INSUFFICIENT_PERMISSIONS` mappato su «non disponibile» (verificare se il percorso da descrittore richiede davvero il permesso). Su AVD con Google Speech Services si testa la macchina a stati (pipe, watchdog, ripartenza); la disponibilità on-device Samsung solo sul Fold.
- **Limiti noti**: `F_SETPIPE_SZ` (1031) hardcoded e best effort; chiave job `Objects.hash(account, dialogId, id)` (collisione teorica → secondo tap ignorato); risultato vuoto ⇒ bolla finale vuota + bulletin «Nessun parlato riconosciuto»; FIR in Java ≈ 0,5 s per minuto di audio su thread proprio; bulletin via `BulletinFactory.global()` (nessuno se non c'è un fragment visibile).

## Chat nascoste (mission 4)
Package `it.iotatec.morsegram.hidden` + `MorsegramMenu` + `MorsegramNotifications`; patch 26-41 (+16 righe, 14 hook one-line + 2 righe modificate). Puro filtro UI locale: le chat nascoste restano in `allDialogs`/`dialogs_dict`, ricevono update, letture, bozze, typing e online esattamente come prima; nessuna request evitata, alterata o aggiunta; nessun filtro di update.
- **Stato** (`HiddenChats`): per account, chiave `hidden.ids` (CSV di dialog id, per **user id**) in `MorsegramPrefs.account(slot)`; in memoria array ordinato immutabile per slot (copy-on-write), `isHidden` lock-free O(log n) da qualunque thread (sortDialogs sull'UI, `calcUnreadCounters` sulla storageQueue, notifiche sulla notificationsQueue). Il filtro è a monte di tutte le liste derivate: 1 riga in `sortDialogs` (patch 26) toglie il dialogo da `dialogsByFolder`/community/forward/serverOnly/users/groups/channels/forBlock e da `unreadUnmutedDialogs`, accumulandolo in `HiddenChats.hidden[slot]` (lista viva della sezione, ordinata come `allDialogs`, pin locali inclusi, ricostruita a ogni pass; azzerata anche al cambio utente nello slot). `getAllDialogs()` (patch 28) restituisce una copia filtrata con cache per pass; `includesDialog` (patch 27) esclude dalle cartelle. Ogni modifica = un solo `commit`: `sortDialogs(null)` + `dialogsNeedReload`, `resetAllUnreadCounters(false)` sulla storageQueue, `showNotifications()` + `updateBadge()`, `deleteNotificationChannel`, `removeDynamicShortcuts` `sdid_/ndid_`, `DELETE FROM search_recent`, hint/direct share potati in memoria (observer `reloadHints`; **mai** `removePeer`/`contacts.resetTopPeerRating`). `canHide`: esiste in `dialogs_dict`, non riga Archivio/community/self-chat.
- **Lucchetto** (`HiddenLock`): PIN Morsegram device-wide 4-8 cifre (separato dal passcode Telegram), PBKDF2-SHA512 nativo (`Utilities.computePBKDF2`, 100k iterazioni, salt 16 B `Utilities.random`), confronto `MessageDigest.isEqual`, backoff persistito 5/10/…/30 s dal 3° errore; biometria `androidx.biometric` `BIOMETRIC_STRONG` su `LaunchActivity.instance` (pattern `PasscodeView.checkFingerprint`, executor main, negativo "Usa PIN"); sessione solo in memoria con auto-lock via `ActivityLifecycleCallbacks` (`install` da `MorsegramApp.onCreate`): timeout `hidden.lock.timeout` 0 / 60 / 300 / 1800 / −1 s (default 60) misurato dalla pausa dell'ultima activity; `lock()` chiude i fragment delle chat nascoste sui 3 `INavigationLayout` di `LaunchActivity` e nel `rightSlidingDialogContainer` (come un "indietro") e toglie `FLAG_SECURE`. Senza PIN (rimosso dall'utente) le chat restano nascoste dalle liste ma si aprono senza lucchetto; nascondere richiede un PIN (setup al primo "Nascondi"), mostrare richiede lo sblocco. UI: `HiddenLockSheet` (BottomSheet: PIN + biometria automatica + conto alla rovescia del backoff) e `HiddenPinDialog` (due campi) installati come presenter; fallback ai dialoghi di `HiddenLock` se il presenter lancia.
- **Gate** (`HiddenGate`, patch 38-40): prima istruzione di `onFragmentCreate` in `ChatActivity` (solo `chatMode == 0`), `TopicsFragment`, `ProfileActivity`: nascosta e bloccata → `return false` (nessun fragment, nessun I/O), lucchetto fuori dal ciclo di presentazione, poi lo **stesso** fragment con copia degli stessi argomenti; in bolla (`BubbleActivity`) abortisce senza presentare. Nascosta e sbloccata → `FLAG_SECURE` e prosegue identica a una chat normale.
- **Notifiche** (`MorsegramNotifications`, patch 30-33): solo `NotificationCompat.Builder` locali dopo che la push è stata ricevuta e processata (`processNewMessages` invariato): "Morsegram / Nuovo messaggio" (chiavi `AppName` + `MorsegramNewMessage`, mai `NotificationHidden*`/`YouHaveNewMessage` che possono dire "Telegram" dal language pack), niente `MessagingStyle`/persone/avatar/azioni/`RemoteInput`/bolla/shortcut/locus; restano gruppo, sortKey, canale, `contentIntent` (tap → chat → gate → lucchetto) e bridge Wear senza azioni. Storie: mascherata se **qualsiasi** autore in `storyPushMessages` è nascosto. Il badge launcher (`setNumber(total_unread_count)` e i rami `showBadgeMuted` su `allDialogs` :1796/:1818) conta ancora i non letti delle chat nascoste (hook H7 non aggiunto: solo un numero).
- **Sezione** (`HiddenChatsActivity extends DialogsActivity`, 0 righe upstream): `folderId = 7777`, `dialogsType DEFAULT` → eredita back, titolo, una pagina, niente FAB/tab/hint/permessi; `getDialogsArray` → `HiddenChats.hiddenDialogs(slot)`; nessuna request per il folder fittizio (`setDialogsLoadOffset(7777, MAX_VALUE…)` + `setPinnedDialogsLoaded(7777, true)` **prima** di `super.onFragmentCreate`, poi `loadDialogs(7777, -1, 100, true)` dalla cache vuota → end-reached); si chiude quando vuota (`dialogsNeedReload`) o bloccata (`onResume`); menu `⋯` ritargettato (Blocca ora / Impostazioni Morsegram / Come funziona) come fa l'Archivio. Apertura sempre da `HiddenChatsActivity.open` (voce `⋯` "Chat nascoste", pagina Morsegram › Chat): PIN/biometria se bloccata. Menu: "Nascondi chat"/"Mostra chat" nel menu anteprima long-press (Fold chiuso) e nell'overflow `⋯` dell'action mode (tablet/Fold aperto), via `MorsegramMenu` dalle 3 righe S1.
- **ToS 1.4 (verificato 20/10/2026, review S6)**: nessun hook e nessuna classe nostra tocca `markDialogAsRead`/`readHistory`, `account.updateStatus`, `sendTyping`, `processUpdates`/`getDifference`, `sendRequest`, `notify_settings`; i gate ritornano `false` prima di qualunque I/O e ripresentano lo stesso fragment; le notifiche cambiano solo builder locali; i contatori sono locali. Unico effetto sul wire trovato e **corretto** dalla review (patch 29): `reorderPinnedDialogs` (`force=true`, inviato dopo ogni pin/unpin/riordino dalla lista) costruiva l'ordine da `getDialogs(folderId)` e avrebbe fatto spinnare dal server le chat nascoste pinnate; ora l'ordine include le nascoste pinnate al loro `pinnedNum` e `loadPinnedDialogs` riallinea anche loro. Residuo locale innocuo: `pinDialog` calcola `maxPinnedNum` sui soli pin visibili (possibile parità di `pinnedNum` con un pin nascosto → ordine deciso dal comparatore nostro/data, solo cosmetico). Da evitare per sempre: "segna come letto solo dopo sblocco", ritardi di lettura, soppressione typing/online, filtro update, `resetTopPeerRating`.
- **Audit leak (20/10/2026)** — `grep -rn 'getAllDialogs()\|dialogsForward\|dialogsServerOnly\|dialogsUsersOnly\|dialogsGroupsOnly\|dialogsChannelsOnly\|dialogsCanAddUsers\|getDialogs(\|dialogsByFolder\|\.allDialogs' ui/ messenger/`: tutte le liste derivate da `sortDialogs` sono pulite (`DialogsActivity` picker/onlySelect, `ShareAlert` :2920, `InviteMembersBottomSheet`, `EditWidgetActivity`, `WalletSendSelectSender`, `LimitReachedBottomSheet`, `DialogCell` :1108, `ChatPullingDownDrawable` :666/:698, `MainTabsActivity`), `getAllDialogs()` è filtrato per tutti i 14 chiamanti in `ui/`+`messenger/`, la ricerca (locale H9, globale H10/H11) e i contatori (H8) pure. **Residui noti** (richiederebbero righe upstream o sono dati del server): `NotificationsController` :1796/:1818 legge `allDialogs` direttamente per il badge launcher (solo un numero); `SharedMediaLayout` tab "Chat" dei Messaggi salvati (`SavedMessagesController.allDialogs`: peer da cui si sono inoltrati messaggi, nome+avatar); ricerca globale per `@username` (`contacts.search`, dati pubblici, il tap passa dal gate); gruppi in comune nel profilo di un altro utente (`messages.getCommonChats`); eccezioni notifiche in Impostazioni › Notifiche; `ContactsController.contacts` (Contatti, nuovo gruppo); `CallLogActivity` e notifiche VoIP; riga storie (`DialogStoriesCell`) e `StoriesController`; canale notifiche per-chat ricreato col nome al prossimo push se esistono impostazioni custom; `FileLog` con `LOGS_ENABLED`; app Wear standalone. Dentro la sezione: swipe sinistro = azione upstream (`addDialogToFolder` verso folder 0: no-op visivo, `folders.editPeerFolders` solo per le archiviate), riga storie e ricerca ereditate dalla lista principale (la ricerca non trova le nascoste), "Elimina" chiude la sezione via `folderBecomeEmpty(7777)`, id nascosti di chat non più caricate (gruppo lasciato) → cella benvenuto invece di chiusura (nessuna potatura automatica). Non previsto: "PIN dimenticato" (policy da decidere), voce "Aggiungi chat" (picker) in impostazioni.
- **Verifica senza dispositivo**: BiometricPrompt, tastiera nel foglio, auto-lock con activity esterne (con timeout 0 anche un picker/camera/chooser di sistema blocca la sessione: la chat nascosta aperta viene chiusa al rientro), `removeFragmentFromStack` sul pannello destro del Fold (`needCloseLastFragment` mostra `backgroundTablet`), notifiche mascherate su Wear/Auto/Samsung sono verificati solo per lettura.

## Android Auto (mission 9) — due percorsi separati
Requisito: «app completa, scelgo la chat dall'head unit, ascolto e mando vocali». Google pubblica il *templated messaging* solo in labs, quindi la funzione è spaccata in **due percorsi** che vivono nello stesso APK ma non si incontrano: quello che si può spedire su Play e quello per il testing interno. Entrambi passano dagli stessi due cancelli (`MorsegramAutoCommon`) e da `MediaController`, così la ricevuta "ascoltato" parte come dal telefono (ToS 2.1).

| | **Produzione (GA su Play)** | **Labs (solo internal/closed testing)** |
|---|---|---|
| Superficie | app **media**: `MediaBrowserService` upstream (`org.telegram.messenger.MusicBrowserService`) + messaggistica via **notifiche** (`@xml/morsegram_auto_desc`) | app **templated**: `CarAppService` categoria MESSAGING (`@xml/morsegram_auto_desc_labs`) |
| Scelta chat | albero media: nodi `Vocali` / `Non letti` → chat → vocali | scheda **Chat**: lista chat vera (ordine del telefono), **Cerca chat** (dettatura dell'host), selettore account |
| Ascolto vocali | sì, dai controlli media dell'auto (`Riproduci tutti` accoda in ordine cronologico) | sì, `VoicePlaybackScreen` (pausa/stop, precedente/successivo, auto-avanzamento) |
| Lettura messaggi | la notifica, letta dall'host | `ConversationItem`: l'host legge ad alta voce, "rispondi" dettato e "segna come letto" sono suoi |
| **Invio vocali** | **no** (un'app media non ha il microfono dell'auto) | **sì**, `CarAudioRecord` → encoder Opus nativo → vero vocale Telegram |
| Dove sta il codice | `TMessagesProj/.../it/iotatec/morsegram/auto/` (modulo libreria: ci arriva l'upstream) | `TMessagesProj_CarLabs/.../carlabs/` (modulo opt-in, fuori dalla build normale) |
| Righe upstream | **2** (entrambe in `TelegramMediaSession.java`) | **0** |

**Percorso produzione** — `auto/MorsegramAutoBrowser.java` (791 righe) estende l'albero che l'auto già vede: radice → `Non letti` (se ci sono vocali non ascoltati) + `Vocali` + le chat con file musicali di upstream, invariate; `Vocali` → fino a 50 chat (`<n vocali> · <data>`, avatar tondo solo dalla cache); chat → `Riproduci tutti` + fino a 30 vocali (`<mittente> · <ora>`, `•` se non ascoltato, `· da scaricare` se il file non è in cache). Indice da una sola aggregazione su `media_v4` + `messages_v2.read_state` (lo stato di ascolto **non** sta nel blob di `media_v4`), cache 60 s. Grammatica dei media id: prefisso **`mgv:`** e separatore `:`, mai `_` — `onPlayFromMediaId` upstream fa `split("_")` e pretende 2 pezzi, `getDialogIdFromMediaId` cerca `__CHAT_`: collisione impossibile nelle due direzioni. `auto/MorsegramAutoPlayback.java` pubblica metadati e `PlaybackState` sulla sessione che l'auto lega (nessuno lo faceva: restava a `STATE_NONE`), **solo** per i vocali partiti dall'head unit.

**Percorso labs** — `HomeScreen` è un `TabTemplate` con due sole schede, **Chat** (`ChatsTab` → `CarChats`, paginata sul limite righe dichiarato dall'host) e **Musica**. La scheda Notifiche di prima è stata *sostituita*: mostrava un sottoinsieme della lista chat, e lettura ad alta voce e risposta dettata si sono spostate in `ConversationScreen`. Navigazione unica: lista chat (o `ChatSearchScreen`) → `ConversationScreen` → `VoicePlaybackScreen` (ascolto) / `RecordScreen` (registra e invia). `ConversationScreen` disegna **una** riga `ConversationItem` più la riga ascolto e la riga registra: nessun testo di messaggio a schermo, mai (regola di distrazione). La registrazione (`voice/CarVoiceRecorder.java`) prende il microfono dell'auto via `CarAudioRecord` (16 kHz mono, frame diretti da 1920 B), chiama per reflection i tre native Opus **privati di istanza** di `MediaController` (`startRecord`/`writeFrame`/`stopRecord`: classe nostra, nessuna restrizione hidden-API) e costruisce lo stesso `TL_document` + `TL_documentAttributeAudio(voice=true, duration, waveform)` di `stopRecordingInternal`: è un vocale come quello di qualunque client. Stop ovvio, timeout a 60 s con **auto-stop e non auto-invio** (un vocale spedito non si richiama), un solo tap per Invia/Annulla.

**Condiviso dai due percorsi** — `auto/MorsegramAutoCommon.java` sta nel modulo libreria perché il labs dipende da `:TMessagesProj` e il contrario non è possibile (in produzione il labs non è nemmeno compilato). Contiene **l'unico** filtro delle chat per l'head unit (`allowed(account, dialogId)`: id vuoti, chat segrete, `MorsegramDialogs.isHidden`) — richiamato da tutte e 7 le superfici labs e dal percorso produzione, e rifatto su ogni media id che arriva dall'host, perché l'id l'host lo può ripresentare quando vuole e nel frattempo la chat può essere stata nascosta — più l'**unica** decodifica avatar (file già in cache → bitmap tonda, mai una richiesta di rete) e l'unico formato durata `m:ss`. Il labs ci aggiunge solo cache LRU e incarto in `CarIcon` (`CarAvatars`). Dopo un invio dall'auto, `MorsegramAutoCommon.voicesChanged()` azzera l'indice del percorso produzione, altrimenti la chat comparirebbe sull'head unit solo allo scadere del TTL.

**Cosa spedisce cosa**: la build normale (`assembleAfatDebug` / `bundleAfatRelease`) contiene percorso media + notifiche e **zero** classi `carlabs`; il templated c'è solo con `-PMORSEGRAM_CAR_LABS=true`, da riga di comando, mai in `gradle.properties` né in CI.

## Android Auto labs (Car App Library "templated messaging", opt-in) — confezionamento
Google tiene il templated messaging (`CarAppService` con categoria `androidx.car.app.category.MESSAGING`, `ConversationItem`, schede Notifiche/Musica) in beta/"labs": Play lo accetta solo su **internal/closed testing** e respinge in open testing/produzione le app che dichiarano `<uses name="template"/>` + `CarAppService` MESSAGING. Per questo vive nel modulo opt-in `TMessagesProj_CarLabs/` e **non entra mai in una build normale**: l'opt-in è una proprietà Gradle da riga di comando, non va in `gradle.properties` del repo e CI/release non la passano.

- Modulo: `com.android.library`, namespace `it.iotatec.morsegram.carlabs`, dipende da `:TMessagesProj` + `androidx.car.app:app` 1.7.0 + `app-projected` 1.7.0 + `androidx.media` 1.7.0 (per `MediaControllerCompat`). `TMessagesProj/build.gradle` resta a car.app 1.4.0: Gradle risolve al più alto, in debug coesistono il package `car/` upstream (non referenziato) e il nostro, in release R8 elimina quello upstream.
- Differenze dal codice upstream (`org.telegram.messenger.car`): ogni `Person` ha `key` non nulla (1.7.0 valida `ConversationItem`/`CarMessage`: name+key obbligatori, altrimenti il template viene rifiutato), `ConversationItem.Builder` a 5 argomenti (il no-arg è deprecato), titolo/back via `Header` (`setTitle`/`setHeaderAction` deprecati, `setHeader` richiede Car API 7), `HostValidator` con allowlist `hosts_allowlist_sample` (in debug tutti gli host, per il Desktop Head Unit). Il manifest del modulo dichiara anche `FOREGROUND_SERVICE_CONNECTED_DEVICE` perché il service porta `foregroundServiceType="connectedDevice"` come upstream.

```bash
# build normale (= produzione): nessun CarAppService, descriptor solo notification
./gradlew :TMessagesProj_App:assembleAfatDebug -Pandroid.injected.build.abi=arm64-v8a
# build labs (solo internal/closed testing, Desktop Head Unit): CarAppService MESSAGING + minCarApiLevel 7 + notification+template
./gradlew :TMessagesProj_App:assembleAfatDebug -Pandroid.injected.build.abi=arm64-v8a -PMORSEGRAM_CAR_LABS=true
```
Verifica sul manifest fuso (`TMessagesProj_App/build/intermediates/merged_manifests/afatDebug/processAfatDebugManifest/AndroidManifest.xml`): normale → 0 `CarAppService`, 0 `minCarApiLevel`, `@xml/morsegram_auto_desc`; labs → 1 `CarAppService` (`it.iotatec.morsegram.carlabs.car.MorsegramCarAppService`), `minCarApiLevel` 7, `@xml/morsegram_auto_desc_labs`. Le due build scrivono nello stesso `build/`: dopo una build labs rifare quella normale prima di qualunque upload.

## Assistente sul dispositivo: la dipendenza genai e `play-services-basement`

`com.google.mlkit:genai-prompt` (e il suo `genai-common`) dichiarano **`play-services-basement:18.9.0`**,
mentre tutto il resto del grafo si fermava a 18.5.0 o meno: wallet 19.1.0, maps, location, wearable,
safetynet, recaptcha, integrity, mlkit e `play-services-identity-credentials` chiedono 18.5.0 o meno
(verificato sui `.pom` in cache il 21/10/2026). Gradle risolve al più alto, quindi basement **saliva a 18.9.0
da sé, in entrambe le edizioni e anche con `-PMORSEGRAM_LOCALAI=off`**, perché la dipendenza genai è
dichiarata sempre (senza codice che la referenzi R8 la elimina, ma la risoluzione delle versioni avviene
prima e non dipende dal gate). Basement è la base comune di tutte quelle librerie: un salto di versione
lì sotto non è un dettaglio, ed era invisibile.

**Decisione**: la versione la scegliamo noi e si legge in `TMessagesProj/build.gradle`, riga
`play-services-basement:18.9.0` con marcatore. Non si blocca a 18.5.0 perché genai è compilato contro
18.9.0 e il downgrade sposterebbe il rischio dentro la funzione che vogliamo. Il risultato della
risoluzione è identico a prima: è dichiarato, non cambiato.

**Resta da provare sul telefono** (non provabile in emulatore né senza account): foglio pagamenti/wallet,
mappa delle posizioni, ponte Wear, safetynet/integrity. Quando si tocca la versione, rifare
`../wear-build.sh :TMessagesProj:dependencies --configuration afatDebugRuntimeClasspath | grep basement`
e controllare che non ci sia più di una versione in gioco.

**`genai-schema` non si può togliere.** È un artefatto **alpha** (`1.0.0-alpha1`) che serve al solo output
strutturato, che il nostro codice non usa (solo `GenerateContentRequest`, mai `GenerateTypedContentRequest`),
quindi l'`exclude` sembrava gratis: non lo è. Tre classi interne di `genai-prompt` (`zzaao`, `zzyg`, `zzyh`)
referenziano `com.google.mlkit.genai.schema.guided.GenerableProvider`/`GenerableDetail` — verificato il
21/10/2026 leggendo il bytecode del `classes.jar` dentro l'aar — quindi escluderlo lascerebbe riferimenti
pendenti nel dex, con R8 full mode che li segnala e un `NoClassDefFoundError` possibile proprio sul telefono
dove la funzione gira. La lista completa di ciò che la riga porta nel grafo sta nel commento sopra la
dipendenza, in `TMessagesProj/build.gradle`.

**Il gate `MORSEGRAM_LOCALAI` non arriva al manifest** (difetto noto, aperto). La dipendenza è dichiarata
senza condizioni, quindi il manifest **fuso** conserva le due voci dell'AAR anche con
`-PMORSEGRAM_LOCALAI=off`: `uses-permission com.google.android.apps.aicore.service.BIND_SERVICE` e la
`<queries>` su `com.google.android.aicore` (verificato sul `merged_manifest` di `afatDebug`). Nell'edizione per
Play il codice è inerte ma la scheda dello store mostrerebbe un permesso per una funzione che non c'è. Chiusura
prevista: un secondo manifest (`AndroidManifest-nolocalai.xml`) con `tools:node="remove"` su quelle due voci,
scelto in `TMessagesProj/build.gradle` con la **stessa** espressione del `buildConfigField`, così il flag resta
uno solo; poi riverificare con il grep sul merged manifest di una build con il gate spento. Non fatto in 0.1.4:
l'edizione per Play non è in pubblicazione e la verifica richiede una build dedicata con il gate off.

## TODO (fasi successive)
- [ ] Sostituire `google-services.json` con quello del progetto Firebase Morsegram e registrare la chiave FCM su my.telegram.org/apps.
- [ ] `MORSEGRAM_APP_ID/HASH` reali in `~/.gradle/gradle.properties` (finché mancano, il login usa l'api_id di test upstream: solo per prove).
- [x] Icone alternative (30/10/2026, chiuse in 0.1.15): il selettore "Icona app" di upstream **non** si nasconde — le sue risorse sono sostituite dalle nostre **sei** varianti, quindi mostra il nostro segno e non gli aeroplanini (ToS 2.4). Vedi la sezione «Icone alternative (0.1.15)». Chiusi anche i due punti che erano rimasti aperti: il lucchetto Premium sui tre slot `premium` del selettore di upstream (due righe marcate, `AppIconsSelectorCell:112` e :278, entrambe su `MorsegramIcons.paywalled`, che risponde sulla provenienza dell'artwork e non legge `UserConfig`) e lo scarto dei livelli adattivi rimasti orfani (`raw/morsegram_icons_discard.xml`, 25 risorse): la stima di «~91 KB, da verificare» è ora **misurata a 103.419 byte** di APK, e l'assenza delle 25 risorse è riverificata su build `afatRelease`. Resta aperto solo `:154` (con le funzioni premium bloccate dal server i tre slot escono dall'elenco di *upstream*, non dal nostro) e la copia parallela `AndroidManifest_standalone.xml`.
- [x] Schermata di primo avvio con dichiarazione "client non ufficiale che usa le API Telegram" (ToS 2.2) + accettazione termini (Play UGC) — 0.1.17. `TermsNotice` da `MorsegramApp.onResume` (0 righe upstream): dialogo non annullabile Accetto / Esci / Termini (telegram.org/tos), versione accettata in `terms.accepted`; alzare `TermsNotice.VERSION` per richiederla di nuovo. Da verificare sul telefono: comparsa sopra l'intro al primo avvio e una volta dopo l'aggiornamento dalla 0.1.16.
- [x] Account type del sync adapter contatti = applicationId — 0.1.17. `ContactsController` 5 righe modificate (`MorsegramContacts.accountType()` = `getPackageName()`), `TMessagesProj_App/build.gradle` +1 riga (`androidComponents.onVariants` → `@string/morsegram_account_type`), `TMessagesProj_App/src/main/res/xml/{auth,sync_contacts,auth_menu}.xml` sovrascrivono quelli della libreria (anche `targetPackage` di "Impostazioni account", che apriva Telegram ufficiale). Aggiornando, il vecchio account sparisce e viene ricreato (contatti risincronizzati). Da verificare sul telefono con Telegram ufficiale installato. Perimetro: `ContactsController` e' un file upstream nuovo.
- [ ] Testare: chiamata vocale, push, sponsored message (t.me/SecretAdTestChannel), passkey col nostro api_id.
- [ ] Android Auto: test su Desktop Head Unit con build debug (toggle "Origini sconosciute" in Android Auto › impostazioni sviluppatore), poi da Play internal testing; opt-in form factor Android Auto solo in closed testing (review non bloccante). Vedi ../WEAR-AUTO.md.
- [ ] Wear OS: v1 = notifiche bridged (nessun form factor Wear, nessuno screenshot orologio). Gate app watch ~aprile 2027 (criteri in ../WEAR-AUTO.md).
- [x] CI — 0.1.17: `.github/workflows/guards.yml` (a ogni push/PR: `Tools/ci-guards.sh`, controlli statici in pochi secondi: targetSdk, credenziali fuori dal repo, chiavi en/it anche del source set sideload, chiavi usate e non definite, marcatori, tag = `MORSEGRAM_VERSION`) e `release.yml` (solo da tag `vX.Y.Z`: api_id dai secret con assert `APP_ID != 4` anche sul `BuildConfig` compilato, APK sideload + Wear, `Tools/check-artifact.sh` — ora gira anche su Linux, controlla il targetSdk e non storpia piu' `armeabi-v7a` — SHA256SUMS, release in **bozza**). Senza i secret (`MORSEGRAM_APP_ID`, `MORSEGRAM_APP_HASH`, `RELEASE_KEYSTORE_BASE64`, `RELEASE_STORE_PASSWORD`, `RELEASE_KEY_ALIAS`, `RELEASE_KEY_PASSWORD`) il job si ferma con un avviso e non fallisce; se la release esiste gia' (fatta a mano dal Mac) non la tocca. La build nativa su runner GitHub non e' ancora mai girata.
- [ ] Trascrizione (S4): spike go/no-go sul Fold (sezione «Trascrizione vocali on-device», punti 1-6) prima di spedire; cablare `LocalTranscriber.warmUp()` in `MorsegramApp.onCreate` e la sezione «Vocali» in `MorsegramSettingsActivity` (riga di stato con tap → `resetProbe()`); decidere l'hook opzionale di annullamento alla chiusura chat (`cancelDialog`, 1 riga in `ChatActivity.onFragmentDestroy`, fuori budget); Data safety Play: audio elaborato on-device.
- [ ] Baseline profile (S5): generare sul Fold loggato (`generateBaselineProfile`), committare `src/main/generated/baselineProfiles/`, misurare M1 vs M1+BP, verificare `assets/dexopt/baseline.prof` nell'AAB.

## Aggiornamento in-app (solo build sideload)

Package `it.iotatec.morsegram.update` + sezione "Aggiornamenti" in `MorsegramSettingsActivity`. **Zero righe upstream**: il gancio e' `MorsegramApp.onResume` (gia' chiamato da `ApplicationLoaderImpl`).

- **Perche' solo sideload**: Google Play vieta alle app dello Store di aggiornarsi da se' (Device and Network Abuse). `Updater.isSupported()` legge `BuildConfig.MORSEGRAM_SIDELOAD`, vero solo compilando con `-PMORSEGRAM_SIDELOAD`; essendo una costante `static final`, R8 elimina i rami nella build per Play, dove la sezione impostazioni non compare proprio. La permission `REQUEST_INSTALL_PACKAGES` e' gia' dichiarata da upstream (`TMessagesProj/src/main/AndroidManifest.xml:62`) e serve anche ad aprire gli APK ricevuti in chat: non e' stata aggiunta da noi.
- **Sorgente**: una chat Telegram, di default `me` (Messaggi salvati), configurabile con uno username di canale. Si leggono gli ultimi 40 messaggi (`TL_messages_getHistory`), si prende il documento `.apk` con la versione piu' alta nel nome (`Morsegram-1.2.3-...apk`) e la si confronta con `BuildConfig.MORSEGRAM_VERSION`. Download con il `FileLoader` dell'app: passa dai DC Telegram, nessuna rete esterna.
- **Verifiche obbligatorie prima di installare**, in ordine: sha256 (se la didascalia contiene `sha256=<hex>`), **certificato di firma identico a quello dell'app in esecuzione** (difesa contro un APK ostile pubblicato nella stessa chat), stesso `packageName`, `versionCode` strettamente maggiore. Una sola che fallisce: file cancellato, nessuna installazione, errore esplicito nelle impostazioni.
- **Installazione**: `PackageInstaller` con sessione e `IntentSender`; e' il sistema a chiedere conferma all'utente. Receiver registrato dinamicamente (`RECEIVER_NOT_EXPORTED` su API 33+), `PendingIntent` mutabile come richiede l'API su 31+.
- **Automatismo**: al massimo un controllo al giorno, da `MorsegramApp.onResume`, mai su rete a consumo (`isActiveNetworkMetered`).
- **Pubblicare un aggiornamento**: inviare l'APK nella chat di origine con la versione nel nome; opzionale `sha256=<hash>` nella didascalia.
- **Build**: `./gradlew :TMessagesProj_App:assembleAfatRelease -PMORSEGRAM_SIDELOAD` (con updater) contro `./gradlew :TMessagesProj_App:bundleAfatRelease` (per Play, senza).

## Salvataggio delle impostazioni (0.1.14)

Package `it.iotatec.morsegram.backup` + voce "Salvataggio impostazioni" nella sezione Info di `MorsegramSettingsActivity`. **Zero righe upstream**: il trasporto e' `ACTION_CREATE_DOCUMENT`/`ACTION_OPEN_DOCUMENT` e il risultato arriva in `BaseFragment.onActivityResultFragment`, che `LaunchActivity` chiama gia' da se'.

- **Perche' un file e non il cloud Telegram**: il problema da risolvere e' «non riconfigurare tutto a ogni reinstallazione», e un documento scelto dall'utente lo risolve senza inviare niente a nome suo e senza una riga upstream. L'invio nei Messaggi salvati resta possibile in futuro: il formato e' lo stesso, cambia solo il trasporto.
- **Quattro classi**: `MorsegramBackup` e' il codec (nessun import Android: si prova sulla JVM), `BackupStore` costruisce il piano e lo applica, `BackupWidgets` tiene i modelli dei widget, `BackupSettingsFragment` e' la pagina.
- **Elenco consentito nei due sensi**: lo scrittore emette solo le voci dell'elenco, e il lettore accetta solo quelle. Tipi e intervalli vengono dall'elenco, non dal file. Una riga che non si capisce si salta e si conta; una riga vietata (PIN, `hidden.ids`, `key.*`, chiavi di upstream) viene **rifiutata** e contata, cosi' un file ostile non passa in silenzio. L'elenco dipende anche dall'edizione: `unlock.*` solo in sideload, il fornitore sul dispositivo solo col gate acceso.
- **Mai nel file**: PIN delle chat nascoste, elenco delle chat nascoste e **i singoli id nascosti dentro le altre liste** (`pins.order`, `ai.chats`, `alerts.chats`, la chat di ogni widget: il filtro e' id per id con `HiddenChats.isHidden`), chiavi dei fornitori AI, segnalazioni dell'assistente, consensi (`ai.previewed`), sonde e stati di questo telefono.
- **Cosa di personale contiene**: gli id numerici delle chat appuntate, di quelle con avvisi propri, di quelle con l'assistente acceso, la chat di ogni widget e l'id di ogni account collegato. Lo dicono i testi della pagina e il riquadro che precede l'esportazione: il file non e' cifrato.
- **Widget**: si trasporta un modello (tipo, chat, aspetto) con lo **user id**, non lo slot, e `MorsegramWidgetConfigActivity` lo propone al piazzamento di un widget dello stesso tipo, una volta sola (`tpl.<i>.usato`), mai a un widget gia' configurato, e solo se quell'account e' collegato qui e la chat non e' nascosta adesso.
- **Tema**: si salvano i soli nomi `lastDayTheme`/`lastDarkTheme` e si riapplicano se quei temi esistono su questo telefono; `theme.applied` non si scrive mai, altrimenti `seedIfFirstRun` uscirebbe alla prima riga.
- **Banco di prova** (in `../../scratchpad/bench`, fuori dall'albero finche' non c'e' una cartella di test JVM): `BancoBackup` **1035** asserzioni, `Collaudo` **1633**, fra cui le 203 troncature byte per byte del file e un telefono pieno esportato e riletto riga per riga. Rieseguito il 30/10/2026 con Temurin 21 **dopo il rientro della modalità mancini**, con `hand.sendLeft` rimessa nel telefono pieno di `globalePieno()`: **1035 e 1633, 0 fallite**, e la copia del codec accanto al banco è ricopiata dall'albero (`diff` muto). La voce rientrata ha fatto salire di uno i tre conteggi scritti a mano del giro completo (preferenze globali rilette 16 → 17, cambi previsti 16 → 17, preferenze applicate 19 → 20) e ha aggiunto 5 asserzioni: la riga `g b hand.sendLeft true` esce nel file e rientra dal file. I 1076 di un giro precedente contavano 46 asserzioni dedicate alla voce, scritte e poi uscite insieme a lei: non sono state riscritte, quindi la copertura di questa chiave è oggi quella di una qualunque booleana globale, non più di quella. La cartella del banco è **di sessione** e non sopravvive: il 30/10/2026 stava nello scratchpad dell'agente, va ricopiata e non cercata, e si lancia con `javac -d out MorsegramBackup.java BancoBackup.java && java -cp out it.iotatec.morsegram.backup.BancoBackup` (il banco dichiara il package del codec). Le voci nuove della 0.1.15 nell'elenco consentito sono **due**, entrambe booleane e globali e vicine di riga perché sono le due metà della stessa risposta: **`voice.lockMode`** (`MorsegramBackup:407`) fra `voice.allowSystem` e `ai.enabled`, e **`hand.sendLeft`** (`MorsegramBackup:411`) subito dopo. Il blocco della modalità di registrazione e l'invio a sinistra viaggiano nel file di impostazioni come le altre voci della modalità vocale. **Non provato su telefono**: l'emulatore non permette di accedere a un account.

## La modalità mancini: com'è fatta, e il conto dei cinque giri (30/10/2026)

**Entra nella 0.1.15. Decisione del proprietario**, presa dopo che cinque giri di revisione avevano trovato ogni volta una rottura nuova e la modalità era stata rimandata: «spingila comunque». La sezione è stata riscritta di conseguenza — nella versione precedente diceva che non c'era una riga in albero, e **non era più vero**.

**Cosa c'è in albero.** Un file nostro, `it/iotatec/morsegram/ui/MorsegramHand.java`, che porta tutta la logica e tutte le spiegazioni nel suo javadoc, e **quattro righe upstream marcate in due file**:

| riga | cosa fa | cosa accade se upstream rinomina |
|---|---|---|
| `Components/ChatActivityEnterView.java:8758` | `MorsegramHand.sendSlot(this, shownSendButton, animated)` in coda a `checkSendButton`, dove upstream fa già la stessa cosa con `suggestButton` | `shownSendButton` rinominato → **errore di compilazione**. Il caso semantico (stesso nome, altro significato) è mitigato perché `MorsegramHand` ricontrolla da sé che nello slot ci sia una `SendButton` visibile |
| `Components/ChatActivityEnterView.java:14562` | `MorsegramHand.rientraIlCampo(this, messageEditText, richDraftPreview)` in `onMeasure`, dopo la catena if/else che riscrive i leftMargin nei tre rami e prima di `super.onMeasure` | i due campi rinominati o rimossi → **errore di compilazione**. L'**ordine** non è ancorato a nessun simbolo, ed è il punto debole dichiarato: per questo la traslazione della pillola non si fida dell'aritmetica e confronta il **bordo sinistro vero** del campo dopo la disposizione (`MorsegramHand.offsetDelloSlot`). Se un riallineamento mettesse la nostra riga prima di una scrittura di upstream, la pillola **non si muove affatto** invece di finire disegnata sopra il testo |
| `ui/MessageSendPreview.java:458` | sottrae la nostra traslazione dal «right» con cui la lista delle bolle ricava scala e rientro | `anchorSendButton` rinominato → **errore di compilazione**; una riscrittura della formula → conflitto di merge |
| `ui/MessageSendPreview.java`, prima di `chatListView.setX` | `pos[0] -= Math.round(traslazioneSlot(anchorSendButton))`: un confine unico, sopra il quale `pos[0]` resta la x vera (serve alla pillola copia) e sotto il quale è quella di upstream (serve ai tre consumatori ancorati al bordo destro: lista, menu del tocco lungo, selettore effetti) | `pos` o `anchorSendButton` rinominati → **errore di compilazione** |

**Perché una riga unica e non tre.** Il giro precedente correggeva i consumatori uno per uno e ne aveva corretti due su tre: la lista delle bolle tornava a destra e il menu del tocco lungo restava incollato al bordo **sinistro**, **105dp** più in là, a ogni tocco lungo sull'invio con la modalità accesa (e il selettore degli effetti slittava di ~28dp). Correggere `pos[0]` una volta sola costa **una riga upstream in meno**, rende la divergenza impossibile e fa nascere corretto un quarto consumatore che upstream aggiungesse lì sotto.

**Le cinque rotture dell'ultimo giro, e come sono chiuse** (tutte a zero righe upstream aggiuntive):
1. **Il testo che vola nella bolla partiva 48dp a sinistra, a ogni messaggio inviato.** Upstream non svuota il campo al tocco: lo svuota in un `Runnable` a +200 ms e nello **stesso** runnable chiama `onMessageSend` (`ChatActivityEnterView`:7405-7415). Un fotogramma dopo, `TextMessageEnterTransition`:227 campiona la posizione del campo per far volare il testo: col rientro azzerato nell'istante dello `setText("")`, campionava il margine puro di upstream. Chiuso rinviando l'azzeramento del rientro alla fine del ritorno della pillola (`bersaglioDiLayout`): nei 150 ms del rinvio il campo è vuoto, quindi non si vede niente tornare indietro. Chiude anche lo scatto al contrario (pillola disegnata sopra il testo cancellando l'ultimo carattere).
2. **A interruttore spento la classe scriveva.** Al primo carattere in qualunque chat la barra entrava in mappa, si prendeva un `OnLayoutChangeListener` permanente, un `requestLayout` e un `ViewPropertyAnimator` da 150 ms — valori tutti a zero, quindi invisibili, ma scritti, anche per chi non accenderà mai la modalità, e anche sulla barra commento della lista chat e sul foglio dei regali. Chiuso in tre pezzi, e **non** con la guardia ovvia: una guardia su `sendLeft()` in testa a `sendSlot` avrebbe spento l'**effetto immediato**, perché la voce in mappa è il meccanismo con cui `setSendLeft` ritrova le barre vive, e `checkSendButton` non gira al ritorno da un frammento (i suoi 26 richiamanti sono tutti cambi di stato della barra, non il ciclo di vita) — accendendo l'interruttore l'effetto sarebbe arrivato al carattere successivo. Quindi: (a) guardia su `getParentFragment() != null`, che esclude per sempre le barre che non possono essere nostre (`parentFragment` è assegnato nel costruttore a :2637, quindi è già vero lì, a differenza di `isStories`); (b) il listener si appende in `applica` e **solo a modalità accesa**, così a interruttore spento non c'è; (c) `larghezzaSlot` nasce uguale alla larghezza vera dello slot e `applicato` nasce a `0` invece che a `NaN`, così il primo giro trova il bersaglio già raggiunto ed esce senza `requestLayout` e senza animatore. A interruttore spento il costo totale è **una voce di `WeakHashMap`**, che muore con la `ChatActivity`, e **zero scritture su qualunque vista**.
3. **`barra.requestLayout()` non rimisurava i figli**, quindi l'«effetto immediato» dell'interruttore poteva non attaccare mai: `PFLAG_FORCE_LAYOUT` si propaga agli antenati, non ai figli, e `textFieldContainer` usciva da `View.measure` prima di `onMeasure`. Si vedeva accendendo la modalità con una chat aperta e del testo nel campo: la pillola scivolava a sinistra e il campo **non** rientrava. Chiuso chiedendo la misurazione al **campo** (`chiediMisurazione`), da cui FORCE_LAYOUT risale fino alla barra.
4. **Bot inline: la X di annullamento si vedeva a destra e non si toccava, per 220 ms.** Upstream accende la X ma manda la pillola a `GONE` solo alla **fine** della dissolvenza (:8260; :8262 e' il ramo opposto, `setVisibility(VISIBLE)`), quindi la pillola risultava ancora visibile e lo slot scivolava a sinistra portandosi dietro l'area di tocco. Chiuso leggendo la **didascalia** (`messageEditText.getCaption()`), che è la condizione con cui upstream decide quello stato a :8120. Non l'alpha: quando il nostro codice gira, l'animatore non ha ancora applicato il primo fotogramma e l'alpha vale ancora 1.
5. **Scatti di un fotogramma nelle due direzioni.** Chiusi dallo stesso confronto col bordo sinistro vero del punto precedente: la traslazione può arrivare solo **dopo** che il margine è diventato vero, e ci arriva dalla callback di disposizione che gira dentro la stessa passata, quindi rientro e pillola si vedono nello stesso fotogramma.

**Difetti noti e accettati**, dichiarati e non chiusi: la controtraslazione dei fratelli è moltiplicata per lo `scaleX` dello slot, che upstream porta a 0,79 per l'anello del messaggio effimero (:15632-15633), quindi per i 150 ms del ritorno il microfono resta sfalsato di circa il 21% del nostro contributo; `RichEditor`:195 mette lo slot a `INVISIBLE`, che **non** provoca una disposizione, quindi la guardia sulla visibilità non viene valutata da quel percorso (innocuo, l'editor copre la barra); `scheduledHint` (`ChatActivity`:2638) non sovrascrive `offsetCx()` come fa `scheduledOrNoSoundHint`, quindi con la pillola a sinistra la punta mira al pulsante emoji (upstream sbaglia dello stesso scarto, in un posto dove non si nota); e lo **scatto di ~48dp del testo** all'andata, che è il prezzo strutturale dichiarato dall'inizio.

**Non è mai stata vista con gli occhi.** Come tutto il resto della 0.1.15: la barra di scrittura sta dietro il login e l'emulatore non riesce ad accedere a un account. Quello che è provato è la compilazione.

Quello che segue è il conto dei cinque giri, e resta valido: è il motivo per cui la modalità è fatta **così** e non specchiando la barra.

**1. Il conto vero**, che e' il pezzo piu' prezioso. Non sono «una ventina di punti di gravity». Lo studio di fattibilità ha contato in `ChatActivityEnterView` — **15.748 righe** (`wc -l`), 15.745 in upstream puro piu' le nostre 3 — **94 decisioni di lato in 70 agganci distinti**: 30 gravity, 9 margini, 27 translationX/pivotX, 21 pezzi di geometria disegnata a mano su `Canvas`, 2 la direzione del gesto, 5 il verso di fumetti e popup. Le righe del file e i punti di codice citati qui sotto sono verificati; **la ripartizione nelle sei categorie e' un conto a mano dello studio e non si riproduce con un grep**, quindi va presa per quello che e'. Il grep meccanico di oggi da' **32** occorrenze di `Gravity.LEFT`/`Gravity.RIGHT` (13 + 19), **62** `setTranslationX`, **9** `setPivotX`, **33** `canvas.draw*` e **50** `LayoutHelper.createFrame`: piu' delle 94, perché lo studio ha tenuto solo i punti che **decidono davvero un lato**. Le occorrenze grezze sono un tetto, non la misura.

**2. La strada economica non esiste.** Quattro fatti, tutti riverificati il 30/10/2026:
- l'app dichiara `android:supportsRtl="false"` con `tools:replace="android:supportsRtl"` (`TMessagesProj/src/main/AndroidManifest.xml:108` e :112), quindi il framework non specchia niente da se';
- `LayoutHelper.createFrame` scrive gravity e margini **assoluti**, e `createFrameRelatively` — l'unica variante che converte — in quel file compare **0 volte**, contro 50 `createFrame`;
- **21 dei 94 punti sono `Canvas` puro**, e il `Canvas` non ha direzione di layout: nessun `layoutDirection` li tocca. Il gesto e' aritmetica su `MotionEvent.getX()`;
- upstream non specchia quella barra **nemmeno per l'arabo**: `LocaleController.isRTL` in 15.748 righe compare **una volta sola**, a :8129, e riguarda la didascalia. Chi usa Telegram in arabo vede la barra di scrittura cosi' com'e'.

**3. Perché la versione ridotta è costata cinque giri.** La versione ridotta — quella che è in albero — è il **solo slot di invio che passa a sinistra**, con **1 riga di aggancio** in coda a `checkSendButton`. Non e' l'aggancio a costare: e' che tutta la geometria del lato destro di upstream e' **ancorata alla posizione di quel bottone e del contenitore del campo**. Lo slot e' `sendButtonContainer`, aggiunto a :2977 con `createFrame(100, DEFAULT_HEIGHT, Gravity.BOTTOM | Gravity.RIGHT)`, e **5 punti** di upstream derivano un margine dalla larghezza della pillola (`width() - dp(DEFAULT_HEIGHT)` a :8778, :8794, :8796, :8803, :9226, piu' la variante `- dp(DEFAULT_HEIGHT + 12)` a :14812). Cinque giri di revisione avversaria hanno trovato ogni volta una rottura **nuova in un percorso comune**, mai la stessa due volte — e il sesto ne ha trovate altre cinque, elencate qui sopra. Questo elenco è la mappa di quelle dei primi cinque giri, tutte chiuse nel codice attuale:

- **barra di risposta alle storie**: il microfono finiva **150dp fuori posto e non cliccabile**, e capitava anche con l'interruttore **SPENTO**. Due cause, entrambe ancora vere nel codice: `isStories` e' un campo pubblico assegnato **dopo** il costruttore (dichiarato a :4718, scritto da `Stories/PeerStoriesView.java:3619`), quindi quando l'aggancio decide non e' ancora vero; e `setHorizontalPadding` (:14720) scrive **la stessa** `translationX` che leggevamo, sullo **stesso** oggetto — `sendButtonContainer.setTranslationX(rightPadding)` a :14747.
- **tocco lungo sulla pillola spostata**: il menu di `MessageSendPreview` finiva a x ≈ **−211dp** (`optionsView.setX(pos[0] + dp(7) - optionsView.getMeasuredWidth())`, `ui/MessageSendPreview.java:1532`). Si correggeva con un limite, ma resta il punto vero, che un limite non chiude: a **:458** lo stesso file deriva inset e scala dalla **posizione assoluta dell'ancora** (`right = Math.max(getSendButtonWidth() + dp(12), (int) -(sendButtonInitialPosition[0] + dp(7) - getMeasuredWidth()))`, e la `scale` da `right` a :460). Con la pillola a sinistra la scala dell'anteprima degenera a **0,05**, cioe' l'anteprima del messaggio collassa in un punto, **in ogni chat**.
- **messaggi di tre righe o piu'**: il bordo destro del campo finiva sotto `richButton` — l'icona dell'editor articolo, **fratello** della colonna aggiunto dopo (`textFieldContainer.addView(richButton, … Gravity.TOP | Gravity.RIGHT)` a :2923, `openRichEditor()` a :2926) — che prendeva i tocchi prima del campo: toccando il testo si apriva l'**editor a schermo pieno**.
- **suggerimenti emoji**: `SuggestEmojiView` calcola la punta del fumetto da `getEditField().getX()` (`Components/SuggestEmojiView.java:760` e :763), che **non contiene** la traslazione del contenitore, quindi il fumetto puntava ≈ **39dp a sinistra** della parola.
- **messaggi a pagamento**: la pillola col prezzo e' larga e il corridoio del campo cambia, quindi l'aritmetica dello spostamento va letta dai **margini veri** — i 5 punti qui sopra — e **non** da una costante.

Le misure in dp di questo elenco (150, −211, 0,05, 39) vengono dai cinque giri di revisione e **non sono state rimisurate** adesso, perché il codice non c'e' piu': sono **non verificate**. Verificati sono i punti di codice che le producono, tutti citati con riga.

**4. La conclusione, senza girarci intorno.** Muovere il bottone di invio significa **inseguire tutti i consumatori della sua posizione**, e ogni inseguimento costa righe upstream nel file piu' caldo del fork. Il prezzo è stato deciso e pagato: **quattro righe upstream in due file**, e sono il tetto — chi tocca ancora questa modalità parte da qui e non da zero. Il termine di paragone: specchiare tutta la barra a mano costerebbe **75-94 righe marcate in un solo file** (stima dello studio, non verificata), quando tutto il perimetro di codice del fork oggi è **118 righe su 43 file**.

**5. Il controllo di rebase.** Oltre ai due controlli generali, dopo ogni drop upstream:
`grep -n '<morsegram>' TMessagesProj/src/main/java/org/telegram/ui/Components/ChatActivityEnterView.java TMessagesProj/src/main/java/org/telegram/ui/MessageSendPreview.java` → 3 + 2. Poi, a occhio, che la riga `rientraIlCampo` sia ancora **dopo** la catena if/else dei leftMargin e **prima** di `super.onMeasure`, e che la riga `pos[0] -=` sia ancora **dopo** `sendButton.setX(...)` e **prima** di `chatListView.setX(...)`. Sono le due sole cose del lavoro che dipendono dalla posizione nel file invece che da un nome, e la prima è già protetta dal confronto col bordo sinistro vero del campo.

### Il sesto giro: la prova sul telefono, e nove agenti che non trovano niente (31/10/2026)

Tony l'ha provata sul suo telefono con la 0.1.16 installata: **non funziona**. E' il primo esame
vero: i cinque giri del 30/10 erano tutti letture, e questa e' l'unica funzione del progetto
consegnata senza che nessuno l'avesse mai vista in moto.

**Che cosa ho fatto, e che cosa ne e' uscito.** Ho messo quattro letture indipendenti sullo stesso
codice, ognuna con una lente sua — l'ordine delle chiamate, le guardie, gli agganci in upstream, il
filo dell'interruttore — senza dare a nessuna la mia ipotesi, perche' la mia lettura e' quella che
ha gia' sbagliato cinque volte. Hanno proposto **otto difetti**; i cinque piu' probabili sono
passati a un avversario ciascuno, col mandato di smontarli. **Nessuno e' sopravvissuto.** I verdetti
sono motivati riga per riga e si reggono: in particolare la lente dell'ordine ha ricostruito la
sequenza che muove davvero la pillola — al **primo** carattere `runningAnimationType` vale 0, quindi
l'uscita anticipata di `ChatActivityEnterView:8139` non scatta e l'aggancio di :8758 viene
raggiunto; il fotogramma dopo, `rientraIlCampo` somma il margine e registra `rientroApplicato`, e la
disposizione che segue fa passare il confronto di `offsetDelloSlot:729`.

**Un difetto vero e' uscito lo stesso**, fra i tre che erano rimasti senza verdetto, e l'ho
confermato io leggendo upstream: la guardia della didascalia (`rientro()`) chiedeva
`getCaption() != null`, ma **la didascalia non torna piu' a `null` una volta diventata la stringa
vuota** — `EditTextCaption.setCaption:123-125` esce subito quando vecchia e nuova sono entrambe
vuote, e `null` e' vuota. Ci si arriva per davvero: `MentionsAdapter.getBotCaption:808-814` torna
`bot_inline_placeholder`, che un bot puo' dichiarare vuoto. Con la didascalia a `""` la guardia
restava vera per sempre e la modalita' si spegneva in silenzio per tutta la vita di quella barra.
Corretto in `TextUtils.isEmpty`. **Non spiega il guasto segnalato**: ci vuole prima una ricerca
inline (`@qualcosa`) in quella chat.

**Dove siamo.** Quattro letture e cinque verifiche dicono che nel percorso normale il codice
funziona; il telefono dice di no. Resta aperto, e si chiude guardando lo schermo. Da tenere presente
quando si guarda: questa modalita' sposta **solo la pillola di invio**, **solo con del testo nel
campo**, e la porta **appena a sinistra del bordo del campo** — non al bordo dello schermo, e il
resto della barra non si specchia (il perche' sta nel javadoc di `MorsegramHand`). Uno scarto di
circa 48 dp: chi si aspetta la barra rovesciata non lo chiamerebbe «funziona».

**Come si prova senza il telefono di nessuno** (tentato il 31/10, non riuscito): i server di prova
di Telegram accettano numeri finti del tipo `+99966<dc><4 cifre>` con codice `<dc>` ripetuto cinque
volte, e la casella «Test Backend» compare nella schermata di accesso se si compila con
`LoginActivity.TEST_BACKEND_IN_STORE = true` (patch locale, mai committata; nelle build vere e'
`false`). Si arriva fino alla schermata del codice, poi l'accesso muore con
`CONNECTION_NOT_INITED`: la casella cambia i server con `switchBackend(false)`, che **non riavvia**
la rete nativa. Rifacendo tutto nell'ordine giusto — dati cancellati, casella, riavvio dell'app,
poi l'accesso — la richiesta del codice passa ma le cifre non entrano piu' nei caselli. Non ci ho
insistito. Se qualcuno ci torna: il tastierino della schermata del codice e' **dell'app**, non di
sistema, quindi `input text` non funziona e bisogna toccare i tasti alle loro coordinate, dopo aver
dato il fuoco al primo casello.

### Il secondo gradino: anche i vocali a sinistra (04/11/2026)

Richiesta di Tony, lo stesso giorno in cui ha confermato che l'invio a sinistra funziona: «si potrebbe
invertire anche l'emoticon con il tasto per mandare i vocali». Cioe': il microfono, che e' il tasto che
occupa lo slot quando il campo e' vuoto, deve stare dove sta la pillola — a sinistra.

**La misura ha ribaltato la stima del javadoc, ma solo per un pezzo.** Lo studio di fattibilita' aveva
contato 21 pezzi di geometria disegnata a mano su `Canvas` e aveva concluso che il microfono non si
poteva spostare. Rimisurato riga per riga il 04/11: `RecordCircle` ancora **tutto** il suo disegno
orizzontale a un solo valore — `onDraw` calcola `cx = getMeasuredWidth() - dp2(26)` (`:2181`) e da li'
derivano `drawingCx`, il cerchio, le due onde (`BlobDrawable`), l'icona, il rettangolo di invio e la
transizione verso la seekbar, tutti scritti come `cx + slideDelta`. **Una riga sola** porta a sinistra
tutto il cerchio. Ma non tutto l'apparato: `ControlsView` — la serratura, il tasto pausa, il «una
volta» e il fumetto «trascina in alto per bloccare» — e' un **fratello** di `RecordCircle` in
`sizeNotifierLayout` (`:4529`) e tiene una **copia** della stessa formula (`:1404`, piu' la freccia
del fumetto a `:1474`). Quelle due righe erano state mancate, e le ha trovate la revisione: col solo
`cx` di `RecordCircle` il cerchio andava a sinistra e il lucchetto restava al bordo destro — cioe'
proprio il ripiego che il testo dell'impostazione indica a chi non riesce ad annullare trascinando. E `recordCircle.setTranslationX` ha un solo altro scrittore in tutto il
progetto, `setHorizontalPadding` (`:14733`), che vale per le storie — dove la modalita' mancini e' gia'
disattivata. Nessun incontro possibile.

Restavano due cose vere, e sono quelle che il javadoc aveva intravisto:

1. **La fila della registrazione.** Punto rosso (`:9765`), timer (`:9766`) e «scorri per annullare»
   (`:9758`) sono figli di `recordPanel`, che e' `MATCH_PARENT` nella colonna (`:9756`): col cerchio
   che si gonfia a sinistra ci finisce sopra. Si e' provato a rientrare il pannello come si rientra il
   campo; **non si e' tenuto**, ed e' il punto 1 dei difetti qui sotto. La fila resta dove la mette
   upstream e il cerchio le passa sopra: limite dichiarato.
2. **L'annullamento per trascinamento non sarebbe scattato mai**, e questo e' il difetto che valeva il
   giro. Upstream annulla quando `alpha = 1 + dist / distCanMove` scende sotto `0.45`. Ma `dist` non e'
   lo spostamento del dito: `startedDraggingX` e' preso come `motionEvent.getX()` puro (`:3183`) mentre
   `dist` si misura su `getX() + audioVideoButtonContainer.getX()` (`:3190`), quindi porta un **bias
   costante** pari alla x del microfono dentro lo slot. Lo spostamento vero richiesto e'
   `0.55 * distCanMove + bias`: col microfono a destra (slot da 100 dp, bias 56 dp) sono circa **133 dp**,
   e dal bordo destro dello schermo ci sono tutti. Col microfono nella corsia il dito parte a ~78 dp dal
   bordo sinistro e di corsa ne ha altrettanta, mentre ne servirebbero **85** su uno schermo largo (dove
   `distCanMove` e' al suo tetto di 140 dp). Non e' un difetto estetico: il gesto non scatta, si arriva al
   bordo dello schermo convinti di avere annullato, **si alza il dito e il vocale parte**. Chiusa
   abbassando il tetto della corsa a **90 dp** quando il microfono e' nella corsia (`CORSA_MANCINI_DP`):
   lo spostamento richiesto scende a ~58 dp contro i 78 disponibili, venti di margine. Il tetto si
   **accorcia e non si inverte**, e passa per `MorsegramHand.corsaPerAnnullare` in **tutti e tre** i punti
   che calcolano quella distanza (`:1959` in `setSlideToCancelProgress`, `:2169` in `RecordCircle.onMeasure`,
   `:3186` nel gesto): e' la condizione perche' resti `slideDelta == dist`, cioe' perche' il cerchio
   continui a seguire esattamente il dito senza uscire dallo schermo. Toccarne due su tre lo
   disallineerebbe in silenzio.

**Quello che il secondo gradino regala, e non era in programma.** La corsia e' larga `max(pillola,
microfono)` per entrambi gli occupanti, quindi il rientro del campo **non cambia** quando la pillola e il
microfono si scambiano il posto: il campo di testo resta rientrato anche a campo vuoto e **sparisce lo
scatto di ~48 dp** che il javadoc di `MorsegramHand` dichiarava come prezzo strutturale del primo gradino
(il testo che salta al primo carattere digitato). Col microfono nella corsia, la corsia c'e' prima che ci
sia il testo.

**L'emoji non si muove, ed e' una scelta.** La richiesta diceva «invertire», ma l'emoji e' figlia di
`messageEditTextContainer`, che e' larga `barra - 44 dp`: portarla dove sta il microfono la farebbe uscire
dal box del padre, e un figlio fuori dal box del padre **si vede e non si tocca** (l'hit test di
`textFieldContainer` si ferma al box della colonna). Si vedrebbe l'emoji a destra e non si potrebbe
premere. Il valore della richiesta — il tasto dei vocali raggiungibile col pollice sinistro — e' tutto
nel microfono; l'emoji a sinistra, per un mancino, sta gia' bene dov'e'.

**Il salvataggio impostazioni**: `hand.voiceLeft` e' entrata nell'elenco consentito di `MorsegramBackup`
(`:415`), subito dopo `hand.sendLeft`, perche' senza il primo gradino non farebbe niente e ripristinarli
separati darebbe un telefono in cui la chiave vale `true` e non si vede nulla. **Il banco di prova non e'
stato rieseguito**: la sua cartella e' di sessione (vedi la nota sul banco) e non esiste piu' in questo
albero. I tre conteggi scritti a mano del giro completo salgono di uno ciascuno quando lo si ricostruisce
(preferenze globali rilette 17 → 18, cambi previsti 17 → 18, preferenze applicate 20 → 21).

**Perimetro**: **sei** righe upstream nuove e **nessuna modificata**. Sono il `cx` di
`RecordCircle.onDraw`, il `cx` di `ControlsView.onDraw`, il `cx` locale della coda del fumetto (che serve
a NON spostarlo) e le tre di `corsaPerAnnullare`. L'aggancio in `onMeasure` aveva guadagnato un argomento
per il pannello di registrazione e, col rientro della fila ritirato, e' **tornato identico** a prima.
`ChatActivityEnterView` passa da **3 a 9** marcatori e il tronco della libreria a **42 file / 120 righe**
(il totale con `ApplicationLoaderImpl`: 43 file / 124 righe).
Interruttore **separato** (`hand.voiceLeft`, riga condizionata a `hand.sendLeft` nelle impostazioni, spento
di default): tocca l'apparato di registrazione, e se da' noia si spegne mentre l'invio a sinistra continua a
funzionare.

**La revisione del codice nuovo: quattro difetti, nessuno scartato.** Dodici lenti e avversari (quattro
letture indipendenti — aritmetica del gesto, stato e ciclo di vita, geometria e aree di tocco, perimetro
verso upstream — e due avversari per ogni difetto proposto) hanno proposto 13 difetti che si sono
rivelati **quattro distinti, tutti reali**, ognuno trovato da piu' lenti in modo indipendente. Nessuno e'
caduto alla verifica. Tutti e quattro corretti prima del commit:

1. **[rompe] Il margine del pannello di registrazione si accumulava, e il rientro della fila e' stato
   RITIRATO.** `rientraIlCampo` **sommava** al `leftMargin` di `recordPanel`, copiando il meccanismo che usa per
   il campo di testo — ma senza verificarne la premessa. Per il campo quella somma e' legittima perche' upstream
   riscrive il suo margine **da zero** immediatamente prima, in tutti e tre i rami di `onMeasure`; per
   `recordPanel` quella riscrittura **non esiste** (l'unico punto che tocca i suoi LayoutParams e' la creazione, e
   il pannello non viene mai ricreato). Il margine cresceva di 56 dp a ogni misurazione — due per vocale, solo fra
   i due `setVisibility` — e dopo quattro o cinque vocali `FrameLayout` dava alla fila larghezza zero: si
   registrava **alla cieca, senza punto rosso e senza cronometro**, per tutta la vita di quella barra. Corretto
   con una scrittura assoluta; poi la **verifica delle correzioni** ha mostrato che il rientro era sbagliato in
   radice, perche' `recordPanel` e' `MATCH_PARENT` nella colonna e rientrarlo non lo sposta ma lo **accorcia**:
   «scorri per annullare» — che `SlideTextView` centra nella propria larghezza e ritaglia con un `clipRect`
   ancorato al cronometro — finiva tagliata in testa e in coda con la freccia del gesto **mai visibile**, e col
   menu bot aperto spariva del tutto. Si perdeva l'istruzione del gesto *proprio* dove il gesto e' cambiato.
   **Quindi la fila non si tocca piu'**: il codice e' stato rimosso, l'argomento in piu' all'aggancio di
   `onMeasure` e' tornato indietro, e il limite e' dichiarato (il cerchio copre il punto rosso e puo' arrivare sul
   cronometro, come upstream accetta a destra, dove il cerchio arriva fin oltre il centro della barra). Tre
   difetti chiusi **togliendo** codice invece di aggiungerne.

2. **[rompe] La serratura restava a destra.** Le due righe di `ControlsView`, sopra.
3. **[rompe] L'interruttore non avrebbe fatto niente su un telefono normale.** La guardia
   `CAMPO_MINIMO_DP` contava il `rightMargin` del campo, che a campo vuoto — l'unico stato in cui
   l'occupante e' il microfono — upstream NON mette a `dp(2)`: `updateFieldRight` (`:8782-8789`) scrive
   `dp(98)` con un bot, un canale in cui si pubblica o messaggi programmati in attesa, e `dp(146)` con
   tutti e tre, perche' li' riserva il posto alla fila degli allegati. Su una barra da 360 dp il conto
   scendeva a `316 − 106 − 98 = 112 dp`, sotto il minimo di 120, e **la corsia non si apriva affatto**:
   in un canale o in una chat con un bot si sarebbe acceso l'interruttore e non sarebbe cambiato niente.
   Lo stesso guasto appena chiuso, e si sarebbe scoperto solo sul telefono. Corretto: quei pulsanti
   spariscono appena si scrive e il margine torna a `dp(2)`, quindi non e' spazio perso ma spazio che il
   campo riavra', e col microfono nella corsia non si conta. La guardia resta intera dove serve, col
   testo nel campo.
4. **[fastidioso] Il segnaposto del campo veniva troncato.** Conseguenza della correzione 3: non contare il
   margine destro e' giusto perche' quello spazio il campo lo riavra' appena si scrive, ma intanto il campo c'e' e
   ha un segnaposto, e con un bot o un canale su uno schermo da 320 dp la larghezza vera scendeva a
   `262 − 106 − 98 = 58 dp`; `EditTextBoldCursor.setHintText` tronca con `ellipsize(..., END)` invece di andare a
   capo, e si leggeva «Messaggi…». Corretto con una **seconda soglia**, molto piu' bassa
   (`SEGNAPOSTO_MINIMO_DP`), sulla larghezza vera del campo a campo vuoto: li' la corsia resta chiusa e si riapre
   da se' appena c'e' testo, dove vale la soglia intera.

**La seconda tornata di revisione** (tre lenti sulle correzioni, piu' un avversario per ogni difetto proposto) ha
portato 8 difetti nuovi: **uno scartato** — un errore di lettura di upstream, demolito riga per riga — e gli altri
ridotti a **tre distinti**, tutti chiusi. Due sono il punto 1 e il punto 4 qui sopra. Il terzo sono i **fumetti**:
il primo aggancio aveva spaccato in tre quello «trascina in alto per bloccare» — corpo a destra, coda a sinistra —
perche' disegna le sue tre parti con tre x diverse e solo due passavano dal `cx`. Ora la coda usa un `cx` locale
non spostato e il fumetto resta intero dove lo mette upstream. I due fumetti dei pulsanti pausa e «una volta» non
passano affatto dal `cx`: sono viste **figlie** ancorate col margine destro e con la punta a destra
(`HintView2.DIRECTION_RIGHT`), e portarli a sinistra non e' una traslazione — sono larghi quanto mezza barra e
uscirebbero dallo schermo — ma un rispecchiamento, cioe' altre quattro righe in viste animate. Restano a destra,
dichiarato: indicano un pulsante che sta altrove, non impediscono niente, e i pulsanti sotto si **toccano dove si
vedono**, perche' i loro bersagli (`rectF`, `pauseRect`) derivano dal `cx` che abbiamo agganciato.

**Perche' ci si e' fermati qui, e vale come regola.** Il conto del dossier originale — «21 pezzi di geometria
disegnata a mano su Canvas» — aveva ragione sul **totale**; la misura su `cx` era giusta solo per il cerchio. Ogni
aggancio nell'apparato di registrazione ne rivelava un altro pezzo ancorato a destra: prima `ControlsView`, poi la
coda del suo fumetto, poi i due fumetti-viste. Inseguirli tutti avrebbe portato le righe upstream da sei a dodici
o piu', in viste animate che da qui nessuno puo' guardare. Si e' chiuso lo scopo dove regge: **tutto quello che si
tocca segue il microfono**, i suggerimenti di passaggio restano dove sono, e i due limiti residui sono scritti nel
javadoc della classe e qui sopra. Quando una correzione ne rivela un'altra per tre giri di fila, il difetto non e'
nelle singole righe: e' nello scopo.

**Non visto sullo schermo.** Compila, si installa senza `-t` (`testOnly=0`) e l'app parte senza crash,
e i conti del gesto e della geometria sono aritmetica verificabile, rivista da dodici agenti. Ma il
cerchio della registrazione a sinistra, il lucchetto che lo segue, la fila rientrata e la corsa
accorciata **nessuno li ha ancora guardati**: resta lo stesso blocco di sempre, l'emulatore non permette
di accedere a un account. Va provato sul telefono prima della 0.1.17, e questa volta la domanda da fare
e' «che cosa hai visto», non «funziona?».

## Icone alternative (0.1.15)

**Cosa c'e' nella 0.1.15**, per intero: le **icone alternative dell'app** (sei varianti nostre negli slot di upstream, qui sotto) piu' tre rifiniture — il generatore che in `--check` confronta **davvero le bitmap** e non la sola esistenza dei file, lo **scarto dei 25 livelli adattivi rimasti orfani** (gli aeroplanini di carta di upstream), e la voce **`voice.lockMode`** aggiunta all'elenco consentito del salvataggio impostazioni. Più la **modalità mancini**, rientrata per decisione del proprietario dopo cinque giri di revisione: vedi la sezione precedente.

**Le sei varianti.** `it.iotatec.morsegram.ui.MorsegramIcons` (308 righe) mostra sei icone, con nomi nostri (chiavi `MorsegramIcon*` in `values/` e `values-it/`, perché con `BuildVars.USE_CLOUD_STRINGS` le `AppIcon*` di upstream le vince il language pack scaricato dai server di Telegram): Ambra, Notte, Avorio, Contorno, Tasto, Doppia linea. Vivono negli **slot di upstream**: `DefaultIcon` → `ic_launcher`, `VintageIcon` → `icon_6_launcher`, `AquaIcon` → `icon_4_launcher`, `PremiumIcon` → `icon_3_launcher`, `TurboIcon` → `icon_5_launcher`, `NoxIcon` → `icon_2_launcher`.

**La strada scelta: sostituire le risorse degli `activity-alias` di upstream, non aggiungerne di nostri.** Il motivo è concreto e sta in nove righe di `LauncherIconController`: `tryFixLauncherIconIfNeeded()` (:11-19, chiamata da `ApplicationLoader` :355 a ogni avvio) itera **soltanto** `LauncherIcon.values()`, cioè i sei alias di upstream, e se non ne trova nessuno abilitato riaccende `DefaultIcon`. Con un alias nostro acceso i sei di upstream risulterebbero tutti spenti, quindi a ogni avvio il sistema rimetterebbe `DefaultIcon` e sulla schermata iniziale ci sarebbero **due** icone. Riusando i sei slot non c'è nulla da sincronizzare: l'unica verità è `getComponentEnabledSetting`, che è anche ciò che legge il launcher, quindi la scelta sopravvive al riavvio da sola e non esiste nessuna preferenza nostra da tenere allineata. Le anteprime nell'elenco arrivano da `PackageManager.getActivityInfo(cn, MATCH_DISABLED_COMPONENTS).loadIcon()`, che rende l'icona vera anche di un alias spento: nessun id di risorsa del modulo app da far entrare nella libreria.

Il selettore "Icona app" di upstream **non** si nasconde: mostra le nostre sei e costa **tre** righe marcate in `AppIconsSelectorCell` (:112, :135, :278; `grep -c '<morsegram>'` → 3).
- **:135** — il tocco passa da `MorsegramIcons.apply(icon.ordinal(), null)` invece di `LauncherIconController.setIcon(icon)`. `setIcon` itera l'enum e **spegne** `DefaultIcon` (il primo) prima di accendere il bersaglio: fra le due chiamate binder esiste un istante con zero alias abilitati, e se quella finestra non si chiude (processo ucciso, launcher che ricarica proprio lì) l'icona sparisce dalla schermata iniziale. `apply()` scrive **un solo lotto** — `setComponentEnabledSettings` su API 33+, che viene rifiutato *intero* se un componente non esiste più per una rinomina upstream; sotto accende prima il bersaglio, così nel peggiore dei casi si vedono due icone per un istante, mai zero. L'indice è `ordinal()` e non `position`, perché a :154 le icone premium possono uscire dall'elenco e le posizioni slittano.
- **:112 e :278** — le **uniche due** letture del flag premium di questa cella passano da `MorsegramIcons.paywalled(icon)` al posto di `icon.premium && !UserConfig.hasPremiumOnAccounts()`: il foglio Premium al tocco (`PremiumFeatureBottomSheet`, :113) e il lucchetto `msg_mini_premiumlock` nel titolo (:279-282). `PremiumIcon`, `TurboIcon` e `NoxIcon` indossano le nostre Contorno, Tasto e Doppia linea, libere dal selettore Morsegram, quindi senza questa riga il foglio e il lucchetto raccontavano una bugia su artwork nostro. **`paywalled` risponde sulla provenienza dell'artwork, non sull'abbonamento**: non legge `UserConfig`, non tocca `premiumFeaturesBlocked()`, non finge nessun Premium: restituisce `false` per i sei slot di `MorsegramIcons.ORDER` (risorse nostre) e `icon.premium` **tale e quale** per un eventuale settimo alias che un riallineamento upstream aggiungesse, le cui risorse non sarebbero nostre. E' un punto che un revisore legge per giudicare i termini d'uso, quindi va detto esatto: **non esiste piu'** la vecchia classe `UserConfig` in ombra (un `private static final class UserConfig { static boolean hasPremiumOnAccounts() { return true; } }` che mentiva a tutto il corpo della cella); al suo posto ci sono due chiamate a una funzione che non parla di abbonamenti. `premiumFeaturesBlocked()` resta intatto a :154, dove puo' ancora togliere i tre slot dall'elenco di *upstream*; il nostro selettore (`MorsegramIcons.show`) li elenca sempre tutti e sei.

**Il generatore.** `Tools/morsegram_assets_gen.py`, job `launcher`: **118 file**, cioè **33 XML + 85 PNG**, contati il 30/10/2026 strumentando `gen_launcher` — 12 icone adattive `mipmap-anydpi-v26`, 16 vettori `drawable/morsegram_icon_*`, 5 fondi `drawable/icon*_background_sa`, 60 PNG legacy (12 slot × 5 densità) e 25 anteprime `*_sa`. Ogni file generato porta in testa il commento `<morsegram> GENERATO … Non si modifica a mano: la modalita' check del generatore fallisce`, e da 0.1.15 **quel commento è vero anche per le bitmap**: `launcher --check` confronta i **pixel** di tutte le 85 PNG (IHDR più IDAT decompresso, così ricomprimere la stessa immagine con un altro livello o un'altra versione di zlib non fa fallire il check, mentre un pixel diverso sì) invece della sola esistenza del file. Il prezzo è che `launcher --check` passa da ~0,08 s a **13,2 s misurati**, perché ora rende davvero ogni icona: è un passo da secondi, non istantaneo. `wordmarks --check` confronta i pixel decodificati (Pillow scrive i logotipi con `optimize=True`, che sceglie i filtri riga per riga) e da ora **richiede Pillow**, come già il percorso di generazione.

**Lo scarto degli aeroplanini.** `TMessagesProj_App/src/main/res/raw/morsegram_icons_discard.xml` — file nostro, non una riga upstream; il meccanismo è già in uso nel progetto, `buildSrc/src/main/kotlin/org/telegram/tasks/TelegramStringsTask.kt:262` genera `raw/strings_discard.xml` — butta **25 risorse** diventate orfane quando le nostre icone adattive hanno sovrascritto gli slot: 10 mipmap `icon_{,3_,5_,6_}foreground[_round]` e `icon_background_clip[_round]`, 2 webp e 12 layer-list `drawable/icon_{,2_,3_,4_,5_,6_}background[_round]`, più `drawable/icon_plane`, che è letteralmente l'aeroplanino monocromatico. `shrinkResources` sta in modalità sicura e le lascerebbe dentro. Nell'albero sono **65 file sorgente per 95.162 byte** non compressi (misurati). Sull'APK il risparmio misurato una volta dal confronto fra la build senza e con lo scarto è **103.419 byte** (65 voci zip in meno e `resources.arsc` da 601.876 a 599.064), ma quel confronto **non è riproducibile adesso**: la build senza scarto non esiste più e resta solo quella con, da 36.720.678 byte. Quello che invece è stato riverificato il 30/10/2026 sull'APK `afatRelease` in albero (`aapt2 dump resources`, 3.935 risorse): **0** delle 25 presenti, i 12 slot tutti interi, le 10 anteprime `*_sa` intatte — quelle sono nostre e le legge ancora `LauncherIconController.LauncherIcon` — e il file di scarto che non entra nell'APK. Le sorgenti orfane restano in albero: il discard agisce solo in build.

**L'APK 0.1.14 spedito aveva ancora l'aeroplanino sulle cinque icone alternative**, e si vede ancora adesso: le sovrascritture `mipmap-anydpi-v26` del modulo app sono arrivate dopo. Il controllo si rifà in due comandi su `dist/Morsegram-0.1.14-sideload.apk` — `aapt2 dump resources` per trovare il file `anydpi-v26` dello slot `mipmap/icon_6_launcher` (è `res/R0T.xml`) e `aapt2 dump xmltree --file res/R0T.xml` per leggerne i livelli: nella 0.1.14 sono `drawable/icon_6_background` e `mipmap/icon_6_foreground`, cioè quelli di upstream, **senza** `monochrome`, e `drawable/icon_plane` è nell'APK. Nello stesso file della build di oggi i livelli sono `morsegram_icon_night_bg`, `morsegram_icon_night_fg` e `morsegram_icon_mono`.

**Le icone a tema di Android 13+ appiattiscono le varianti**, e va saputo prima che qualcuno lo segnali come difetto. In quella modalità il sistema disegna **solo** il livello `monochrome` e ci mette i propri colori, quindi fondo e colori di ogni variante spariscono. I 12 file adattivi dichiarano **4** livelli monocromatici distinti: Ambra, Notte e Avorio condividono `morsegram_icon_mono` e con le icone a tema accese **diventano indistinguibili**, mentre Contorno (`morsegram_icon_outline_mono`), Tasto (`morsegram_icon_key_mono`) e Doppia linea (`morsegram_icon_em_mono`) restano riconoscibili, perché fra loro cambia il disegno e non il colore. Chi sceglie fra le tre di colore con le icone a tema accese non vede nessuna differenza: non è un guasto nostro, è come funziona il sistema.

**Non è mai stata vista con gli occhi.** La pagina delle icone sta dietro il login come ogni pagina dell'app, e l'emulatore non riesce ad accedere a un account. Quindi non si sa come appaiano davvero le anteprime nell'elenco, se l'avviso prima del cambio basti sui launcher che chiudono l'app nonostante `DONT_KILL_APP` (One UI, alcune ROM Xiaomi), se le scorciatoie appuntate sopravvivano, né come stiano le sei icone sulla schermata iniziale vera. Quello che è provato è la build: `assembleAfatRelease` con R8 e minify, `GRADLE_EXIT=0`, e il dump dell'APK che ne è uscito.

### Resta aperto (0.1.15 e 0.1.16)
- ~~**LA MODALITA' MANCINI NON FUNZIONA**~~ **CHIUSA il 04/11/2026**: «la modalita mancino funziona
  per l'invio» (Tony, sul telefono). Non era un guasto, era la terza delle tre ipotesi del 31/10 —
  quello che la modalita fa e' **meno di quello che ci si aspettava**: sposta la sola pillola di
  invio, non specchia la barra. Le quattro letture indipendenti e le cinque verifiche avversariali
  del sesto giro, che non avevano trovato niente nel percorso normale, avevano ragione. Lezione, e
  vale oltre questa funzione: **«non funziona» dall'utente puo' voler dire «fa meno di quanto
  promette il nome»**, e nove agenti che leggono il codice non possono distinguere i due casi. La
  domanda da fare per prima e' che cosa si e' visto, non dove sta il difetto. Dalla segnalazione e'
  nato il secondo gradino (vocali a sinistra), qui sotto.
- **Il menu delle nostre funzioni va riordinato** (segnalato da Tony il 31/10/2026): «e' tutto uno
  dopo l'altro, tutto mischiato, non si capisce niente». `MorsegramSettingsActivity` ha otto sezioni
  con intestazione (Connessione, Chat, Aspetto, Notifiche, AI, Pieghevole, Privacy, Info) e i
  separatori grigi ci sono (`greydivider` a :1029), quindi non e' lo stile: e' che le voci sono una
  ventina in un unico rotolo e l'ordine non racconta niente. Da decidere con lui quali voci stanno
  insieme e che cosa va in una pagina propria.
- **Il ponte di accesso non e' stato provato su apparecchi veri** (0.1.16). Serve il Fold col debug
  Wi-Fi acceso e l'orologio associato. Vale anche per la corona del volume della 0.1.15, mai vista al
  polso.
- **L'`api_hash` resta recuperabile dalla storia git** (vedi la sezione dedicata): si chiude solo
  cambiando le credenziali su my.telegram.org, non riscrivendo i commit.
- **Le emoji SAS le disegnano due motori diversi** (0.1.16): il telefono usa le emoji di Telegram,
  l'orologio il font di sistema. Un glifo recente della tabella (p.es. `🪏`, `🫆`) potrebbe uscire
  come rettangolo vuoto al polso. Il confronto resta possibile, e cambiare la tabella — che e' quella
  di upstream — romperebbe la compatibilita' del modulo SAS.
- **Nessuna scadenza complessiva dell'handshake** (0.1.16), solo per messaggio: 3 min per aprire il
  telefono, 3 min per confrontare le emoji, 60 s per l'esito.
- **Il budget del perimetro è sfondato**: la formula della «Regola del perimetro», misurata il 31/10/2026 col perimetro della 0.1.16, dà **54 file, +329 / −86 righe** (43 file di codice `java/org/telegram` con 118 righe marcate, 11 file di build/manifest) contro il tetto dichiarato di ≤ 36 file / ≤ 300 righe. Serve una decisione esplicita come quella del 21/10/2026, oppure un taglio. Da notare per la decisione: il ponte di accesso della 0.1.16 è una funzione intera **a costo zero** dentro `org/telegram` (righe marcate invariate, 42/114 nel tronco della libreria), quindi il tetto non viene sfondato da quello che si aggiunge adesso ma da quello che c'era già.
- **Copia parallela del manifest non allineata**: `TMessagesProj/config/release/AndroidManifest_standalone.xml` — usato dal build type `standalone` di `TMessagesProj_App` (`build.gradle:158`) e dal modulo `TMessagesProj_AppStandalone` (:99, :102, :116) — fa indossare agli alias `ic_launcher_sa` e `icon_*_launcher_sa`, cioè 36 risorse che stanno **solo** in `TMessagesProj_AppStandalone/src/main/res` e che le nostre sovrascritture non coprono; la sua `ic_launcher_sa` adattiva ha perfino `icon_plane` come monocromatico. Quella variante porterebbe ancora l'aeroplanino. Non riguarda quello che spediamo (gli artefatti sono `assembleAfatRelease` e `bundleAfatRelease`), ma chi costruisse `afatStandalone` lo scoprirebbe da solo.
- **`:154` di `AppIconsSelectorCell`**: se il server blocca le funzioni premium (`premiumFeaturesBlocked()`), i tre slot `premium` escono dall'elenco di *upstream* — dal nostro selettore ci sono tutti e sei. Servirebbe una terza riga marcata, non spesa.
- **Un riordino dell'enum `LauncherIcon`** scambierebbe le icone fra gli slot **in silenzio**, perché `MorsegramIcons.ORDER` e la riga :135 passano `icon.ordinal()`. Una rinomina invece non compila. Il controllo è nel punto 14b della checklist.
- **Le sei icone hanno DUE nomi diversi a seconda di dove le si apre.** Il nostro selettore («Aspetto» di `MorsegramSettingsActivity`) le chiama **Ambra, Notte, Avorio, Contorno, Tasto, Doppia linea** (chiavi `MorsegramIcon*` in `values/` e `values-it/`); il selettore «Icona app» di upstream stampa `LocaleController.getString(icon.title)` (`AppIconsSelectorCell:289`), cioè le `AppIcon*` dichiarate da `LauncherIcon` (`LauncherIconController:37-42`) — **Default, Vintage, Aqua, Premium, Turbo, Nox** — e quelle **non si possono sovrascrivere** in `values/`, perché con `BuildVars.USE_CLOUD_STRINGS = true` le vince il pacchetto lingua scaricato dai server di Telegram. Stesse immagini, due nomi: Ambra si legge «Default», Notte «Vintage», Avorio «Aqua», Contorno «Premium» (senza paywall e senza lucchetto: lo decide `MorsegramIcons.paywalled`), Tasto «Turbo», Doppia linea «Nox». Non è un guasto e non si chiude con una riga marcata: va saputo prima che qualcuno lo segnali come difetto.
- **`all --check` del generatore esce 2 per un difetto preesistente del job themes**, non per le icone: la correzione di contrasto (`tools/contrasto_fix.py`) gira solo in generazione e mai in verifica (`Tools/morsegram_assets_gen.py:1190`), quindi i due `.attheme` risultano sempre «non aggiornati». Si chiuderebbe chiamando la correzione dentro `build_theme`, o confrontando dopo averla applicata; finché resta, il cancello da guardare è `launcher --check` (exit 0). Vedi il punto 14b.

## Il ponte di accesso dall'orologio: rotto all'origine (30/10/2026), rifatto al rovescio (31/10/2026)

> **Esito.** Il disegno descritto qui sotto come "cosa servirebbe" e' stato costruito nella 0.1.16.
> La diagnosi resta per intero perche' e' la ragione per cui il ponte e' fatto cosi' e non come
> l'app ufficiale: chi la cancella si ritrova a rifarla. Quello che e' cambiato sta in fondo,
> in "Com'e' fatto adesso".

Sull'orologio vero (OnePlus Watch 3, account vero) il chip "Accedi dal telefono" arriva fino in
fondo e poi il server risponde `webauth_token_expired`. Non e' una scadenza e non e' un nostro
bug di trasporto: **il meccanismo scelto non e' aperto ai client non ufficiali**. Il disegno va
rifatto, non corretto. Questa sezione esiste perche' la diagnosi non si rifaccia da capo.

**Che cosa fa il ponte oggi.** L'orologio trova il telefono sul Data Layer, apre una sessione
Diffie-Hellman con conferma a emoji (SAS) e aspetta. Al tocco finale su "Accedi" il telefono
**minta** un token di autorizzazione web con `TL_messages_requestUrlAuth(url =
"https://web.telegram.org/")` e lo rimanda cifrato in AES-GCM
(`TMessagesProj/src/main/java/org/telegram/ui/WearAuthSheet.java:390-412`, `buildEncryptedTokenWire`
righe 443-463). L'orologio lo consuma con
`checkAuthenticationWebToken(token, dcId)`
(`TMessagesProj_Wear/src/main/java/it/iotatec/morsegram/wear/auth/AuthViewModel.kt:199`), che nel
TDLib precompilato e' il wrapper di `auth.importWebTokenAuthorization(api_id, api_hash,
web_auth_token)`. E' il percorso che l'app Telegram ufficiale usa per il **suo** orologio, non il
QR al rovescio: sul telefono e' tutto codice di upstream (stringhe `WearAuth*` in
`TMessagesProj/src/main/res/values/strings.xml:10999-11002`, servizio in
`TMessagesProj/src/main/AndroidManifest.xml:587-594`, entrato con l'allineamento alla 12.8.0 del
16/06/2026), e il nostro `WearAuthBridge.kt` ne e' il rispecchiamento byte per byte.

**Dove nasce l'errore.** `webauth_token_expired` non e' nostro e non e' di TDLib: nel binario non
esiste nessuna stringa `webauth*`/`token_expired`; il messaggio arriva grezzo dal server e passa
verbatim per `Tdlib.kt:181` e `:194` dentro la cornice `auth_bridge_token_rejected`. Causa piu'
probabile: **`auth.importWebTokenAuthorization` vale solo dentro l'entitlement dell'app chiamante.**
Il token e' mintato per lo scope dell'app web/Wear ufficiale, mentre noi lo presentiamo con il
**nostro** api_id; il server non lo trova in quello scope e lo liquida come scaduto.

**Cosa e' stato escluso, con le prove.**
- *api_id disallineato fra i nostri due moduli*: no. `TMessagesProj/build.gradle:160-164` e
  `TMessagesProj_Wear/build.gradle:20-24` leggono le stesse proprieta', e in **tutti** i
  `BuildConfig.java` generati (wear debug/release, app debug/release/standalone) `APP_ID` ha lo
  stesso valore reale, non il 4 di test.
- *scadenza*: no. Il token nasce al tocco finale, quindi dopo pochi secondi e' consumato. I nostri
  `ANSWER_TIMEOUT_MS`/`TOKEN_TIMEOUT_MS` (3 min, `WearAuthBridge.kt:202-203`) sono attese **prima**
  che il token esista; dopo la consegna, con telefono e orologio sullo stesso DC di produzione,
  `loginWithToken` prende il ramo `else` da 10 s su uno `StateFlow` gia' in `WaitPhoneNumber` e
  ritorna subito. Il ramo da 30 s con `Tdlib.restart` scatta solo se `isTest` differisce.
- *ordine degli argomenti*: no. La firma e' `checkAuthenticationWebToken(String token, int dcId)`.
- *nostro trasporto*: no. DH, SAS, AES-GCM e Data Layer hanno funzionato, il token e' arrivato e si
  e' decifrato: altrimenti avremmo visto `auth_bridge_protocol_error`.

E' esattamente l'esito negativo del gate (a) previsto in `../WEAR-AUTO.md:29` e conferma
l'avvertenza di riga 10 ("`checkAuthenticationWebToken` e' solo app ufficiali").

**Cosa servirebbe: invertire i ruoli e passare dal meccanismo QR**, che e' aperto a tutti i client.
L'orologio chiama `requestQrCodeAuthentication` (lo fa gia', `AuthViewModel.kt:244`), TDLib emette
`AuthorizationStateWaitOtherDeviceConfirmation.link` = `tg://login?token=<base64url>`; l'orologio
manda quel link al telefono su un percorso nuovo (p.es. `/mg-wear-auth/qrlink`, riusando la sessione
DH e la chiave AES-GCM che ci sono gia'); il telefono lo decodifica e chiama
`TL_auth_acceptLoginToken` — le stesse sei righe che upstream esegue quando si inquadra un QR
(`LaunchActivity.java:3221-3232`, `Base64.decode(..., Base64.URL_SAFE)`) — dietro un foglio di
conferma. Per l'utente resta "accedi dal telefono" con un tocco, senza inquadrare nulla, e il QR
rimane la riserva.

Costo di perimetro: il modulo orologio e' nostro, quindi gratis. Sul telefono **non** si toccano
`WearAuthSheet`/`WearAuthListenerService` (sono di upstream): serve un nostro
`WearableListenerService` in `it.iotatec.morsegram` con un prefisso di percorso diverso, dichiarato
come blocco nuovo nel manifest del modulo app. Zero righe dentro `org/telegram`.

Resta invariato il nodo 2FA: con il QR, anche via ponte, un account con verifica in due passaggi
chiede la password cloud sull'orologio (il conflitto con WO-P6 di `../WEAR-AUTO.md`).

### Com'e' fatto adesso (0.1.16)

**Il segreto lo tiene l'orologio.** Il token non e' piu' mintato dal telefono: e' quello del
percorso QR, chiesto dall'orologio con il **nostro** api_id, e il telefono fa la sola chiamata
aperta a tutti i client, `auth.acceptLoginToken`. Protocollo nuovo sul prefisso **nostro**
`/mg-wear-auth/` (sette percorsi), DH + SAS a quattro emoji + AES-256-GCM identici a prima:

```
watch -> phone  /mg-wear-auth/offer   sessionId(16) || watchPub(256)
phone -> watch  /mg-wear-auth/answer  sessionId(16) || noncePhone(16) || phonePub(256)
phone -> watch  /mg-wear-auth/ready   sessionId(16)                      (al tocco su "Accedi")
watch -> phone  /mg-wear-auth/qr      sessionId(16) || iv(12) || GCM(token di login grezzo)
                                      AAD "mg-wear-auth/qr"
phone -> watch  /mg-wear-auth/result  sessionId(16) || iv(12) || GCM(byte stato || messaggio utf8)
                                      AAD "mg-wear-auth/result"
                                      stato: 1 accettato, 0 rifiutato dal server, 2 attesa scaduta
phone -> watch  /mg-wear-auth/declined  sessionId(16)   in chiaro
watch -> phone  /mg-wear-auth/cancel    sessionId(16)   in chiaro
```

**Perche' c'e' `/ready`, e non si manda il token subito.** Il token QR vive pochi secondi e TDLib lo
rinnova da se' riemettendo `WaitOtherDeviceConfirmation` con un link nuovo. Spedirlo insieme
all'offer significherebbe consegnarne uno scaduto, perche' fra l'offer e il tocco finale passa tutto
il tempo che serve all'utente per prendere il telefono e confrontare le emoji. Quindi il telefono lo
**chiede** nell'istante in cui sta per usarlo: `StateFlow.first` restituisce subito il valore
corrente, cioe' il link piu' fresco. Le due attese sono accordate a mano e vanno lette insieme:
l'orologio si da' 20 s per avere un link (`AuthViewModel.QR_LINK_TIMEOUT_MS`), il telefono aspetta
il `/qr` per 30 s (`MorsegramWearAuth.QR_WAIT_MS`). **Se si abbassa la seconda sotto la prima si
annulla un accesso che stava per riuscire**: il commento su entrambe lo dice.

**Perche' lo stato di `/result` e' un byte e non un booleano.** Il terzo valore (2, attesa scaduta)
copre il caso in cui il `/qr` arriva **dopo** che il telefono ha chiuso l'attesa: senza di esso
l'orologio non riceverebbe nessun esito, andrebbe in `TimeoutException` e direbbe "controlla di
avere Morsegram 0.1.16 sul telefono" — una bugia, perche' il telefono ce l'ha e ha risposto. Con il
terzo stato dice la cosa vera (tempo scaduto, riprova). I valori sono duplicati a mano in
`MorsegramWearAuth.RESULT_OK/REFUSED/GAVE_UP` e `WearAuthBridge.RESULT_OK/GAVE_UP`.

**Il token va al nodo che ha firmato l'answer, non a chi manda il `/ready`.** Un `/ready`
contraffatto (il sessionId non e' segreto) non sposta la destinazione, e comunque solo il telefono
vero ha la chiave per aprire il `/qr`.

**Costo di perimetro: zero righe dentro `org/telegram`** — misurato, non stimato: le righe marcate
nei file java di upstream restano **42 file / 114 righe**, le stesse della 0.1.15, e il diff ristretto
a `java/org/telegram` di entrambi i moduli non stampa niente. Il foglio di
upstream (`org/telegram/ui/WearAuthSheet.java`, `org/telegram/messenger/WearAuthListenerService.java`,
`/tg-wear-auth/`) e' **intatto e non riceve piu' nulla**: resta dichiarato nel manifest della
libreria. Il nostro lato telefono e' tutto in file nuovi:
`TMessagesProj/src/main/java/it/iotatec/morsegram/wear/MorsegramWearAuth.java` (i due fogli, la
crittografia, `acceptLoginToken`) e `MorsegramWearAuthService.java` (il `WearableListenerService`),
piu' **12 righe di dichiarazione** nel manifest del modulo app, che e' un componente nostro e non
una patch su logica upstream. Le stringhe stanno in `TMessagesProj_App/src/main/res/values/strings.xml`
e nel gemello `values-it/` (chiavi `MorsegramWearAuth*`, fuori dal perimetro per formula).

**La crittografia e' duplicata di proposito, e le due copie devono coincidere.** `DH_P`, `encode256`,
`sha256`, `bytesToLong` e soprattutto la **tabella delle 200 emoji** vivono due volte:
`MorsegramWearAuth.EMOJIS` e `WearAuthBridge.EMOJIS`. La lunghezza dell'array entra nel modulo, percio'
una riga diversa fa mostrare emoji diverse ai due schermi e l'utente **annulla un accesso legittimo**
credendo a un attacco. Il javadoc di entrambe lo dice; chi tocca una tabella tocca anche l'altra.
Si controlla senza fidarsi dell'occhio, estraendo le tre tabelle e confrontandole elemento per
elemento (le nostre due piu' quella di upstream, da cui discendono): misurato il 31/10/2026,
**200 voci, tutte e tre identiche**.

**2FA: resta come con il QR, e il testo lo dice.** Con la verifica in due passaggi attiva il server,
dopo l'accettazione, chiede la password cloud **all'orologio** — non e' una nostra scelta, e' il
percorso QR. La schermata password dell'orologio esiste gia' (`AuthUiState.Password`, campo Compose
in-app, niente dettatura, niente salvataggio) e si usa.

**Su un rifiuto del server non si propone piu' il QR.** `auth_bridge_token_rejected` e'
stato sostituito da `auth_bridge_refused` (`%1$s` = il testo del server) e `failBridge` viene
chiamata con `suggestQr = false`: inquadrare il codice farebbe **la stessa** chiamata e prenderebbe
lo stesso errore, quindi mandare l'utente la' sarebbe una bugia. Il chip "Riprova" resta.

**Versioni disallineate.** Un orologio 0.1.16 con un telefono 0.1.15 o precedente non trova nessuno
sul prefisso nuovo: l'attesa scade e `auth_bridge_timeout` adesso dice di controllare di avere sul
telefono Morsegram 0.1.16 o piu' recente. Vanno aggiornati entrambi.

**Perche' i due messaggi cifrati hanno un AAD diverso.** Viaggiano sotto la stessa chiave. Senza
separazione di direzione, un `/qr` rimandato indietro sul percorso `/result` si decifrerebbe senza
errori, e il suo primo byte — il primo byte del token di login — finirebbe letto come stato: con il
valore 1 l'orologio crederebbe a un "accettato" mai avvenuto e resterebbe per sempre su "Accesso in
corso". Con `AAD "mg-wear-auth/qr"` e `AAD "mg-wear-auth/result"` la verifica del tag fallisce e il
messaggio viene scartato. Le due coppie di costanti sono duplicate a mano nei due file.

### Che cosa ha trovato la revisione, e cosa e' stato fatto (31/10/2026)

Venti agenti su cinque dimensioni (protocollo, crittografia, stato dell'orologio, stato del
telefono, build e risorse), ognuna con una verifica avversariale delle sue segnalazioni. **Corretti**
in questo giro, in ordine di gravita':

1. *Le tre mappature `-ffile-prefix-map` non arrivavano a nessun compilatore* — bloccante, confermato
   dal binario. Vedi la sezione dei percorsi: rifatto con `CMAKE_PROJECT_INCLUDE`.
2. *Il foglio non poteva comparire ad app chiusa*, che e' il caso normale: senza attivita' viva
   `sheet.show()` su un context di applicazione muore con `BadTokenException`. Ora si riprova per 6 s
   finche' `LaunchActivity.instance` c'e', e il ripiego sul context di applicazione e' stato tolto.
3. *La risposta di `acceptLoginToken` toccava la UI di una sessione sorpassata.* La coda di
   `ConnectionsManager` non ha scadenza: un esito in ritardo chiudeva il foglio di un'altra sessione
   sotto le dita dell'utente. Ora il `/result` parte sempre (chiave e nodo sono quelli catturati) ma
   foglio e `currentSession` si toccano solo se sono ancora i suoi. Stessa guardia sulla consegna
   dell'`/answer`, che mostrava le emoji della sessione vecchia.
4. *Il `/ready` era accettato da qualunque nodo.* Ora solo da quello che ha firmato l'answer.
5. *Il `/cancel` era vuoto*, quindi un cancel in ritardo (il "Riprova" dell'orologio) chiudeva la
   sessione appena aperta. Ora porta il sessionId e il telefono lo verifica.
6. *Nessun `/cancel` quando il ponte falliva da solo*: il foglio sul telefono restava ad aspettare un
   token che non sarebbe mai arrivato. Ora glielo chiude.
7. *`PhoneGaveUp` mostrava `auth_bridge_timeout`*, cioe' esattamente la frase falsa che il terzo stato
   era stato introdotto per evitare ("controlla di avere la 0.1.16 sul telefono", detto a un telefono
   che ce l'ha e ha risposto). Stringa dedicata, `auth_bridge_phone_gave_up`.
8. *Un errore di `requestQrCodeAuthentication` era invisibile sul percorso ponte*: l'utente leggeva
   "nessun codice da passare" invece del motivo vero. Ora il ramo `NoToken` preferisce `qrError`.
9. *Le nostre frasi passavano da `showForError`*, che le incorniciava come "Errore sconosciuto: <frase
   intera>". Due helper separati: uno per le frasi nostre, uno per i codici del server.
10. *Nessun aggancio alla chiusura del foglio*: chi lo scartava con uno swipe lasciava l'orologio ad
    aspettare la scadenza. Ora la chiusura manda `RESULT_GAVE_UP`.
11. *Nessuna separazione di direzione in AES-GCM* (vedi il paragrafo sopra).
12. Codice morto in `Tdlib` dopo la rimozione di `loginWithToken`: via `restart()`,
    `closeClientLocked()` e il setter di `useTestDc`, che resta un `val`.

Un tredicesimo caso non l'ha trovato la revisione, e' venuto fuori ripassando il flusso a mano, e
vale piu' di diversi altri perche' e' un gesto **normale**: chiudere il foglio sul telefono
**prima** di "Avanti". A quel punto una chiave condivisa non esiste ancora, quindi non si puo'
mandare un `/result` autenticato, e l'orologio restava tre minuti su "Conferma sul telefono" per poi
dire la frase sbagliata sulla versione dell'app. Da qui il settimo percorso, `/declined`, con il
solo sessionId in chiaro: lo manda il telefono anche quando non ha nessun account attivo o non
riesce ad aprire il foglio. Non e' autenticato — al massimo un nodo che conosce il sessionId fa
annullare un tentativo, che si rimedia con "Riprova" — e in cambio toglie un'attesa cieca di tre
minuti dal caso piu' comune di tutti.

**Lasciate stare, con il motivo.**
- *Uno stato ignoto in `/result` viene trattato come rifiuto.* E' il lato prudente: un telefono piu'
  nuovo che inventasse un quarto stato non deve far credere a un accesso riuscito.
- *Nessuna scadenza complessiva dell'handshake*, solo per messaggio. Il tetto pratico e' comunque di
  pochi minuti e l'utente puo' sempre tornare indietro.
- *Le tabelle emoji sono identiche ma le disegnano due motori diversi*: il telefono usa le emoji di
  Telegram, l'orologio il font di sistema. Un glifo nuovo (p.es. 🪏, 🫆) potrebbe uscire come
  rettangolo vuoto al polso. Reale, ma il confronto resta possibile e la tabella e' quella di
  upstream: cambiarla sarebbe peggio.
- *Un account su backend di prova e' selezionabile* e porterebbe `acceptLoginToken` a un rifiuto
  certo. L'errore viene riportato, e un backend di prova sul telefono e' uno stato da sviluppo.

**Cosa NON e' verificato.** Il giro completo sull'orologio vero non e' stato fatto: serve il Fold con
il debug Wi-Fi acceso e l'orologio associato. E' verificato che compila, che le tre tabelle emoji
combaciano elemento per elemento e che le mappature dei percorsi arrivano a tutti e 1749 i comandi di
compilazione; il comportamento con 2FA e' **atteso** (comportamento documentato del percorso QR di
TDLib), non visto.

## Due cose che escono dal pacchetto e non dovrebbero (30/10/2026)

> **Stato al 31/10/2026.** La prima (i percorsi nella libreria nativa) e' **chiusa nella 0.1.16**:
> la storia completa, col primo tentativo fallito e il modo di verificarla in un minuto invece che
> in mezz'ora, sta nel punto 1. La seconda (l'`api_hash` nella storia git) **resta aperta** e si
> chiude solo cambiando le credenziali su my.telegram.org.

Trovate dal giro di controlli prima di pubblicare la 0.1.15, **nessuna delle due nuova di questa
versione**: ci sono identiche nella 0.1.13 e nella 0.1.14 gia' pubblicate, quindi trattenere la
0.1.15 non ritirerebbe niente. Vanno messe a verbale perche' nessuna delle due si vede guardando
i sorgenti, e il controllo che facevo prima — cercare nei dex, negli assets, nel manifest e nelle
risorse — **non le trova**.

**1. 427 percorsi assoluti della macchina di sviluppo dentro la libreria nativa.** In
`lib/arm64-v8a/libtmessages.49.so`, dentro `.rodata`, ci sono 427 stringhe della forma
`/Users/tony/Claude/xgram-upstream/Telegram/TMessagesProj/jni/...` — l'espansione di `__FILE__`
nelle macro `RTC_CHECK`/`RTC_LOG` di webrtc e negli assert di tgcalls. Non sono informazioni di
debug strippabili: la libreria non ha ne' `.symtab` ne' `.debug_info`, sono costanti di runtime
vere. Chi scarica l'APK legge il nome utente macOS e la disposizione dell'albero di progetto.
Nessuna credenziale esce di qui (niente `~/.gradle`, niente `~/.morsegram`, niente percorso del
keystore), e l'APK dell'orologio non contiene `libtmessages`.
Si vede cosi': `unzip -qq -o <apk> 'lib/*' -d <cartella vuota> && strings -a
<cartella>/lib/arm64-v8a/libtmessages.49.so | grep -c '/Users/tony'` → **427**, lo stesso numero
sulla 0.1.14 e sulla 0.1.13.
Attenzione a non copiare la diagnosi sbagliata che gira: il progetto **ha gia'** flag di quel tipo,
in `TMessagesProj/jni/prebuild/common.sh:79` (`REPRODUCIBLE_PATH_FLAGS`, con un commento che cita
esattamente questo rischio) e in `build_ffmpeg.sh:147-152`, `build_dav1d.sh:91-96`,
`build_libvpx.sh:109-114` — ma coprono i soli prebuild, non la compilazione cmake di `tmessages.49`.

**Chiuso nella 0.1.16, al secondo tentativo. Il primo e' istruttivo e va scritto.**

*Tentativo 1, fallito:* `cFlags`/`cppFlags` nel blocco `cmake` di `TMessagesProj/build.gradle`. Sembra
la cosa giusta — AGP li mette in `CMAKE_C_FLAGS`/`CMAKE_CXX_FLAGS` — ma **non arriva al compilatore
nemmeno un flag**, perche' due CMakeLists di upstream *sovrascrivono* quelle variabili invece di
aggiungerci:

```
TMessagesProj/jni/CMakeLists.txt:7       set(CMAKE_CXX_FLAGS "-DANDROID -g")
TMessagesProj/jni/CMakeLists.txt:8       set(CMAKE_C_FLAGS "-w -std=c11 -DANDROID ...")
TMessagesProj/jni/voip/CMakeLists.txt:3  set(CMAKE_CXX_FLAGS "-std=c++17 -DANDROID -g")
```

Pagata una ricompilazione nativa intera per scoprirlo, e il controllo che l'ha smascherato e' il
confronto col binario della versione precedente: `/Users/tony` **427** e `/jni/` **604** nella
0.1.15 e nella 0.1.16 costruita cosi', **identici**. Lezione: dopo un cambio di flag nativi il
numero da guardare non e' «e' diminuito?» ma «e' diverso da prima?».

*Tentativo 2, quello che funziona:* `add_compile_options` dentro un file nostro,
`TMessagesProj/jni/morsegram-percorsi.cmake`, agganciato con
`-DCMAKE_PROJECT_INCLUDE=<quel file>` fra gli `arguments`. Funziona perche' `add_compile_options`
scrive la proprieta' di directory `COMPILE_OPTIONS`, che `set(CMAKE_CXX_FLAGS ...)` **non tocca** e
che i sottoprogetti ereditano al momento della `add_subdirectory`: cosi' copre anche `voip`,
nonostante la sua riga 3. **Costo di perimetro: zero righe dentro i CMakeLists di upstream** (il
file e' nuovo, l'unica riga toccata e' negli `arguments` di `TMessagesProj/build.gradle`, che e'
gia' nel perimetro).

Come si verifica **senza** ricompilare, prima di spendere mezz'ora: basta la configurazione, che
rigenera `compile_commands.json`.

```bash
./gradlew ":TMessagesProj:configureCMakeRelWithDebInfo[arm64-v8a]" -PMORSEGRAM_ABI=arm64-v8a
# poi: quante voci hanno i flag, su 1749 totali
python3 -c "import json;cc=json.load(open('TMessagesProj/.cxx/RelWithDebInfo/<hash>/arm64-v8a/compile_commands.json'));\
print(sum('ffile-prefix-map' in (e.get('command') or ' '.join(e.get('arguments',[]))) for e in cc), len(cc))"
```
Misurato il 31/10/2026: **1749 su 1749**, voip (1358) e tgcalls (76) compresi. Col tentativo 1:
**0 su 1749**.

*Esito sull'APK della 0.1.16:* `/Users/tony` **0** (erano 427), `/home/` 0, e il conto torna al byte —
le stesse stringhe ci sono ancora, ora come `/jni/voip/...` (**401**) e `/jni/tgcalls/...` (**26**),
401 + 26 = 427. Nessun messaggio di assert e' stato perso: hanno solo smesso di dire su che macchina
sono stati compilati. La `.so` dentro l'APK passa da 22.130.800 a 22.106.224 byte.

Attenzione a un numero che inganna: `grep -c '/jni/'` dava **604 sia prima sia dopo**, perche' i 427
percorsi assoluti *contenevano* `/jni/` (`.../TMessagesProj/jni/voip/...`) ed erano quindi gia'
dentro quel 604. L'unico contatore che distingue le due situazioni e' `grep -c '/Users/'`.

Due avvertenze pratiche. La misura va fatta **sulla `.so` dentro l'APK**, non su quella in
`build/intermediates/cxx/.../obj/`: quella e' non strippata (251 MB contro 22) e ha molte piu'
stringhe, tanto che li' i percorsi `/Users/tony` *aumentano* (1453) perche' compare l'informazione
di debug. E ogni cambio di questi flag fa nascere una cartella nuova in `TMessagesProj/.cxx/` e
**abbandona la precedente**, senza che nulla la ripulisca: misurato il 31/10/2026, **33 GB** in
`.cxx` (4 GB per ogni variante RelWithDebInfo, 8,6 GB per ogni Debug) piu' 6,1 GB in
`build/intermediates/cxx`. Si vede con `du -sh TMessagesProj/.cxx/*/*/`; quella viva e' la sola il
cui nome compare in `android_gradle_build.json` dell'ultima build. Vanno tolte a mano, e costano
solo una ricompilazione se si sbaglia.

**2. L'`api_hash` e' recuperabile dalla storia git, ed e' gia' pubblica.** Ai tempi della 0.1.0 e
della 0.1.1 due APK compilati furono committati in `dist/`, e dentro quei binari l'hash sta come
costante: i commit sono antenati di `HEAD` e sono gia' su `morsegramapp/main`. Ignorare il percorso
non riscrive i commit, quindi `.gitignore:18` (che oggi esclude `dist/*.apk` e `dist/*.aab`, e la
prassi e' chiusa da allora) impedisce il ripetersi ma non ritira il passato. Le password del
keystore e il percorso di `RELEASE_STORE_FILE` non sono in nessun commit: solo l'hash.
Si vede senza stamparlo: `H=$(grep '^MORSEGRAM_APP_HASH=' ~/.gradle/gradle.properties | cut -d= -f2)
&& git log --all -S"$H" --oneline --name-only` → i due soli file coinvolti,
`dist/Morsegram-0.1.0-wear.apk` e `dist/Morsegram-0.1.1-wear.apk`; lo stesso comando su `HEAD` non
trova niente.
Va detto per intero: un `api_hash` dentro un APK e' **normale** per qualunque client Telegram ed e'
estraibile da chiunque abbia il pacchetto, quindi non e' un segreto che si possa difendere a lungo.
Quello che cambia e' solo la fatica: dal binario serve estrarlo, dalla storia git basta un `git log`.
Se un giorno si volesse chiudere davvero, l'unica strada e' **cambiare le credenziali
dell'applicazione** su my.telegram.org, non riscrivere la storia.

## Una build di debug non si da' a nessuno (30/10/2026)

Provando ad accedere ai **server di prova** di Telegram per vedere finalmente la barra di scrittura
con un account, e' venuto fuori un fatto che vale la pena scrivere: la build di **debug** stampa nel
logcat, in chiaro, la richiesta `TL_auth_sendCode` completa — **`api_id` e `api_hash` compresi**. E'
il log MTProto di upstream (`DEBUG_PRIVATE_VERSION`), non una cosa nostra, ed e' spento nelle build
di release; ma significa che chiunque abbia `adb` o un'app con `READ_LOGS` su quel telefono si porta
via le credenziali dell'applicazione. **Le build di debug restano sulla macchina di sviluppo**:
l'APK che si da' in mano a qualcuno e' solo quello di `dist/`, costruito in release.

Il tentativo di accesso, per il verbale: il server di prova **accetta il nostro `api_id`** e manda
davvero il codice (`auth.sentCode`, tipo SMS, lunghezza 5), quindi il percorso d'accesso e' sano. Ma
il codice statico documentato — la cifra del DC ripetuta cinque volte — **viene rifiutato**:
`PHONE_CODE_INVALID` su `9996611234`, `9996611111` e `9996631234`, e `9996621234` torna addirittura
`PHONE_NUMBER_INVALID`. Il selettore «Test Backend» compare solo con `BuildVars.DEBUG_VERSION`
(`LoginActivity:2478`). Finche' questo non si sblocca, **la barra di scrittura resta non vista**: e'
il motivo per cui la modalita mancini e' verificata leggendo il codice e non guardando lo schermo.

## Artefatti distribuibili: come si costruiscono (e l'errore da non ripetere)

Costruire con `-Pandroid.injected.build.abi=<abi>` (l'iniezione che usa Android Studio quando premi Run)
produce un APK in `build/intermediates/apk/...` **marcato `testOnly`**: sul telefono l'installazione fallisce
con "applicazione non installata" e Google Play rifiuta il bundle. E' successo con la 0.1.0.

Per limitare le architetture usare invece la proprieta' nostra, che passa da `ndk.abiFilters`:

```bash
# APK sideload (con aggiornamento in-app)
./gradlew :TMessagesProj_App:assembleAfatRelease -PMORSEGRAM_ABI=arm64-v8a -PMORSEGRAM_SIDELOAD
# bundle per Google Play (senza updater)
./gradlew :TMessagesProj_App:bundleAfatRelease -PMORSEGRAM_ABI=arm64-v8a
# orologio
./gradlew :TMessagesProj_Wear:assembleRelease
```

Gli artefatti buoni stanno in `build/outputs/`, **mai** in `build/intermediates/`.
Prima di pubblicare qualunque file: `tools/check-artifact.sh <file>` (controlla percorso, `testOnly`,
firma v2, allineamento 16 KB, ABI incluse) e, per un APK, almeno una installazione vera
(`adb install -r` senza `-t`: se serve `-t`, il file non e' distribuibile).

Nota per il primo caricamento su Play: la 0.1.0 contiene solo `arm64-v8a`. Per coprire anche i dispositivi
a 32 bit va costruita senza `-PMORSEGRAM_ABI` (build nativa piu' lunga).

## Due edizioni dallo stesso codice

`it.iotatec.morsegram.MorsegramEdition` e' l'unico punto che le distingue, e il suo javadoc e' la
regola: chi aggiunge una funzione guarda li' per sapere dove puo' stare.

```bash
# sideload: APK delle release su GitHub, con aggiornamento in-app e sblocchi locali
./gradlew :TMessagesProj_App:assembleAfatRelease -PMORSEGRAM_ABI=arm64-v8a -PMORSEGRAM_SIDELOAD
# Google Play: nessuna delle due cose sopra
./gradlew :TMessagesProj_App:bundleAfatRelease -PMORSEGRAM_ABI=arm64-v8a
```

Il flag diventa `BuildConfig.MORSEGRAM_SIDELOAD`, una costante di compilazione: nel pacchetto per
Play R8 elimina i rami morti, quindi quel codice non e' nascosto, non c'e'.

**Solo sideload** (lo vietano le policy di Google Play, non Telegram): aggiornamento in-app, perche'
un'app dello Store non puo' aggiornarsi da sola; sblocchi locali delle funzioni a pagamento di
Telegram, perche' sbloccare il servizio a pagamento di un altro e' comportamento ingannevole.

**In nessuna delle due** (lo vietano i termini delle API di Telegram, e si paga con l'account
dell'utente): conferme di lettura nascoste o finto stato offline, messaggi sponsorizzati rimossi,
messaggi cancellati dagli altri conservati, invio senza che sia l'utente a premere invio.

Prima di distribuire qualunque file: `tools/check-artifact.sh <file>`.

Che la separazione fra le due edizioni sia vera non si deduce dal codice, si verifica
sull'artefatto, a ogni rilascio e in quest'ordine:

```bash
Tools/check-unlocks.sh sideload <apk sideload>   # devono esserci tutte
Tools/check-unlocks.sh play     <apk per Play>   # non deve esserci niente
```

Le tracce (chiavi di preferenza di `LocalUnlocks`, nomi delle stringhe, testi in tutte le lingue)
le legge dai sorgenti, quindi uno sblocco aggiunto domani entra nel controllo da solo invece di
dipendere da un elenco scritto a mano; cerca in **tutti** i file dell'apk, e le risorse le legge
con `aapt2` perche' i nomi dentro `resources.arsc` sono UTF-16 e un grep di byte non li vedrebbe.
Il primo comando e' il controllo positivo del secondo: un "pulito" sul pacchetto per Play vale
solo se la stessa ricerca, sull'APK sideload, le trova tutte. Quando non riesce a leggere l'apk lo
script esce **2, controllo NON eseguito**, e non "pulito": la prima versione faceva `cd` prima di
`unzip`, percio' con l'apk indicato per percorso relativo non estraeva niente, non trovava niente
e promuoveva qualunque pacchetto, compreso uno pieno di sblocchi.

### Chiave di firma (dalla 0.1.17)

La chiave delle versioni 0.1.0-0.1.16 e' andata persa il 15/12/2026. La 0.1.17 e' firmata con una
chiave nuova (alias `morsegram`, RSA 4096, SHA-256
`0E:97:CE:E6:59:F1:38:0B:2C:3C:5C:FB:07:9B:D5:EB:BD:31:F7:37:33:E5:E8:8E:6C:3D:2C:AB:14:2B:3C:A8`):
chi aveva la 0.1.16 deve disinstallare e reinstallare (updater e Obtainium rifiutano il cambio di
firma, come devono). La chiave sta nei secret della CI (`RELEASE_KEYSTORE_BASE64` e password) e in
una copia fuori dal repository: **mai nel repository**, e averne sempre un backup.

### Prima di ogni rilascio: alzare APP_VERSION_CODE

`APP_VERSION_CODE` in `Telegram/gradle.properties` va alzato di uno a **ogni** versione
pubblicata. Non e' una formalita':

- l'aggiornamento in-app installa solo un APK con `versionCode` **strettamente maggiore** di
  quello installato (vedi `update/Updater.verify`): a parita' di numero l'aggiornamento viene
  rifiutato in silenzio e l'utente non capisce perche';
- Google Play rifiuta un bundle con un numero gia' visto, anche se il caricamento precedente
  era fallito.

Il numero del pacchetto esce come `APP_VERSION_CODE * 10 + indice architettura` (9 per `afat`).

### Mai `git add -A` mentre un agente lavora nell'albero

Fra la 0.1.8 e la 0.1.10 tre release sono uscite con dentro il lavoro sugli sblocchi locali,
ancora in corso in parallelo nello stesso albero: i commit dicevano "correzione dei temi" e
portavano anche altro. Il colpevole e' `git add -A`.

Quando un lavoro parallelo e' in corso si committano **i percorsi che si sono toccati**, uno per
uno, e prima si guarda `git status`. Se l'albero contiene roba di qualcun altro, o si aspetta o
si committa per percorso. Un commit che non corrisponde al suo messaggio e' peggio di un commit
mancante: inganna chi legge la storia, a cominciare da noi fra tre mesi.

## Rebase 13.0.2 → 13.4.6 (15/12/2026, 0.1.17)

Merge di `DrKLO/Telegram` master (4a0740dc2, «update to 13.4.6 (7421)») sopra Morsegram, non rebase:
la storia di Morsegram contiene gia' f32ffeec (13.0.2), quindi `git merge upstream/master` lavora a tre
vie. Undici file in conflitto, diciotto punti; tutto il resto si e' fuso da solo. Le scelte:

- **Build**: upstream passa ad AGP 9.5.2 / Gradle 9.9.2 e sposta codice versione e filtro varianti in
  `TelegramBuildAppPlugin` (buildSrc). L'eccezione S5 per `nonMinifiedRelease`/`benchmarkRelease` vive ora
  li' (`beforeVariants`). Kotlin resta 2.3.21 (Wear/Compose). La libreria non dichiara piu' `targetSdk`.
- **Pieghevoli**: upstream decide i due pannelli in un solo punto (`isTabletSplitMode`, usato da
  `checkLayout`; onMeasure/onLayout seguono `tabletFullSize`) e rilancia `checkLayout` quando la decisione
  cambia senza cambio di configurazione, cioe' proprio aprendo e chiudendo un pieghevole. I tre agganci
  `FoldLayout.twoPanes` in LaunchActivity diventano uno, dentro `isTabletSplitMode`.
- **Chat nascoste nelle cartelle**: `includesDialog` ha un overload con `ignoreRead`; l'aggancio sta nel
  nuovo, a cui delega il vecchio.
- **BuildVars**: `SUPPORTS_FPNV` (verifica del numero via Firebase, nuova) a `false`: solo app id ufficiali.
- **Manifest**: upstream toglie `ACCESS_BACKGROUND_LOCATION`.
- **APP_VERSION_CODE** segue upstream (7421): resta strettamente maggiore di 7190, come chiede l'updater.

Per il prossimo rebase: `git remote add upstream https://github.com/DrKLO/telegram`,
`git fetch --depth=50 upstream master`, `git merge upstream/master`, poi `git submodule update --init`
(i sottomoduli nativi cambiano spesso: libyuv e libsrtp vengono da chromium.googlesource.com).
