package com.finco.audit;

import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.MDC;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.net.InetAddress;
import java.net.UnknownHostException;

/**
 * Accès au contexte de la requête HTTP courante (requestId, IP, utilisateur),
 * utilisé par le service d'audit pour enrichir chaque événement.
 */
public final class ContexteRequete {

    public static final String CLE_MDC_REQUEST_ID = "requestId";
    public static final String ENTETE_REQUEST_ID = "X-Request-Id";

    private ContexteRequete() {
    }

    /** Identifiant de corrélation de la requête, posé par le filtre (null hors requête). */
    public static String requestId() {
        return MDC.get(CLE_MDC_REQUEST_ID);
    }

    /** Email de l'utilisateur authentifié, ou null (requête anonyme). */
    public static String emailUtilisateur() {
        Authentication authentification = SecurityContextHolder.getContext().getAuthentication();
        if (authentification == null || !authentification.isAuthenticated()) {
            return null;
        }
        String nom = authentification.getName();
        if (nom == null || "anonymousUser".equals(nom)) {
            return null;
        }
        return nom;
    }

    /** Adresse IP de la requête courante, ou null hors requête. */
    public static String adresseIp() {
        HttpServletRequest requete = requeteCourante();
        return requete == null ? null : adresseIp(requete);
    }

    public static HttpServletRequest requeteCourante() {
        RequestAttributes attributs = RequestContextHolder.getRequestAttributes();
        if (attributs instanceof ServletRequestAttributes servlet) {
            return servlet.getRequest();
        }
        return null;
    }

    /**
     * IP cliente : on ne fait confiance à « X-Forwarded-For » que si l'appel
     * direct provient d'un proxy local (loopback ou IP privée) ; sinon on prend
     * l'adresse de la socket.
     */
    public static String adresseIp(HttpServletRequest requete) {
        String distante = requete.getRemoteAddr();
        if (estProxyLocal(distante)) {
            String entete = requete.getHeader("X-Forwarded-For");
            if (entete != null && !entete.isBlank()) {
                for (String candidate : entete.split(",")) {
                    String adresse = adresseIpValide(candidate.trim());
                    if (adresse != null) {
                        return adresse;
                    }
                }
            }
        }
        return adresseIpValide(distante);
    }

    private static boolean estProxyLocal(String adresse) {
        InetAddress ip = parserAdresseIp(adresse);
        if (ip == null) {
            return false;
        }
        byte[] octets = ip.getAddress();
        boolean ipv6LocaleUnique = octets.length == 16 && (octets[0] & 0xfe) == 0xfc;
        return ip.isLoopbackAddress() || ip.isSiteLocalAddress() || ip.isLinkLocalAddress()
                || ipv6LocaleUnique;
    }

    static String adresseIpValide(String valeur) {
        InetAddress ip = parserAdresseIp(valeur);
        return ip == null ? null : valeur;
    }

    private static InetAddress parserAdresseIp(String valeur) {
        if (valeur == null || valeur.isBlank() || valeur.indexOf('%') >= 0) {
            return null;
        }

        if (valeur.indexOf(':') >= 0) {
            try {
                InetAddress ip = InetAddress.getByName(valeur);
                return ip.getAddress().length == 16 ? ip : null;
            } catch (UnknownHostException e) {
                return null;
            }
        }

        String[] octets = valeur.split("\\.", -1);
        if (octets.length != 4) {
            return null;
        }
        byte[] adresse = new byte[4];
        for (int i = 0; i < octets.length; i++) {
            if (octets[i].isEmpty() || !octets[i].chars().allMatch(ch -> ch >= '0' && ch <= '9')) {
                return null;
            }
            try {
                int nombre = Integer.parseInt(octets[i]);
                if (nombre > 255) {
                    return null;
                }
                adresse[i] = (byte) nombre;
            } catch (NumberFormatException e) {
                return null;
            }
        }
        try {
            return InetAddress.getByAddress(adresse);
        } catch (UnknownHostException e) {
            return null;
        }
    }
}
