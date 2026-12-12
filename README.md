# FreeCell Solitaire (Android)

Klasyczna gra karciana **FreeCell** na system Android, inspirowana wyglądem oraz systemem progresji z **Microsoft Solitaire Collection**. Aplikacja została napisana natywnie w **Kotlin + Jetpack Compose**.

## Najważniejsze funkcje

- **Pełne zasady FreeCell**:
  - 4 wolne pola (*Free Cells*), 4 stosy końcowe (*Foundations*), 8 kolumn roboczych (*Tableau*, układ `7-7-7-7-6-6-6-6`).
  - Pełna obsługa *supermove* (przenoszenie uporządkowanych sekwencji kart w oparciu o dokładny wzór `(1 + wolnePola) * 2^(wolneKolumny)` z korektą przy przenoszeniu do pustej kolumny).
  - Przeciąganie kart palcem (*drag & drop*) wraz z podświetlaniem dozwolonych celów oraz szybkie przenoszenie jednym dotknięciem (*single-tap smart move*).
  - Automatyczne bezpieczne odkładanie kart na stosy końcowe (*safe auto-move*), podpowiedzi (*Hint*), cofanie ruchów (*Undo*), powtarzanie bieżącego rozdania (*Restart Deal*) oraz płynne auto-dokańczanie (*Auto-Complete*).
  - Wykrywanie braku produktywnych ruchów i automatyczny zapis partii w trakcie gry.
- **4 poziomy trudności z weryfikacją rozwiązywalności**:
  - **Łatwy** (`50 baz. XP`) — niskie karty bliżej dołu kolumn, układy weryfikowane przez solver jako szybko rozwiązywalne.
  - **Średni** (`100 baz. XP`) — klasyczne, zbalansowane rozdania.
  - **Trudny** (`175 baz. XP`) — głębiej ukryte niskie karty i większa liczba inwersji.
  - **Ekspert** (`300 baz. XP`) — najbardziej wymagające układy wymagające pełnego wykorzystania wolnych pól.
- **System XP, serii wygranych i poziomów**:
  - Wygrane pod rząd zwiększają mnożnik XP: `1.0x` (1 wygrana), `1.25x` (2), `1.5x` (3), `1.75x` (4), `2.0x` (5), a następnie `+0.1x` za każdą kolejną wygraną aż do maksymalnie `3.0x`.
  - Próg kolejnego poziomu rośnie liniowo: `100 + (poziom - 1) * 50` XP.
  - Rangi gracza: *Początkujący* (Brąz), *Gracz* (Srebro), *Strateg* (Złoto), *Mistrz* (Platyna), *Arcymistrz* (Diament), *Legenda* (Szmaragd).
- **Statystyki oraz interfejs PL / EN**:
  - Szczegółowe statystyki ogólne oraz per poziom trudności (rozegrane, wygrane, skuteczność, aktualna/najlepsza seria, najlepszy czas, najmniej ruchów, najwyższy wynik).
  - Pełny interfejs po polsku i po angielsku z natychmiastowym przełączaniem w Ustawieniach.
  - Adaptacyjny układ stołu dla orientacji pionowej i poziomej.

## Architektura i rozszerzalność

```text
app/src/main/java/com/solitaire/freecell/
├── domain/          # Czysty Kotlin (0 zależności od Androida) — model kart, zasady, solver, generator, XP
├── data/            # DataStore (profil, ustawienia, zapis gry) + interfejs SoundManager
└── ui/
    ├── theme/       # ThemeRegistry & SolitaireTableTheme (łatwe dodawanie nowych motywów stołu/rewersów)
    ├── i18n/        # ProvideAppLocale + appString
    ├── components/  # Karty, puste sloty, odznaki poziomów, pasek XP, ustawienia
    ├── home/        # Ekran główny z wyborem trudności i kontynuacją gry
    ├── game/        # GameViewModel, stół FreeCell z drag & drop, dialogi
    └── stats/       # Ekran statystyk
```

- **Nowe motywy stołu i rewersy**: wystarczy dodać nowy obiekt `SolitaireTableTheme` / `CardBackStyle` do `ThemeRegistry` w `ui/theme/SolitaireTheme.kt`.
- **Dźwięki**: wystarczy zaimplementować `SoundManager` (np. w oparciu o `SoundPool`) i podmienić `NoOpSoundManager` w `FreeCellApplication.kt`.

## Wymagania i budowanie

- Android SDK (`compileSdk = 36`, `minSdk = 26`)
- JDK 21 (Gradle 8.13)

Uruchomienie testów jednostkowych i zbudowanie paczki APK:

```bash
./gradlew testDebugUnitTest
./gradlew assembleDebug
```
