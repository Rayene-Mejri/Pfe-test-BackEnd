package com.helpdesk.serviceimpl;

final class Texts {

    private Texts() {
    }

    /** Une chaîne vide venant d'un formulaire équivaut à une valeur absente. */
    static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    /** Valeur affichable dans un historique (colonnes de 1000 caractères). */
    static String forHistory(Object value) {
        if (value == null) {
            return null;
        }
        String text = value.toString();
        return text.length() <= 1000 ? text : text.substring(0, 999) + "…";
    }
}
