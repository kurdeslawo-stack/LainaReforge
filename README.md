# LainaReforge

Plugin do recyklingu przedmiotów na Lainie. Gracz oddaje zatwierdzone przedmioty u kowala, dostaje odłamki i wydaje je w sklepie. Osobny tryb testowy udostępnia zestaw Rezonansu, walkę z Odlewnikiem i totem Dług Śmierci.

**Wersja do testów • Paper 26.3 • Java 25**  
[Pobierz pakiet testowy ZIP](https://github.com/kurdeslawo-stack/LainaReforge/releases/download/test-26.3.2/LainaReforge-26.3.zip) · [Mechaniki i sterowanie](forgepack/README.md) · [Panel wycen](INSTRUKCJA.md)

[Pokaz broni](#walka-w-minecrafcie) · [Pokaz zbroi i totemu](#egida-i-dług-śmierci)

## Walka w Minecrafcie

[![Nagranie z Minecrafta 26.3. Trzy ciosy mieczem, strzały z kuszy, wir kostura i trzy ataki specjalne](docs/walka.webp)](https://github.com/kurdeslawo-stack/LainaReforge/releases/download/test-26.3.2/Rezonans-26.3.mp4)

[**Pobierz film w MP4**](https://github.com/kurdeslawo-stack/LainaReforge/releases/download/test-26.3.2/Rezonans-26.3.mp4) · 34 s · 720p · polskie podpisy · bez dźwięku

| Od | Broń | Co zobaczysz |
| --- | --- | --- |
| 0:00 | Pożeracz Słońc | Trzeci cios, fala ognia i **Śmierć Słońca** od 0:07 |
| 0:10 | Serce Burzy | Trzy strzały, wyładowania i **Gniew Niebios** od 0:17 |
| 0:24 | Berło Osobliwości | Impuls, wir i **Koniec Rzeczywistości** od 0:29 |

Nagranie pochodzi z klienta Minecraft Java 26.3 połączonego z lokalnym serwerem Paper. Bot treningowy walczy z grupą pustynnych zombie. Na potrzeby pokazu skrypt uzupełnia energię przed każdym atakiem specjalnym. Podczas gry ładujesz ją trafieniami.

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

![Pożeracz Słońc zmienia fazę, Serce Burzy napina cięciwę, wokół Berła Osobliwości krążą dusze](docs/rezonans.gif)

*Animowany podgląd modeli i shaderów z paczki. Układ efektów w walce zależy od położenia gracza i celu.*

**Jeden pasek energii, trzy finały.** Trafiaj potwory, a przy 100% weź wybraną broń do głównej ręki, wyceluj i naciśnij **Shift + F**. Zmiana broni zachowuje energię. W trakcie ładowania możesz więc zacząć mieczem i skończyć kuszą.

| Broń | Podstawowy atak | Przy 100% energii |
| --- | --- | --- |
| **Pożeracz Słońc** | Trzeci pełny cios przyzywa widmowego rycerza. PPM rozrywa ziemię linią ognia. | **Śmierć Słońca** · Po 1,6 s olbrzym tnie za 88 w promieniu 8 bloków. |
| **Serce Burzy** | Przytrzymaj PPM, puść i kliknij ponownie. Strzały znaczą wrogów, co trzecia salwa po trafieniu wyzwala wyładowania. | **Gniew Niebios** · Sześć kusz oddaje łącznie 10 strzałów po 14 w ciągu 6 s. Traf kolejnego wroga, żeby zmienić cel. |
| **Berło Osobliwości** | PPM otwiera wir, LPM przyspiesza wybuch. Zabici wrogowie zostawiają do pięciu dusz. | **Koniec Rzeczywistości** · Portal wciąga grupę, zrzuca włócznie i po 2,4 s wybucha za 76. Bossowie pozostają na miejscu. |

Wartości podano przed redukcją obrażeń. [Zobacz też obracający się totem Dług Śmierci](docs/Dlug.webp).

### Próba broni

1. Po [uruchomieniu serwera](#pierwsze-uruchomienie) zostaw cztery wolne miejsca i wpisz `/rezonans bronie`, a potem `/rezonans proba`.
2. Traf widmo trzema pełnymi ciosami. Sprawdź, czy rycerz powtórzył cięcie, a machanie w powietrzu nie podnosi energii.
3. Przy 100% przełącz się na kuszę, wyceluj w żywy cel i wciśnij **Shift + F**. Przy kolejnych pełnych paskach powtórz próbę z mieczem i kosturem.
4. Na grupie potworów otwórz wir kosturem i strzel z wcześniej naładowanej kuszy. Komunikat **REAKCJA** potwierdza premię 12 obrażeń do implozji.

## Pierwsze uruchomienie

1. Rozpakuj ZIP. Przy wyłączonym serwerze testowym umieść `LainaReforge.jar` w katalogu `plugins`. Przed aktualizacją zachowaj poprzedni JAR i dane pluginu.
2. Uruchom serwer raz, aby utworzyć konfigurację. Zatrzymaj go, w pliku `plugins/LainaReforge/resonance.yml` ustaw `local-pilot: true` i uruchom ponownie. Do testów potrzebujesz `lainareforge.admin`.
3. W kliencie Minecraft Java 26.3 włącz `Rezonans-26.3.zip` na górze listy paczek zasobów. Jeżeli serwer już wysyła aktualny dodatek, pomiń ten krok.
4. Wpisz `/rezonans`. Na początek odbierz zestaw i załóż cztery części zbroi przez Shift + klik.

| Komenda | Co sprawdzić |
| --- | --- |
| `/reforge` i `/reforge sklep` | Recykler, saldo odłamków i oferty kowala |
| `/rezonans bronie` | Miecz, kusza i kostur. Czwarty slot na 32 strzały. Przy 100% energii użyj Shift + F z wybraną bronią w dłoni. |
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

