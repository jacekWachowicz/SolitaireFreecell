# FreeCell Solitaire (Android)

Klasyczna gra karciana **FreeCell** na system Android, zaprojektowana w nowoczesnym stylu **Material You (Material 3)** z pełnym systemem progresji XP i poziomów inspirowanym Microsoft Solitaire. Aplikacja została napisana natywnie w **Kotlin + Jetpack Compose**.

## Najważniejsze funkcje

- **Pełne zasady FreeCell**:
  - 4 wolne pola (*Free Cells*), 4 stosy końcowe (*Foundations*), 8 kolumn roboczych (*Tableau*, układ `7-7-7-7-6-6-6-6`).
  - Pełna obsługa *supermove* (przenoszenie uporządkowanych sekwencji kart w oparciu o dokładny wzór `(1 + wolnePola) * 2^(wolneKolumny)` z korektą przy przenoszeniu do pustej kolumny).
  - Płynne przeciąganie kart palcem (**drag & drop**) oraz przenoszenie dwoma dotknięciami (zaznacz → wskaż cel). Opcjonalne wspomagacze (*auto-odkładanie bezpiecznych kart*, *ruch jednym dotknięciem*, *przycisk Auto-dokończ*) są domyślnie wyłączone i można je włączyć w ustawieniach.
  - Podpowiedzi (*Hint*), cofanie ruchów (*Undo*), powtarzanie bieżącego rozdania (*Restart Deal*), wykrywanie braku ruchów oraz automatyczny zapis partii w trakcie gry.
- **Nowoczesny design Material You + Tryb Zen**:
  - Obsługa **kolorów dynamicznych Material You** (Android 12+) dopasowujących paletę do tapety telefonu oraz wybór motywu (**Systemowy / Jasny / Ciemny**).
  - **Tryb Zen** na ekranie gry — jednym przyciskiem ukrywa cały HUD (czas, wynik, ruchy, menu i dolny pasek), zostawiając wyłącznie czysty stół z kartami.
- **4 poziomy trudności z weryfikacją rozwiązywalności**:
  - **Łatwy** (`50 baz. XP`), **Średni** (`100 baz. XP`), **Trudny** (`175 baz. XP`), **Ekspert** (`300 baz. XP`) — każdy układ weryfikowany przez wbudowany solver przed rozpoczęciem partii.
- **System XP, serii wygranych i poziomów**:
  - Wygrane pod rząd zwiększają mnożnik XP: `1.0x` (1 wygrana), `1.25x` (2), `1.5x` (3), `1.75x` (4), `2.0x` (5), a następnie `+0.1x` za każdą kolejną wygraną aż do maksymalnie `3.0x`.
  - Próg kolejnego poziomu: `100 + (poziom - 1) * 50` XP oraz rangi gracza (*Początkujący* → *Legenda*).
- **Statystyki oraz interfejs PL / EN**:
  - Szczegółowe statystyki ogólne i per poziom trudności, adaptacyjny układ pionowy/poziomy oraz natychmiastowe przełączanie języka (Polski / English / Systemowy).

## Wymagania i budowanie

- Android SDK (`compileSdk = 36`, `minSdk = 26`)
- JDK 21 (Gradle 8.13)

```bash
./gradlew testDebugUnitTest
./gradlew assembleDebug
```
