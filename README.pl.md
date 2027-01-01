# Nesland

[English](README.md) · **Polski**

Wyspa na Androidzie, którą dopasujesz do siebie. Zobacz powiadomienia, muzykę, stan telefonu i własne elementy przy przednim aparacie, bez opuszczania używanej aplikacji.

[Pobierz](https://github.com/Nes0x/Nesland/releases) · [Historia zmian](CHANGELOG.md)

Wybierz jeden z pięciu stylów animacji wyspy, w tym Płynną z pięcioma wariantami, w sekcji Wyspa → Wygląd → Animacje. Na tym samym ekranie ustaw osobne animacje rozwijania, zwijania, pojawiania i znikania. Źródła możesz konfigurować także wtedy, gdy są wyłączone na wyspie. Źródła wyłączonych narzędzi pojawią się dopiero po ich włączeniu. Podświetlanie zmian po aktualizacji możesz wyłączyć w sekcji Ustawienia → Aktualizacje.

Dotknij wartości położenia lub wymiaru, aby wpisać ją dokładnie, albo przytrzymaj przycisk zmiany wartości. W sekcji Wyspa → Źródła → Bateria lub Urządzenia wybierz, kiedy ikona baterii ma być widoczna i kiedy pojawiają się alerty.

W sekcji **Wyspa → Źródła → Śledzenie powiadomień** możesz nauczyć wyspę brakującego źródła lub śledzić własne powiadomienia. Kreator reguł pozwala dopasować tekst, obejrzeć podgląd i wydzielić fragment wyrażeniem regularnym. We własnych regułach możesz też wybrać ikonę i otwieranie powiadomienia po dotknięciu.

W [**Wyspa → Plac zabaw**](docs/ISLAND_FORK.md#in-place-island-playground-mode) przetestujesz ustawienia na przykładowych aktywnościach. Zapisz wszystkie lub wybrane zmiany przed opuszczeniem zakładki Wyspa lub przejściem do innej aplikacji. Pozostałe zmiany zostaną odrzucone.

W sekcjach Położenie i rozmiar, Wygląd, Podsumowanie dnia, Widoczność, Czas wyświetlania, Dotyk i gesty oraz Wibracje ustawienia znajdziesz w osobnych ekranach i panelach. Podgląd i główne przełączniki pozostają na głównym ekranie, jeśli są dostępne.

## Zrzuty ekranu

<p align="center">
<a href="screenshots/island-compact.png"><img src="screenshots/island-compact.png" width="420" alt="Zwinięta wyspa z zegarem i baterią"></a>
</p>

<p align="center">
<a href="screenshots/pl-island-overview.png"><img src="screenshots/pl-island-overview.png" width="340" alt="Rozwinięte podsumowanie dnia"></a>
<a href="screenshots/pl-island-popup.png"><img src="screenshots/pl-island-popup.png" width="340" alt="Własny popup transmisji"></a>
</p>

<p align="center">
<a href="screenshots/pl-island.png"><img src="screenshots/pl-island.png" width="220" alt="Ustawienia wyspy"></a>
<a href="screenshots/pl-integrations.png"><img src="screenshots/pl-integrations.png" width="220" alt="Integracje"></a>
<a href="screenshots/pl-settings.png"><img src="screenshots/pl-settings.png" width="220" alt="Ustawienia aplikacji"></a>
</p>

<details>
<summary>Ekrany Kreatora</summary>

<p align="center">
<a href="screenshots/pl-builder-content.png"><img src="screenshots/pl-builder-content.png" width="220" alt="Kreator - Treść"></a>
<a href="screenshots/pl-builder-options.png"><img src="screenshots/pl-builder-options.png" width="220" alt="Kreator - Opcje"></a>
<a href="screenshots/pl-builder-export.png"><img src="screenshots/pl-builder-export.png" width="220" alt="Kreator - Eksport"></a>
</p>

</details>

## Co możesz zrobić?

- Czytaj powiadomienia, odpowiadaj na nie i grupuj je bezpośrednio na wyspie.
- W sekcji **Wyspa → Błędy i ostrzeżenia** sprawdź problemy i ich rozwiązania, diagnostykę, raporty awarii i zgłaszanie błędów. Tam też możesz zapomnieć niedostępne połączenie z dodatkiem.
- W sekcji Wyspa → Źródła użyj zębatki obok NFC, aby wybrać otwieranie ustawień lub wyłączanie NFC po uzyskaniu dostępu. Przy Google Sports wybierz drużyny, informacje o meczu i czas wyświetlania wyników końcowych. Osobna ikona oznacza aplikacje dostępne tylko w innym profilu.
- Gdy wyspa zacznie się zwijać, możesz przejąć kontrolę nad animacją, przeciągając ją palcem.
- Przesuń palcem w górę, aby zamknąć panel podręczny. Jeśli zmienisz zdanie, cofnij palec bez odrywania go od ekranu.
- Dostosuj, co się wyświetla, kiedy i jak wygląda.
- Wyświetlaj podsumowanie dnia, sterowanie muzyką, minutniki i informacje o telefonie. Cyfry zegara i minutników zmieniają się płynnie.
- Steruj minutnikiem przyciskami z powiadomienia zegara i śledź postęp pobierania lub instalacji, jeśli aplikacja udostępnia go w powiadomieniu.
- Twórz własne elementy bez pisania kodu. Wybierz rozmiar obrazów osobno w widoku rozwiniętym i kartach podsumowania, a następnie przetestuj je w podglądzie niezależnym od odtwarzanej muzyki.
- Steruj wyspą i ustawieniami przez Taskera, MacroDroid, Automate lub [zewnętrzne API](docs/EXTERNAL_CONTROL.md).
- Wybierz jednostkę temperatury: systemową, Celsjusza lub Fahrenheita.
- W ustawieniach źródła zegara wybierz aplikację otwieraną przez godzinę na wyspie i podsumowaniu.
- Wybierz jeden z 41 języków. W trybie tłumaczenia przytrzymaj element, aby zmienić jego nazwę na telefonie. Zmiany możesz zgłosić w [jednym PR](https://github.com/Nes0x/nesland-island-kit/tree/main/translations/contributions).
- Przenieś zgodne ustawienia z Essentials.
- Jeśli Android pomija alarm, wybierz **Wyspa → Błędy i ostrzeżenia → Sprawdź najbliższy alarm**. Po uzyskaniu dostępu przez Shizuku lub Porter Nesland może odczytać potwierdzone alarmy z Twojego profilu.
- Na zgodnych telefonach odczytuj stan latarki przez Shizuku, gdy zwykła obserwacja aparatu jest niedostępna. Wybierz akcję dotknięcia, w tym bezpieczne wyłączenie latarki, osobno potwierdzaną eksperymentalną próbę przez Shizuku lub otwarcie szybkich ustawień.
- Korzystaj z alarmów dojazdu i kompasu także na telefonach bez usług Google Play.

- Wybierz kolory ikon z zawartości, tapety i palety motywu lub własny kolor. Dopasowanie ikon aplikacji jest opcjonalne.

## Jak zacząć?

1. Zainstaluj Nesland na Androidzie 8 lub nowszym.
2. Przejdź samouczek lub wczytaj ustawienia z Essentials.
3. Poznaj możliwości na ekranie „Witamy w Nesland”, a następnie włącz wyspę, nadaj potrzebne uprawnienia i dostosuj ją do siebie.

Zewnętrzne dodatki muszą obsługiwać Nesland. Samo wykrycie aplikacji nie potwierdza zgodności.

Niektóre dodatkowe funkcje wymagają uprawnień lub Shizuku. Tryb zgodności może wstrzymać Nesland w wybranych aplikacjach, ale nie gwarantuje dostępu do nich.

## Migracja z Tasker Island Integration

Korzystasz już z Tasker Island Integration? Wyeksportuj istniejący profil, zadanie lub projekt Taskera jako XML. W Nesland przejdź do **Ustawienia → Kopia zapasowa → Wczytaj konfigurację → Z Tasker Island Integration**, wybierz eksport i sprawdź przekonwertowaną kopię przed wczytaniem jej w Taskerze. Obsługiwane akcje wyspy i profile zostaną dostosowane, a nieobsługiwane bloki pozostaną bez zmian.

<details>
<summary>Gdzie znaleźć migrację</summary>

<p align="center"><a href="https://github.com/Nes0x/TaskerIslandIntegration/blob/417ad72828843ad9a71d647edc6114a0f609e36d/screenshots/pl-tasker-migration.png"><img src="https://raw.githubusercontent.com/Nes0x/TaskerIslandIntegration/417ad72828843ad9a71d647edc6114a0f609e36d/screenshots/pl-tasker-migration.png" width="420" alt="Menu Wczytaj konfigurację w Nesland z importem Tasker Island Integration"></a></p>

</details>

## Więcej informacji

- [Dokumentacja (EN)](docs/README.md)
- [Prywatność i uprawnienia (EN)](docs/PRIVACY.md)
- [Kompilacja ze źródeł (EN)](docs/RELEASING.md) i [licencje](THIRD_PARTY_NOTICES.md)
- [Zgłoś błąd](https://github.com/Nes0x/Nesland/issues)

Nesland jest niezależnym projektem opartym na [Essentials v23.2 autorstwa Sameery Sandakeluma](https://github.com/sameerasw/essentials/tree/v23.2) oraz jego [współtwórców](https://github.com/sameerasw/essentials/graphs/contributors). Nie jest powiązany z zespołem Essentials; błędy Nesland zgłaszaj w tym repozytorium. Nesland korzysta ze wspólnej biblioteki [Island Kit](https://github.com/Nes0x/nesland-island-kit). Jeśli używasz oryginalnego Essentials, do automatyzacji służy osobna aplikacja [Tasker Island Integration](https://github.com/Nes0x/TaskerIslandIntegration).
