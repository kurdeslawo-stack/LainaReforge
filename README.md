# LainaReforge

U kowala na Lainie wymieniasz zatwierdzone przedmioty na odłamki. W trybie testowym rozwijasz broń Rezonansu, łączysz siły z drugim graczem i walczysz z Odlewnikiem.

**Wersja do testów • Paper 26.3 • Java 25**

[Próby kowala](#próby-kowala) · [Walka](#walka-w-minecrafcie) · [Arsenał](#arsenał-rezonansu) · [Egida i totem](#egida-i-dług-śmierci) · [Instalacja](#pierwsze-uruchomienie) · [Sterowanie](forgepack/README.md) · [Wyceny](INSTRUKCJA.md)

## Pieczęcie Rezonansu

[**Obejrzyj cały pokaz w MP4**](https://github.com/kurdeslawo-stack/LainaReforge/raw/main/docs/rezonans-pokaz.mp4) · 32,5 s · 720 × 900 · 30 kl./s · bez dźwięku

![Trzy bronie Rezonansu, Krwawy Pakt, Niestabilność, Łuk słoneczny, Ognisty wir, Pole burzowe i muzeum](docs/pieczecie.gif)

Oba GIF-y i film to animacje 3D modeli z paczki. Scenografia kuźni i układ eksponatów powstały na potrzeby pokazu. [Nagrania z gry](#walka-w-minecrafcie) pochodzą z wcześniejszych wersji.

| Od | Co możesz zrobić w grze |
| --- | --- |
| 0:03 | **Klątwy** • Na broni V lub VI wybierz mocniejszy finał za dwa serca albo wcześniejszy finał z dłuższą przerwą w ładowaniu. |
| 0:10 | **Duety** • Trafcie tego samego przeciwnika w ciągu 2 s technikami dwóch różnych broni. Oboje dostaniecie premię zależną od pary. |
| 0:19 | **Muzeum** • Wpisz `/rezonans muzeum` i kliknij lunetę. Sprawdzisz kolekcję bez oddawania przedmiotów. |
| 0:22 | **Próby kowala** • Zobacz, czym różnią się zadania miecza, kuszy i kostura. |

[Instrukcja i warunki duetów](docs/Pieczecie.md) · [Nakładka z pięcioma modelami](forgepack/Pieczecie-26.3.zip)

## Próby kowala

Na poziomie V kliknij zegar w kuźni. Masz 180 sekund na trzy etapy. Gdy czas minie, kliknij zegar ponownie. Broń zachowa zaliczone etapy. Animacja pokazuje zmianę modelu przy pełnej energii, a podpisy opisują drugi etap każdej próby.

![Pożeracz Słońc, Serce Burzy i Berło Osobliwości przed naładowaniem i po nim. Próby ostrza, celności i grawitacji](docs/proby-kowala.gif)

[Wszystkie etapy, koszty i nagrody mistrzostwa](docs/Misje-broni.md)

## Walka w Minecrafcie

**Łowca VI · mistrzostwo 100.** W filmie widać, jak każda broń zmienia wygląd przy pełnej energii. Własną próbę zacznij od `/rezonans mistrzowie`. Weź broń do ręki, wpisz `/rezonans energia`, wyceluj i użyj **Shift + F**.

[![Walka w Minecraft Java 26.3. Pionowe cięcie, salwa kierowana celownikiem i ruchomy wir](docs/walka.webp)](https://github.com/kurdeslawo-stack/LainaReforge/releases/download/test-26.3.4/Rezonans-26.3.mp4)

[**Pobierz film w MP4**](https://github.com/kurdeslawo-stack/LainaReforge/releases/download/test-26.3.4/Rezonans-26.3.mp4) · 34 s · 720p · polskie podpisy · bez dźwięku

| Od | Broń | Co zobaczysz |
| --- | --- | --- |
| 0:00 | Pożeracz Słońc | **Shift + PPM** przebija trzy cele. Ostrze odsłania rdzeń przed Śmiercią Słońca. |
| 0:10 | Serce Burzy | Po trzech trafieniach kusza ładuje kolejny bełt. Podczas Gniewu Niebios celownik przenosi salwę między celami. |
| 0:24 | Berło Osobliwości | Kucanie pozwala przesuwać wir. Przed finałem rośnie kryształ, a podczas implozji unoszą się odłamki skał. |

Nagranie z klienta Minecraft Java 26.3 i osobnego serwera Paper. Skrypt steruje botem, ustawia cele i uzupełnia energię przed finałami. Ujęcie pionowej fali jest dwukrotnie zwolnione. W zwykłej walce energię zdobywasz trafieniami. [Balans, limity i wyniki testów](docs/Misje-broni.md#balans-broni).

## Egida i Dług Śmierci

[![Minecraft Java 26.3. Mob przełamuje osłonę Egidy, aktywuje totem i ginie w kontrataku gracza](docs/egida-totem.webp)](https://github.com/kurdeslawo-stack/LainaReforge/releases/download/test-26.3.2/Egida-i-Totem-26.3.mp4)

[**Pobierz pokaz zbroi i totemu w MP4**](https://github.com/kurdeslawo-stack/LainaReforge/releases/download/test-26.3.2/Egida-i-Totem-26.3.mp4) · 27 s · polskie podpisy · bez dźwięku

| Od | Co obserwować |
| --- | --- |
| 0:00 | Skrzydła rozbłyskują przy trafieniu. Pełny zestaw daje 10 HP osłony, która pochłania 60% obrażeń pozostałych po redukcji pancerza. |
| 0:07 | Osłona pęka i uderza napastnika. Podczas odnowienia kolejne ciosy zabierają zdrowie. |
| 0:11 | Śmiertelny cios zużywa totem. Gracz ma jedno serce i 10 sekund na zabicie potwora lub zadanie bossom łącznie 100 obrażeń. |
| 0:18 | Zabicie moba przywraca pełne zdrowie. Kolejny przeciwnik trafia podczas pięciu sekund ochrony PvE i ponownie po jej wygaśnięciu. |

**Błąd wskazania przy 0:20.** Pasek Egidy pokazuje −0,76 HP, chociaż ochrona totemu zatrzymuje cios. W logu serwera zdrowie pozostaje na poziomie 20 HP. Dopiero po wygaśnięciu ochrony spada do 16,4 HP.

Na lokalnym serwerze Paper skrypt steruje momentem i siłą ciosów pustynnego zombie. Na potrzeby ujęcia gracz ma zwiększoną odporność na odrzut. Osłonę, kontrę, odliczanie i leczenie obsługuje plugin z wydania `test-26.3.2`.

## Arsenał Rezonansu

![Modele Łowcy VI przy mistrzostwie 100 i pełnej energii](docs/mistrzowie.png)

*Render z paczki. Od lewej dwa warianty ostrza, berło, pusta kusza i kusza z bełtem. Przy 100% energii ostrze się rozdziela, rdzeń berła rośnie, a między ramionami kuszy pojawia się wyładowanie.*

<details open>
<summary><b>Tekstury ekwipunku 16 × 16</b> · poziomy i ewolucje</summary>

Wiersze od góry pokazują poziom I, poziom V, Łowcę VI, Żniwiarza VI oraz Łowcę przy mistrzostwie 100 i pełnej energii. W kolumnach są oba warianty ostrza, berło i trzy stany kuszy. To zestawienie plików paczki, również wariantów niewykorzystywanych na danym poziomie.

![Porównanie ikon miecza, berła i kuszy bez amunicji, z bełtem i z rakietą](docs/tekstury.png)

</details>

### Szlaki mistrzostwa

**Każda broń ma własną próbę.** Miecz przebija grupy, kusza wymaga rykoszetu, a kostur pozwala odesłać przechwycony pocisk. Zakup kosztuje 384 odłamki, razem z awansami do VI wydasz 1280. Poziom VI daje wybór specjalizacji i jedną darmową zmianę przed mistrzostwem 10.

Na VI odblokujesz trzy dzienne wyzwania warte łącznie 50 dodatkowych PD. Co 10 PD rośnie mistrzostwo, aż do poziomu 100. Wśród 14 nagród są własna nazwa od 50 i model mistrza na 100. Żadna nie zwiększa obrażeń. [Misje, ceny, historia broni i procedura pomiaru](docs/Misje-broni.md)

**Od poziomu V masz jeden pasek energii i trzy finały.** Trafiaj potwory, a przy 100% weź wybraną broń do głównej ręki, wyceluj i naciśnij **Shift + F**. Zmiana broni zachowuje energię. W trakcie ładowania możesz więc zacząć mieczem i skończyć kuszą.

| Broń | Podstawowy atak | Przy 100% energii |
| --- | --- | --- |
| **Pożeracz Słońc** | Od IV poziomu trzeci pełny cios wywołuje dodatkowe cięcie. Od III poziomu PPM wysyła ostrze ognia, a Shift + PPM przebija do czterech celów. Trafienie podpala na 3 s, a fala wokół celu na 2 s. | **Śmierć Słońca** · Po 1,6 s cięcie zadaje 56 obrażeń w promieniu 8 bloków. |
| **Serce Burzy** | Przytrzymaj PPM, puść i kliknij ponownie. Od II poziomu trzeci bełt wywołuje burzę, jeśli trafi. Od III bełt może raz odbić się od ściany. Trzy celne salwy ładują zwykłą strzałę. | **Gniew Niebios** · Salwa oddaje do 10 strzałów po 8 obrażeń w ciągu 6 s. Prowadź celownik na kolejnego wroga, żeby zmienić cel. |
| **Berło Osobliwości** | PPM otwiera wir, LPM przyspiesza wybuch. Od III kucnij, by prowadzić wir. Shift + LPM uwalnia przechwyconą energię. Zabici wrogowie zostawiają do pięciu dusz. | **Koniec Rzeczywistości** · Wir przyciąga grupę, uderza pulsami i po 2,4 s wybucha za 40. Bossowie pozostają na miejscu. |

Wartości podano przed redukcją obrażeń. [Zobacz też obracający się totem Dług Śmierci](docs/Dlug.webp).

### Próba broni

1. Po [uruchomieniu serwera](#pierwsze-uruchomienie) zostaw cztery wolne miejsca i wpisz `/rezonans pokazowe`, a potem `/rezonans proba`.
2. Traf widmo trzema pełnymi ciosami. Sprawdź, czy po trzecim trafieniu pojawia się dodatkowe cięcie, a machanie w powietrzu nie podnosi energii.
3. Przy 100% przełącz się na kuszę, wyceluj w żywy cel i wciśnij **Shift + F**. Przy kolejnych pełnych paskach powtórz próbę z mieczem i kosturem.
4. Na grupie potworów otwórz wir kosturem i strzel z wcześniej naładowanej kuszy. Komunikat **REAKCJA** potwierdza premię 8 obrażeń do implozji.

## Pierwsze uruchomienie

**Do nowych prób, klątw, duetów i muzeum potrzebujesz [aktualnej kompilacji](#budowanie).** [Starszy pakiet testowy ZIP](https://github.com/kurdeslawo-stack/LainaReforge/releases/download/test-26.3.4/LainaReforge-26.3.zip) zawiera wersję `test-26.3.4` z nagrania walki.

1. Wyłącz serwer testowy, zachowaj poprzedni JAR i dane pluginu. W katalogu `plugins` umieść tylko jedną wersję LainaReforge.
2. Uruchom serwer raz, aby utworzyć konfigurację. Zatrzymaj go, w pliku `plugins/LainaReforge/resonance.yml` ustaw `local-pilot: true` i uruchom ponownie. Do testów potrzebujesz `lainareforge.admin`.
3. W kliencie Minecraft Java 26.3 włącz aktualny `Rezonans-26.3.zip` na górze listy paczek zasobów. Przy starszej paczce umieść nad nią [nakładkę pieczęci](forgepack/Pieczecie-26.3.zip). Jeżeli serwer już wysyła aktualny dodatek, pomiń ten krok.
4. Wpisz `/rezonans`. Na początek odbierz zestaw i załóż cztery części zbroi przez Shift + klik.

| Komenda | Co sprawdzić |
| --- | --- |
| `/reforge` i `/reforge sklep` | Recykler, saldo odłamków i oferty kowala |
| `/rezonans bronie` | Trzy bronie I poziomu. [Misje i ulepszenia](docs/Misje-broni.md) |
| `/rezonans klatwy` | Wybór lub usunięcie klątwy PvE na broni V+ |
| `/rezonans duet` | Trzy kombinacje dla dwóch graczy |
| `/rezonans muzeum [tekst]` | Wyszukiwanie, skan ekwipunku i pieczęcie recyklera |
| `/rezonans mistrzowie` | Sześć broni VI o mistrzostwie 100. Zostaw miejsce na broń i strzały. |
| `/rezonans energia` | Dodaj 100 energii broni V lub VI poza blokadą po finale. |
| `/rezonans mistrzostwo` | Postęp trzymanej broni, próba kowala i runy |
| `/rezonans nazwa <tekst>` | Własna nazwa od mistrzostwa 50 |
| `/rezonans historia` i `/rezonans wyzwania` | Historia egzemplarza i trzy karty dzienne w kuźni |
| `/rezonans pomiar start` i `/rezonans pomiar stop` | Lokalny pomiar rozwoju wybranego egzemplarza |
| `/rezonans pokazowe` | Trzy bronie V poziomu. Przy 100% energii użyj Shift + F. |
| `/rezonans set` | 13 przedmiotów i przy wolnym miejscu 32 strzały. Przytrzymaj PPM, aby naciągnąć kuszę, a następnie kliknij PPM, aby wystrzelić |
| `/rezonans proba` | Widmo do testów broni. Machanie w powietrzu nie powinno ładować miecza |
| `/rezonans arena` i `/rezonans start` | Pola A, B i C, uniki przed młotem oraz walka z Odlewnikiem |
| `/rezonans wyjdz` | Powrót z areny |
| `/rezonans totem` | Jedna sztuka Długu Śmierci. W testowym sklepie kosztuje 512 odłamków |
| `/rezonans efekty` | Przełączanie dodatkowych animacji |

**Uwaga na totem.** Trzymaj go w drugiej ręce. Po śmiertelnym ciosie PvE masz 10 sekund na zabicie potwora lub zadanie bossom łącznie 100 obrażeń. Poza Odlewnią przegrana oznacza śmierć postaci. Do pierwszej próby zabierz tylko testowe wyposażenie.

## Wyceny

Otwórz lokalnie [panel wycen](generated/recycling-review-panel/index.html) po pobraniu repozytorium lub plik `Panel-wycen.html` z pakietu. Eksportuj decyzje do `recycling-decisions.yml`. Przed wgraniem zatwierdzonych wartości przejdź przez [walidację i kompilację decyzji](INSTRUKCJA.md). Przy wpisywaniu osoby oceniającej używaj neutralnego identyfikatora roli.

Dołączony rejestr zatwierdzonych wycen jest pusty. Nieznane przedmioty są blokowane. Pakiet nie zawiera danych graczy, świata ani bazy wycen działającego serwera.

## Budowanie

W katalogu projektu przy zainstalowanym JDK 25 i Mavenie uruchom `mvn -B clean package`. JAR powstaje w `target/`. Do zbudowania dodatku zasobów na Windows potrzebujesz lokalnej instalacji klienta 26.3 w standardowym katalogu oraz Pythona z Pillow. Uruchom `python forgepack/build.py`. Wynik znajdziesz w `target/rezonans/`.

Kod integracji z Hollow Kingiem wymaga osobnego pluginu bossa. Odlewnik działa w ramach LainaReforge. Matryce zaklęć służą do lokalnych prób. Konfiguracja deweloperska i balans wyposażenia wymagają osobnej weryfikacji przed wdrożeniem na serwer publiczny.

