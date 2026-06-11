/**
 * i18next bootstrap.
 *
 * Spanish is the default language for CreatinApp. English is provided as a
 * fallback skeleton so future localization is a JSON drop-in.
 *
 * We deliberately initialize synchronously (no async backend) to avoid
 * race conditions in the very first render of routes that read translations.
 *
 * The active language is read from the settings store; this module only owns
 * the initial bootstrap.
 */
import i18n from "i18next";
import { initReactI18next } from "react-i18next";

import en from "./locales/en.json";
import es from "./locales/es.json";

export const SUPPORTED_LANGS = ["es", "en"] as const;
export type SupportedLang = (typeof SUPPORTED_LANGS)[number];
export const DEFAULT_LANG: SupportedLang = "es";

if (!i18n.isInitialized) {
  void i18n.use(initReactI18next).init({
    resources: {
      es: { translation: es },
      en: { translation: en },
    },
    lng: DEFAULT_LANG,
    fallbackLng: DEFAULT_LANG,
    interpolation: { escapeValue: false },
    compatibilityJSON: "v4",
    returnNull: false,
  });
}

/** Switch the active language at runtime. */
export function setLanguage(lang: SupportedLang): void {
  void i18n.changeLanguage(lang);
}

export default i18n;
