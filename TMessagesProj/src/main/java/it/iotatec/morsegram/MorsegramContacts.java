/*
 * Morsegram — client Telegram non ufficiale.
 * Copyright (C) 2026 Iotatec. Licenza GPL-2.0-or-later, come l'upstream DrKLO/Telegram.
 */
package it.iotatec.morsegram;

import android.content.Context;

import org.telegram.messenger.ApplicationLoader;

/**
 * Account type dell'account di sistema usato per la sincronizzazione dei contatti (ContactsController).
 * <p>
 * Upstream usa {@code org.telegram.messenger}, ma un account type appartiene a una sola app: con Telegram ufficiale
 * installato il tipo e' suo, {@code AccountManager.addAccountExplicitly} rifiuta Morsegram e la sincronizzazione
 * fallisce in silenzio. Il tipo e' quindi l'applicationId (diverso per release, {@code .beta}, {@code .web}): lo
 * stesso valore arriva agli XML dell'authenticator e del sync adapter come {@code @string/morsegram_account_type},
 * generato da Gradle per ogni variante (TMessagesProj_App/build.gradle). Le due fonti devono coincidere, altrimenti
 * il sistema rifiuta l'account.
 * <p>
 * Aggiornando da una versione con il tipo upstream, Android rimuove l'account del vecchio tipo (il suo
 * authenticator non esiste piu') insieme ai contatti grezzi; ContactsController ne crea uno nuovo al controllo
 * successivo e risincronizza.
 */
public final class MorsegramContacts {

    private static final String FALLBACK = "it.morsegram.app";

    private MorsegramContacts() {
    }

    public static String accountType() {
        final Context ctx = ApplicationLoader.applicationContext;
        return ctx != null ? ctx.getPackageName() : FALLBACK;
    }
}
