# FreeCell Solitaire (Android)

Klasyczna gra karciana **FreeCell** na system Android, zaprojektowana w nowoczesnym stylu **Material You (Material 3)** z systemem motywów, płynnymi animacjami kart oraz progresją XP i poziomów inspirowaną Microsoft Solitaire.

## Najważniejsze funkcje

- **Pełne zasady FreeCell**:
  - 4 wolne pola (*Free Cells*), 4 stosy końcowe (*Foundations*), 8 kolumn roboczych (*Tableau*, układ `7-7-7-7-6-6-6-6`).
  - Pełna obsługa *supermove* z dokładnym wzorem `(1 + wolnePola) * 2^(wolneKolumny)` i korektą przy przenoszeniu do pustej kolumny.
  - Płynne przeciąganie kart palcem (**drag & drop**) z animowanym podniesieniem, gładkim lądowaniem i powrotem na miejsce przy nieprawidłowym ruchu.
  - Inteligentne zaznaczanie dotknięciem: pierwsze dotknięcie podświetla na niebiesko karty możliwe do przeniesienia (automatycznie przycinając sekwencję do aktualnego limitu *supermove*), drugie dotknięcie na zaznaczenie wykonuje płynny, animowany ruch w najlepsze dozwolone miejsce.
  - Opcjonalne wspomagacze (*auto-odkładanie bezpiecznych kart*, *przycisk Auto-dokończ*) są domyślnie wyłączone i można je włączyć w ustawieniach.
  - Podpowiedzi (*Hint*, koszt: `+2:00` do czasu gry), cofanie ruchów (*Undo*), powtarzanie bieżącego rozdania, wykrywanie braku ruchów oraz automatyczny zapis partii.
- **Motywy + Material You + Tryb Zen**:
  - 5 motywów kolorystycznych dopasowujących stół, karty i cały interfejs UI: **Material You** (dynamiczne kolory z tapety na Android 12+), **Klasyczny Szmaragd**, **Nocny Ocean**, **Ciepły Piasek** oraz **AMOLED Minimal**, każdy w trybie Systemowym, Jasnym i Ciemnym.
  - **Tryb Zen** na ekranie gry — ukrywa cały HUD (czas, wynik, ruchy, menu i dolny pasek), zostawiając wyłącznie czysty stół z kartami.
- **4 naturalne poziomy trudności z weryfikacją rozwiązywalności**:
  - **Łatwy** (`50 baz. XP`), **Średni** (`100 baz. XP`), **Trudny** (`175 baz. XP`), **Ekspert** (`300 baz. XP`) — losowane z naturalnych tasowań i klasyfikowane pod kątem metryk oraz głębokości przeszukiwania wbudowanego solvera.
- **System XP, serii wygranych, poziomów i celebracji**:
  - Wygrane pod rząd zwiększają mnożnik XP: `1.0x`, `1.25x`, `1.5x`, `1.75x`, `2.0x`, a następnie `+0.1x` aż do `3.0x`.
  - Animowana kaskada odbijających się kart, konfetti oraz fajerwerki po wygranej partii.
- **Statystyki oraz interfejs PL / EN**.

## Wymagania i budowanie

- Android SDK (`compileSdk = 36`, `minSdk = 26`)
- JDK 21 (Gradle 8.13)

```bash
./gradlew testDebugUnitTest
./gradlew assembleDebug
```
