/*
 * Morsegram — client Telegram non ufficiale.
 * Copyright (C) 2026 Iotatec. Licenza GPL-2.0-or-later, come l'upstream DrKLO/Telegram.
 */
package it.iotatec.morsegram;

import android.app.Activity;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.browser.Browser;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.LaunchActivity;

/**
 * Avviso di primo avvio: "client non ufficiale che usa le API di Telegram" (Termini API 2.2) e accettazione dei
 * Termini di servizio di Telegram (policy Play sui contenuti generati dagli utenti). Zero righe upstream: parte da
 * {@link MorsegramApp#onResume()} (LaunchActivity.onResume), quindi copre sia la schermata introduttiva sia chi
 * aggiorna da una versione precedente.
 * <p>
 * Non annullabile: "Accetto" salva {@link #VERSION} in {@link MorsegramPrefs#KEY_TERMS_ACCEPTED}, "Esci" chiude
 * l'app, "Termini" apre telegram.org/tos (il dialogo si chiude; al ritorno dal browser il resume lo ripresenta).
 * Cambiando il testo in modo sostanziale basta alzare {@link #VERSION} per richiedere di nuovo l'accettazione.
 */
public final class TermsNotice {

    /** Versione del testo accettato. */
    static final int VERSION = 1;
    static final String TOS_URL = "https://telegram.org/tos";

    private static boolean showing;

    private TermsNotice() {
    }

    public static boolean isAccepted() {
        return MorsegramPrefs.global().getInt(MorsegramPrefs.KEY_TERMS_ACCEPTED, 0) >= VERSION;
    }

    /** MorsegramApp.onResume: se l'avviso non e' stato accettato lo mostra sopra LaunchActivity (una volta sola alla volta). */
    public static void maybeShow() {
        if (showing || isAccepted()) {
            return;
        }
        showing = true;
        // posticipato: siamo dentro LaunchActivity.onResume, la finestra potrebbe non essere ancora pronta
        AndroidUtilities.runOnUIThread(() -> {
            final Activity activity = LaunchActivity.instance;
            if (activity == null || activity.isFinishing() || isAccepted()) {
                showing = false;
                return;
            }
            try {
                final AlertDialog dialog = new AlertDialog.Builder(activity)
                        .setTitle(LocaleController.getString("MorsegramTermsTitle"))
                        .setMessage(LocaleController.getString("MorsegramTermsText"))
                        .setPositiveButton(LocaleController.getString("MorsegramTermsAccept"), (d, which) -> {
                            MorsegramPrefs.global().edit().putInt(MorsegramPrefs.KEY_TERMS_ACCEPTED, VERSION).apply();
                        })
                        .setNegativeButton(LocaleController.getString("MorsegramTermsExit"), (d, which) -> activity.finishAffinity())
                        .setNeutralButton(LocaleController.getString("MorsegramTermsRead"), (d, which) -> Browser.openUrl(activity, TOS_URL))
                        .create();
                dialog.setCancelable(false);
                dialog.setCanceledOnTouchOutside(false);
                dialog.setOnDismissListener(d -> showing = false);
                dialog.show();
            } catch (Throwable e) {
                showing = false;
                FileLog.e(e);
            }
        }, 300);
    }
}
