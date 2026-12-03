# Morsegram 0.1.17

**Il microfono passa a sinistra con l'invio, i contatti si sincronizzano anche accanto a Telegram
ufficiale, e al primo avvio l'app dice chiaramente cos'e'.**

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

Aggiornando, il vecchio account sparisce e ne viene creato uno nuovo: i contatti si risincronizzano
da soli.

## Al primo avvio, un avviso

Morsegram si presenta per quello che e': un client **non ufficiale** che usa le API di Telegram, non
realizzato ne' approvato da Telegram. Per proseguire si accettano i Termini di servizio di Telegram,
che restano quelli che valgono per il tuo account. Compare una volta sola, anche a chi aggiorna.

## Dietro le quinte

Il repository ha ora una CI: controlli rapidi a ogni modifica e una build di rilascio che parte solo
da un tag di versione e verifica ogni file prima di pubblicarlo.

## Cosa non e' stato provato

- **Il microfono a sinistra non l'ha ancora guardato nessuno sullo schermo**: compila e l'app parte,
  ma cerchio, lucchetto e corsa accorciata vanno visti su un telefono vero.
- **Avviso iniziale e sincronizzazione dei contatti** sono scritti ma non ancora provati sul
  telefono, in particolare con Telegram ufficiale installato accanto.

Licenza GNU GPL v2 o successiva. Morsegram non e' affiliato a Telegram FZ-LLC.
