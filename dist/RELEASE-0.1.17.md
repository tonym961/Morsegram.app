# Morsegram 0.1.17

**Morsegram passa a Telegram 13.4.6: niente piu' richieste di aggiornare. In piu' il microfono passa a
sinistra con l'invio, i contatti si sincronizzano anche accanto a Telegram ufficiale, e al primo avvio
l'app dice chiaramente cos'e'.**

## Basata su Telegram 13.4.6

Fino alla 0.1.16 Morsegram era costruito su Telegram 13.0.2, di meta' ottobre, e Telegram iniziava a
chiedere di aggiornare. La 0.1.17 e' costruita sulla **13.4.6 dell'8 dicembre**: tutto quello che
Telegram ha aggiunto in questi due mesi arriva anche qui, con le funzioni di Morsegram al loro posto.
Sui pieghevoli c'e' un miglioramento gratuito: Telegram ora ricalcola i due pannelli anche quando apri
o chiudi il telefono senza ruotarlo, che e' proprio il caso del Fold.

## Da questa versione va reinstallata da zero

La 0.1.17 e' firmata con **una chiave nuova**: quella delle versioni fino alla 0.1.16 e' andata
persa. Android non installa un aggiornamento firmato con una chiave diversa, quindi **questa volta
l'aggiornamento automatico e Obtainium non funzionano**:

1. Disinstalla Morsegram 0.1.16 (anche dall'orologio, se c'e').
2. Installa `Morsegram-0.1.17-sideload.apk` (e `Morsegram-0.1.17-wear.apk` sull'orologio).
3. Rientra con il tuo numero: le chat sono nel cloud di Telegram e tornano tutte.

Si perdono solo le impostazioni salvate sul telefono: pin locali, elenco delle chat nascoste e
relativo PIN, scelte nelle impostazioni di Morsegram. Telefono e orologio devono essere entrambi
alla 0.1.17, altrimenti non si riconoscono. Dalla 0.1.18 in poi gli aggiornamenti tornano automatici.

Impronta SHA-256 del nuovo certificato, per chi vuole controllare:
`0E:97:CE:E6:59:F1:38:0B:2C:3C:5C:FB:07:9B:D5:EB:BD:31:F7:37:33:E5:E8:8E:6C:3D:2C:AB:14:2B:3C:A8`

## Mancini: anche il microfono a sinistra

**Impostazioni → Morsegram → Invio a sinistra**, poi il nuovo interruttore per il microfono.
Quando il campo e' vuoto, nella corsia a sinistra c'e' il tasto dei vocali; quando scrivi, c'e'
l'invio. Con il microfono si spostano il cerchio della registrazione, le onde, il lucchetto e i
tasti che gli stanno attorno. Il campo di testo non salta piu' di lato al primo carattere.

L'interruttore e' separato e spento di default: e' l'unica parte che tocca la registrazione, e
spegnendolo l'invio a sinistra continua a funzionare.

Corretto anche un caso in cui la modalita' si spegneva da sola e per sempre in una chat, dopo una
ricerca inline di un bot con la didascalia vuota.

## I contatti si sincronizzano anche con Telegram ufficiale installato

Morsegram registrava il proprio account di sistema con lo stesso tipo di Telegram ufficiale. Un tipo
di account appartiene a una sola app: con Telegram installato il sistema rifiutava Morsegram e la
sincronizzazione dei contatti si fermava senza dire niente. Ora l'account e' davvero di Morsegram, e
in **Impostazioni di sistema → Account** la voce *Impostazioni account* apre Morsegram invece di
Telegram.

Reinstallando, viene creato l'account nuovo e i contatti si risincronizzano
da soli.

## Al primo avvio, un avviso

Morsegram si presenta per quello che e': un client **non ufficiale** che usa le API di Telegram, non
realizzato ne' approvato da Telegram. Per proseguire si accettano i Termini di servizio di Telegram,
che restano quelli che valgono per il tuo account. Compare una volta sola, anche a chi aggiorna.

## Dietro le quinte

Il repository ha ora una CI: controlli rapidi a ogni modifica e una build di rilascio che parte solo
da un tag di versione e verifica ogni file prima di pubblicarlo.

## Cosa non e' stato provato

- **Nessuna parte della 0.1.17 e' stata ancora provata su un telefono**: gli APK compilano e passano
  i controlli (firma, targetSdk, allineamento 16 KB), ma non sono stati avviati. Il passaggio a
  Telegram 13.4.6 tocca molte parti: se qualcosa non va, segnalalo.
- **Il microfono a sinistra**: cerchio, lucchetto e corsa accorciata vanno visti su un telefono vero.
- **Avviso iniziale e sincronizzazione dei contatti** sono scritti ma non ancora provati sul
  telefono, in particolare con Telegram ufficiale installato accanto.

Licenza GNU GPL v2 o successiva. Morsegram non e' affiliato a Telegram FZ-LLC.
