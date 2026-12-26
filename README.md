<div align="center">

<img src="docs/skypass-icon.png" alt="Skypass app icon" width="16%" />

# Skypass
### Search a flight, choose every seat, and watch your boarding pass print

[![Kotlin](https://img.shields.io/badge/Kotlin-2.3-7F52FF?style=flat-square&logo=kotlin&logoColor=white)](https://kotlinlang.org/)
[![Android](https://img.shields.io/badge/Android-API%2026+-3DDC84?style=flat-square&logo=android&logoColor=white)](https://developer.android.com/)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack-Compose-4285F4?style=flat-square&logo=jetpackcompose&logoColor=white)](https://developer.android.com/jetpack/compose)
[![Supabase](https://img.shields.io/badge/Supabase-Auth%20%C2%B7%20Postgres%20%C2%B7%20Realtime-3FCF8E?style=flat-square&logo=supabase&logoColor=white)](https://supabase.com/)
[![Hilt](https://img.shields.io/badge/Hilt-DI-FF6F00?style=flat-square&logo=android&logoColor=white)](https://dagger.dev/hilt/)
[![Architecture](https://img.shields.io/badge/MVVM-SOLID%20%C2%B7%20multi--module-101114?style=flat-square)](#architecture)
[![Tests](https://img.shields.io/badge/Tests-JUnit%205%20%C2%B7%20Turbine-1B45E6?style=flat-square&logo=junit5&logoColor=white)](#tests)

<br />

<a href="docs/film/skypass-film.mp4"><img src="docs/film/skypass-film.webp" alt="Skypass film: a split-flap board spells the name, a phone on a taxiway shows the sliding bottom bar, a payment slides through, a boarding pass lifts off the screen, and Explore, Hotels and Car rental stand side by side" width="100%" /></a>

**[Watch the film with sound](docs/film/skypass-film.mp4)** · every screen in it is a recording of the app

</div>

---

## Overview

**Skypass** is a native Android flight-booking app, built with Kotlin and Jetpack Compose by [AhmadALSaffan](https://github.com/AhmadALSaffan). A traveller searches a real-looking global network, compares results laid out as boarding passes, fills in their passport details, picks a seat on a full aircraft map, pays, and watches the boarding pass **print out of a printer** on screen.

Everything behind it runs on **Supabase**:

- a year of departures (924,000 flights across 110 airports and 48 airlines);
- seat maps generated per aircraft;
- prices, promo codes and bookings computed on the server;
- row-level security on everything a traveller owns.

The app is split into feature and core modules, follows **MVVM** with use cases and small repository interfaces (**SOLID**), and has a light and a dark theme.

### The look

Skypass borrows from airport wayfinding: signal yellow, ink black and one cobalt blue, set in Archivo at three widths.

- **Yellow is the way forward.** It marks the one main action on a screen, the tab you're on and the seat you chose.
- **Airport codes are split flaps.** They turn over letter by letter when a route changes, the way a departure board does.
- **Dark boards open the screens you plan on.** Explore, Hotels, Car rental and Checkout start with a black panel holding the trip, with photos and cards below it.
- **Motion follows your hand.** The bottom bar's marker, the payment slider and the card wallet all move with your finger.

---

## Screenshots

Every screen below is shown in **light** and **dark**. The phone picks the theme.

### First run: an animated onboarding

Each page is a short scene played in Compose, not a video. A route draws itself and a boarding pass drops onto it. A result unfolds into a ticket, with its barcode scanning and its price counting up. Then a gate-change alert lands on a phone that's offline.

| | Find flights | Every result is a pass | In your pocket | Sign in |
|:---:|:---:|:---:|:---:|:---:|
| **Light** | <img src="docs/screens/light/onboarding-flights.jpg" width="170"> | <img src="docs/screens/light/onboarding-pass.jpg" width="170"> | <img src="docs/screens/light/onboarding-pocket.jpg" width="170"> | <img src="docs/screens/light/signin.jpg" width="170"> |
| **Dark** | <img src="docs/screens/dark/onboarding-flights.jpg" width="170"> | <img src="docs/screens/dark/onboarding-pass.jpg" width="170"> | <img src="docs/screens/dark/onboarding-pocket.jpg" width="170"> | <img src="docs/screens/dark/signin.jpg" width="170"> |

### The bottom bar follows your finger

Tap a tab as usual, or hold the bar and slide. The yellow marker moves with you, the tab's name appears above it and each tab ticks as you pass. Let go and that page opens; go back to where you started and nothing changes.

<div align="center">
<img src="docs/gifs/bottom-bar.webp" alt="Holding the bottom bar and sliding across Explore, Saved and Profile, then letting go on Explore" width="30%" />
</div>

### Search

| | Home | Your next trip | Results |
|:---:|:---:|:---:|:---:|
| **Light** | <img src="docs/screens/light/home.jpg" width="170"> | <img src="docs/screens/light/home-trip.jpg" width="170"> | <img src="docs/screens/light/results.jpg" width="170"> |
| **Dark** | <img src="docs/screens/dark/home.jpg" width="170"> | <img src="docs/screens/dark/home-trip.jpg" width="170"> | <img src="docs/screens/dark/results.jpg" width="170"> |

### Book

| | Seat map | Passenger details | Payment |
|:---:|:---:|:---:|:---:|
| **Light** | <img src="docs/screens/light/booking.jpg" width="170"> | <img src="docs/screens/light/passenger.jpg" width="170"> | <img src="docs/screens/light/payment.jpg" width="170"> |
| **Dark** | <img src="docs/screens/dark/booking.jpg" width="170"> | <img src="docs/screens/dark/passenger.jpg" width="170"> | <img src="docs/screens/dark/payment.jpg" width="170"> |

### Pay, and the boarding pass prints

Your cards sit in a wallet you can shuffle through, and paying is one slide of a plane down its runway. Then a printer slot slides in and the pass feeds out of it line by line, with a haptic tick on each step. When it's done, the pass tears free with a spring. Then you can add it to Google Wallet or share it.

<div align="center">
<img src="docs/gifs/boarding-pass-printing.webp" alt="Sliding to pay, then the boarding pass feeding out of a printer" width="30%" />
</div>

| | Printing | Your boarding pass |
|:---:|:---:|:---:|
| **Light** | <img src="docs/screens/light/printing.jpg" width="170"> | <img src="docs/screens/light/boarding-pass.jpg" width="170"> |
| **Dark** | <img src="docs/screens/dark/printing.jpg" width="170"> | <img src="docs/screens/dark/boarding-pass.jpg" width="170"> |

### Explore

"Where to next?" opens on a departure board with your airport on split flaps, then a fare deal and full-bleed photos of each place with its code and price. Tapping a destination, an airport or the deal fills Home's search card and switches to it.

<div align="center">
<img src="docs/gifs/explore.webp" alt="Explore: the board, the deal, and destination photos scrolling past" width="30%" />
</div>

| | Explore | A category | Search |
|:---:|:---:|:---:|:---:|
| **Light** | <img src="docs/screens/light/explore.jpg" width="170"> | <img src="docs/screens/light/explore-beaches.jpg" width="170"> | <img src="docs/screens/light/explore-search.jpg" width="170"> |
| **Dark** | <img src="docs/screens/dark/explore.jpg" width="170"> | <img src="docs/screens/dark/explore-beaches.jpg" width="170"> | <img src="docs/screens/dark/explore-search.jpg" width="170"> |

### Hotels

Stays in the city you're flying to, from the day you land. The board on top holds your dates and nights; below it, each stay is a tall photo with its rating, stars and price. Every city on the network has stays. Pick a room, then add the lead guest, arrival time and requests; the server prices and books it.

| | Hotels | Choose a room | Guest details | Booked |
|:---:|:---:|:---:|:---:|:---:|
| **Light** | <img src="docs/screens/light/hotels.jpg" width="170"> | <img src="docs/screens/light/hotel-rooms.jpg" width="170"> | <img src="docs/screens/light/hotel-guest.jpg" width="170"> | <img src="docs/screens/light/hotel-reserved.jpg" width="170"> |
| **Dark** | <img src="docs/screens/dark/hotels.jpg" width="170"> | <img src="docs/screens/dark/hotel-rooms.jpg" width="170"> | <img src="docs/screens/dark/hotel-guest.jpg" width="170"> | <img src="docs/screens/dark/hotel-reserved.jpg" width="170"> |

### Car rental

Pick up at the airport you land at. Swipe, and the next car drives into the parking bay while its price rolls over. Then add the driver and extras; the total follows your days, extras and where you drop it off.

<div align="center">
<img src="docs/gifs/cars.webp" alt="Car rental: switching to Premium, then swiping from a Mustang to a Camaro as the price rolls over" width="30%" />
</div>

| | Rent a car | One way | Driver & extras | Reserved |
|:---:|:---:|:---:|:---:|:---:|
| **Light** | <img src="docs/screens/light/cars.jpg" width="170"> | <img src="docs/screens/light/cars-oneway.jpg" width="170"> | <img src="docs/screens/light/car-checkout.jpg" width="170"> | <img src="docs/screens/light/cars-reserved.jpg" width="170"> |
| **Dark** | <img src="docs/screens/dark/cars.jpg" width="170"> | <img src="docs/screens/dark/cars-oneway.jpg" width="170"> | <img src="docs/screens/dark/car-checkout.jpg" width="170"> | <img src="docs/screens/dark/cars-reserved.jpg" width="170"> |

### My trips

Every flight, stay and car you've booked, kept in Supabase so it follows you to another phone. Open one for everything you entered when booking, directions, and free cancellation while it lasts.

| | My trips | A stay |
|:---:|:---:|:---:|
| **Light** | <img src="docs/screens/light/trips.jpg" width="170"> | <img src="docs/screens/light/trip-stay.jpg" width="170"> |
| **Dark** | <img src="docs/screens/dark/trips.jpg" width="170"> | <img src="docs/screens/dark/trip-stay.jpg" width="170"> |

### Profile and Saved

Your tier and travel stats, counted on the server from your own bookings, and everything you've saved: flights with today's fare, stays and places.

| | Profile | Personal information | Saved flights | Saved places |
|:---:|:---:|:---:|:---:|:---:|
| **Light** | <img src="docs/screens/light/profile.jpg" width="170"> | <img src="docs/screens/light/profile-info.jpg" width="170"> | <img src="docs/screens/light/saved.jpg" width="170"> | <img src="docs/screens/light/saved-places.jpg" width="170"> |
| **Dark** | <img src="docs/screens/dark/profile.jpg" width="170"> | <img src="docs/screens/dark/profile-info.jpg" width="170"> | <img src="docs/screens/dark/saved.jpg" width="170"> | <img src="docs/screens/dark/saved-places.jpg" width="170"> |

### Payment methods and Settings

Save Visa, Mastercard, American Express and Discover cards (only the last four digits are kept), pay with Google Pay, and tune notifications, currency, appearance and the biometric lock.

Adding a card asks one thing at a time. The card on screen fills in as you type, takes its network's colour, and turns over for the security code.

<div align="center">
<img src="docs/gifs/add-card.webp" alt="Adding a card: the number fills in, the card turns blue for Visa and flips for the security code" width="30%" />
</div>

| | Payment methods | Add a card | Settings |
|:---:|:---:|:---:|:---:|
| **Light** | <img src="docs/screens/light/payment-methods.jpg" width="170"> | <img src="docs/screens/light/add-card.jpg" width="170"> | <img src="docs/screens/light/settings.jpg" width="170"> |
| **Dark** | <img src="docs/screens/dark/payment-methods.jpg" width="170"> | <img src="docs/screens/dark/add-card.jpg" width="170"> | <img src="docs/screens/dark/settings.jpg" width="170"> |

---

## Features

- 🎬 **Animated onboarding**: three scenes driven by one timeline per page (`rememberTimeline`, `appear`, `pop`, `rise`, `typed`). A page replays when it becomes active. Previews and reduced motion jump to the final frame.
- 🔐 **Sign in**: Google through Credential Manager, exchanged for a Supabase session (ID token + nonce), or continue as a guest (anonymous sign-in).
- 👆 **A bottom bar you can hold**: press and slide, and the marker follows your finger with a name bubble and a haptic tick per tab; letting go opens that page. A tap still works as a tap.
- 🏠 **Home**:
  - Airport codes on split flaps, which turn over when you swap or change the route.
  - **From** is the airport nearest to you, if you allow location.
  - The swap button turns half a turn.
  - Pick an airport from a searchable sheet and dates from a calendar.
  - **+ Add return** opens the calendar; it never guesses a date.
  - Cabin is a dropdown.
  - Your next trip shows a live gate and status through Supabase Realtime.
  - Popular destinations from your airport, with photos.
- ✈️ **Takeoff**: the search icon turns into a plane, grows, and flies across the screen while the results slide in.
- 🎫 **Results as boarding passes**:
  - A five-day price strip.
  - Cheapest, Fastest and Earliest sorting, each a strategy class.
  - Filters for stops, airlines and departure time.
  - Airline logos, a "Best value" pill, and saving a flight.
  - Cards expand to show perks and the price for everyone travelling.
- 💺 **The whole aircraft**: the server builds the seat map from the aircraft type (3-3, 3-4-3, 2-4-2 and more), with legroom rows and seats taken. Every traveller gets a seat; you start with seats side by side, and tapping a fellow traveller's seat swaps you.
- 🛂 **Passport details**: all nine fields the airline needs: first and last name, gender, passport type, number, issue and expiry date, phone and email. They're checked as you type: an expiry before the trip, or within six months of it, is flagged.
- 💳 **Payment**:
  - Your cards and Google Pay sit in a wallet; tap one and it comes to the front.
  - Slide the plane to the end of its runway to pay.
  - Promo codes are validated on the server.
  - The price summary and the total animate as they change.
  - Paying is idempotent: a retry after a network error reuses the same booking, so nothing is charged twice.
- 🖨️ **Boarding pass**: printed on screen, then shown with a real QR code (zxing) of the PNR at full brightness. **Add to Google Wallet** carries the official mark (issuing a real pass needs a Wallet issuer account), and you can share the pass.
- 🧭 **Explore**:
  - A dark board with search, your airport on split flaps, and signs for Flights, Hotels and Car rental.
  - A fare deal with its photo and route.
  - Category chips over photo tiles, one wide and then pairs, with the airport code, city and fare on each, priced from your own airport.
  - Search covers cities, countries and airports.
  - The search and the chosen chip survive process death.
- 🏨 **Hotels**:
  - Opens on the arrival city of your next trip, from the day you land, for a week; change the city, dates and guests in one sheet.
  - All, Under $250, 5-star and Free cancel chips.
  - Tall photo cards show the rating, stars, amenities, the nightly rate and the total for your stay.
  - Hearts save a hotel, with a little bounce.
  - Standard, Deluxe and Suite rooms, offered only when they fit your party.
  - Guest details: the lead guest (prefilled from your saved passenger), arrival time, requests such as a high floor or a quiet room, and a note. Check-in and check-out times, the full price and the cancellation policy before you book.
  - Reserving is priced on the server and idempotent, like flights. The map button opens the city's hotels in your maps app.
- 🚗 **Car rental**:
  - Picks up at the arrival airport of your next trip at 14:00 on the day you land, back at 10:00 a week later.
  - Change the pick-up airport (any on the network), the dates, or return it somewhere else: the city centre or another airport in the country, for a one-way fee.
  - Compact, SUV, Electric and Premium. Swipe through a showroom where each car drives into a marked parking bay, or tap a thumbnail.
  - The total rolls over as you change car, days or drop-off, and the server's price matches it. A reserved car drives into the confirmation.
  - Driver & extras: the main driver (prefilled), their age band (under 25 adds a young driver fee), the arriving flight number (suggested from your next trip, so the desk waits if it's late), and extras priced per day: full protection, child seat, GPS, additional driver.
- 🧳 **My trips**:
  - Flights, stays and cars in tabs, upcoming first, then past and cancelled.
  - A flight opens its boarding pass. A stay or car opens every detail you entered, the price breakdown and directions.
  - Free cancellation from the app, with an "are you sure" step, until the day before check-in or 48 hours before pick-up. The server enforces the same rule.
- 👤 **Profile**:
  - Your tier (Blue, Silver at 10k miles, Gold at 25k, Platinum at 50k) with a bar to the next one, and Trips, Countries and Miles tiles that count up. Miles are the great-circle distance of the flights you've booked, worked out in Postgres.
  - Personal information: change your name and home airport (Explore and Saved price fares from it). Column privileges on `profiles` mean the app can't touch the tier or miles.
  - Passengers & travel documents: add, edit and remove travellers with the same passport form booking uses, with a warning when a passport expires within six months.
  - Badges update live: the saved count follows every heart and bookmark in the app.
  - Payment methods and a help centre with quick answers.
- 🔖 **Saved**:
  - Flights (with today's economy fare, and Departed once they've gone), stays and places, in tabs.
  - A saved flight opens booking, a stay opens hotels in its city, and a place fills Home's search.
  - Remove with Undo. Explore's destination tiles now have hearts too.
- 💳 **Payment methods**:
  - Add Visa, Mastercard, American Express and Discover cards: the brand is recognised from the first digits, the number is grouped as printed (4-6-5 for Amex) and checked with Luhn, expiry and CVC rules, and a live card fills in as you type, one question per step, and flips for the security code.
  - Only the brand, last four digits, expiry and name are stored; the full number and CVC never leave the phone. The server checks the card is yours and unexpired when you pay.
  - The official network marks and Google Pay on white tiles; make a card the default or remove it; add one right at checkout.
- ⚙️ **Settings**:
  - Push, gate & delay and price-drop alerts (asks for Android 13's notification permission), saved on your account.
  - Currency (USD, EUR, GBP, NZ$) applied to every price in the app; checkout says flights are charged in US dollars.
  - Dark mode (System, On, Off), home airport, connected accounts, sign out (guests are warned first).
  - Biometric lock with BiometricPrompt: locks the app on start and after 30 seconds away, and confirms payments.
- ✨ **Polish**:
  - Selecting a flight morphs its ticket into the booking summary (Compose shared elements across navigation), and the airline logo flies to its new place.
  - Predictive back on Android 14+; every screen holds up at 130 % font size; switches are whole-row touch targets read as one control by TalkBack.
- ⚡ **Fast start**: the splash screen only waits for the session saved on the phone, never the network; the Supabase client is built off the main thread while the activity starts. Data calls wait for a stale token's refresh on their own.
- 🌗 **Light and dark**: every screen, from the same design tokens.
- ♿ **Every state designed**: loading skeletons, empty, offline and error states with retry.

---

## Architecture

```mermaid
flowchart LR
    app[":app<br/>MainActivity · NavHost · lock"] --> features
    subgraph features[":feature:*"]
        direction TB
        f1["onboarding · auth · home · results"]
        f2["booking · payment · confirmation"]
        f3["explore · hotels · cars · trips"]
        f4["profile · saved · settings"]
    end
    features --> ui[":core:ui<br/>shared forms"]
    features --> ds[":core:designsystem"]
    features --> domain[":core:domain<br/>use cases · repository interfaces"]
    ui --> ds
    ui --> domain
    data[":core:data<br/>Supabase repositories"] --> domain
    data --> network[":core:network<br/>supabase-kt"]
    data --> datastore[":core:datastore"]
    domain --> model[":core:model"]
    ds --> model
    app --> data
```

- **MVVM, one direction.** Each screen is a `XRoute` (collects state and one-off effects, gets its ViewModel from Hilt), then a stateless `XScreen(uiState, onEvent)`, then a `XViewModel` holding a `StateFlow` of UI state, a sealed `Event` and a `Channel` of `Effect`s.
- **Single responsibility.** One use case per action: `SearchFlightsUseCase`, `CalculateBookingTotalUseCase`, `ValidatePassengerUseCase`, `PayForTripUseCase`, `GetExploreCatalogUseCase`, `ReserveHotelUseCase`, `PriceRentalUseCase` and more. ViewModels only map state.
- **Open/closed.** Sorting is a `FlightSortStrategy`. The price is a chain of `PriceRule`s (fare, promo, tax, seat fee, bags). Each hotel chip is a rule on `HotelFilter`. A new rule is a new class or entry.
- **Interface segregation.** Small repositories: `FlightSearchRepository`, `SeatMapRepository`, `PassengerRepository`, `BookingRepository`, `ExploreRepository`, `SearchIntentRepository`, `HotelRepository`, `SavedHotelsRepository`, `CarRepository`, `MyTripsRepository`, `ProfileStatsRepository`, `EditProfileRepository`, `SavedListRepository` and more. Shared screen pieces that need both the design system and the domain (the passenger form) live in `:core:ui`. There's no "god" repository.
- **Dependency inversion.** Features see interfaces from `:core:domain` only; Hilt binds the Supabase implementations in `:core:data`. Fakes in `:core:testing` replace them in tests.
- **Server as the source of truth.** Prices, seat holds, promo codes and the PNR are computed in Postgres functions. The app shows the same numbers.

### Backend (Supabase)

| | |
|---|---|
| Tables | `airports`, `airlines`, `routes`, `flights`, `flight_instances`, `cabin_layouts`, `destinations`, `deals`, `promo_codes`, `profiles`, `passengers`, `bookings`, `booking_passengers`, `booking_seats`, `saved_items`, `hotels`, `hotel_reservations`, `cars`, `rental_reservations`, `user_settings` |
| Functions | `search_flights`, `date_price_strip`, `flight_offer`, `get_seat_map`, `create_booking`, `pay_booking`, `check_promo`, `boarding_pass`, `next_trip`, `explore_destinations`, `reserve_hotel`, `reserve_car`, `my_flights`, `cancel_reservation`, `profile_stats`, `miles_between`, `saved_flights`, `saved_hotels`, `saved_destinations`, `set_default_card` |
| Security | Row-level security on every user table; catalogue tables are read-only; functions run with a fixed `search_path` |
| Realtime | `flight_instances` updates, for live gate and status changes |
| Data | 924,067 departures from 2026-11-15 to 2027-11-15, generated in SQL from a compact route list; 5 hotels in every city and 8 rental cars at every airport on the network |

---

## Tech Stack

| Layer | Technology |
|---|---|
| Language | Kotlin 2.3 |
| UI | Jetpack Compose (BOM 2026.02), Material 3, type-safe Navigation Compose |
| Motion | Timeline-driven Compose animation, `Animatable`, springs, `graphicsLayer`, split flaps and drag gestures |
| DI | Hilt + KSP |
| Backend | Supabase: Auth (Google ID token, anonymous), Postgrest, Realtime, Storage, via supabase-kt 3.6 on Ktor (OkHttp) |
| Sign-in | Credential Manager + Google ID |
| Images | Coil 3 |
| QR codes | zxing core |
| Local storage | DataStore |
| Build | Gradle convention plugins (`build-logic`), version catalog, AGP 9.5 |
| Tests | JUnit 5, Turbine, kotlinx-coroutines-test, fakes |
| CI | GitHub Actions: unit tests and a debug build on every push |
| Min / target SDK | 26 / 37 |

---

## Getting Started

### Prerequisites

- Android Studio (a recent stable release), JDK 21
- A Supabase project (the free plan is enough)
- A Google Cloud OAuth client (Web application) for Google sign-in

### 1. Clone

```bash
git clone https://github.com/AhmadALSaffan/skypass.git
cd skypass
```

### 2. Database

Apply the migrations in `supabase/migrations/`, in order, with the Supabase CLI:

```bash
supabase link --project-ref <your-project-ref>
supabase db push
```

Migration 7 generates a year of departures, so it can take a while.

### 3. Auth

In the Supabase dashboard, under **Authentication → Sign In / Providers**:

- turn on **Google** with your Web client ID and secret;
- turn on **Allow anonymous sign-ins** for "Continue as guest".

Add your debug keystore's SHA-1 to an **Android** OAuth client in the same Google Cloud project.

### 4. Keys in `local.properties` (git-ignored)

```properties
supabase.url=https://your-project.supabase.co
supabase.key=sb_publishable_...
google.webClientId=1234567890-xxxx.apps.googleusercontent.com
```

### Or: run the server on your own computer

Instead of steps 2 and 3, run Supabase locally. It needs [Docker Desktop](https://www.docker.com/products/docker-desktop/) and Node.js.

```powershell
"GOOGLE_WEB_CLIENT_ID=<your Web client ID>" | Out-File supabase\.env -Encoding ascii
.\scripts\skypass-server.ps1          # start, and connect the plugged-in phone or emulator
.\scripts\skypass-server.ps1 stop     # stop; the data is kept
.\scripts\skypass-server.ps1 public   # let phones reach it from anywhere, through Tailscale Funnel
.\scripts\skypass-server.ps1 private  # close it to the internet again
```

Then set `supabase.url=http://127.0.0.1:54321` and `supabase.key` to the publishable key that `.\scripts\skypass-server.ps1 status` shows. That address goes through adb, so the phone has to stay connected by USB or wireless debugging. To use the app on any network, or let friends test it, install [Tailscale](https://tailscale.com/), run `public`, and set `supabase.url` to the `https://` address it prints. Only the app's own endpoints are opened; the database and its admin page stay on your computer.

### 5. Build and run

```bash
./gradlew :app:installDebug
```

<a id="tests"></a>
### Tests

```bash
./gradlew testDebugUnitTest test
```

The tests cover the ViewModels (with Turbine), the use cases, the price rules, the sort strategies and passport validation, booking-form checks, extras pricing and the My trips split. The promo-code maths is checked against the server's own figure.

---

## Project Structure

```text
app/                    MainActivity, navigation host, the takeoff overlay, Coil setup
build-logic/            convention plugins (application, library, feature, compose, hilt)
core/
├── model/              plain Kotlin models (Flight, Seat, Passenger, Booking, Destination…)
├── domain/             repository interfaces and use cases (pure Kotlin)
├── data/               Supabase repositories, DTOs, Hilt bindings
├── network/            the Supabase client
├── auth/               Google sign-in with Credential Manager
├── datastore/          onboarding and preferences
├── designsystem/       theme, tokens, motion, ticket shapes, icons, components
├── ui/                 shared forms that need the domain (the passenger form)
└── testing/            fakes and test data
feature/
├── onboarding/         the three animated scenes
├── auth/               sign in
├── home/               search card, pickers, next trip, popular destinations
├── results/            boarding-pass results, price strip, filters
├── booking/            passengers and the seat map
├── payment/            methods, promo code, pay
├── confirmation/       the printer and the boarding pass
├── explore/            tiles, deal, categories, destination grid
├── hotels/             stays, filters, the stay sheet, rooms, guest details
├── cars/               the trip card, car types, cars, driver and extras
├── trips/              My trips: flights, stays and cars, details and cancelling
├── profile/            the account card, tier, stats, menu, personal info, travellers
└── saved/              saved flights, stays and places
supabase/migrations/    schema, functions, security, seed data
docs/                   the film, screenshots and clips for this README
```

---

## Contributing

Pull requests are welcome. For major changes, please open an issue first.

1. Fork the repo
2. Create your feature branch: `git checkout -b feature/your-feature`
3. Commit your changes: `git commit -m "feat: add your feature"`
4. Push the branch: `git push origin feature/your-feature`
5. Open a Pull Request

---

## Credits

- Destination photos come from [Wikimedia Commons](https://commons.wikimedia.org/), each under its own Creative Commons licence; the author and licence are on each file's page.
- Hotel photos come from [Unsplash](https://unsplash.com/), under the Unsplash License.
- Airline logos are loaded from Kiwi.com's public image CDN and belong to their airlines.
- Air New Zealand's name, wordmark and koru belong to Air New Zealand. This is a non-commercial portfolio project and isn't affiliated with or endorsed by Air New Zealand.
- [Archivo](https://github.com/Omnibus-Type/Archivo), by Omnibus-Type, is used under the SIL Open Font License 1.1.
- The film was made with Blender and EffectCraft, from recordings of the app.
- The Google Wallet mark follows Google's brand guidelines.

---

<div align="center">
  Built with ❤️ by <a href="https://github.com/AhmadALSaffan">Ahmad AlSaffan</a>
</div>
