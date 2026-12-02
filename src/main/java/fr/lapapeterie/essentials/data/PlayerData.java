package fr.lapapeterie.essentials.data;

import java.util.*;

/** Données persistantes d'un joueur : &lt;monde&gt;/lapapeterie_essentials/joueurs/&lt;uuid&gt;.json */
public class PlayerData {
    public String nom = "";
    public long premiereConnexion;
    public long derniereConnexion;
    public long derniereDeconnexion;
    public String derniereIp = "";

    public Map<String, Loc> homes = new LinkedHashMap<>();
    public Loc dernierePosition;

    public String surnom;
    public List<Mail> mails = new ArrayList<>();
    public Set<String> ignores = new HashSet<>();

    public boolean muet;
    public long finMute;          // 0 = permanent
    public String raisonMute = "";

    public String prison;          // null = libre
    public long finPrison;         // 0 = permanent

    public boolean gele;
    public boolean god;
    public boolean socialspy;
    public boolean tpBloque;       // /tptoggle

    public static class Mail {
        public String de;
        public long date;
        public String message;
        public boolean lu;

        public Mail() {}

        public Mail(String de, String message) {
            this.de = de;
            this.message = message;
            this.date = System.currentTimeMillis();
        }
    }

    void fix() {
        if (homes == null) homes = new LinkedHashMap<>();
        if (mails == null) mails = new ArrayList<>();
        if (ignores == null) ignores = new HashSet<>();
        if (raisonMute == null) raisonMute = "";
        if (nom == null) nom = "";
        if (derniereIp == null) derniereIp = "";
    }

    /** Muet ? (lève automatiquement un mute expiré). */
    public boolean isMuted() {
        if (muet && finMute > 0 && System.currentTimeMillis() >= finMute) {
            muet = false;
            finMute = 0;
            raisonMute = "";
        }
        return muet;
    }

    public boolean isJailed() {
        return prison != null;
    }

    public long unreadMails() {
        return mails.stream().filter(m -> !m.lu).count();
    }
}
