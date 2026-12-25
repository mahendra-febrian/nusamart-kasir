# NusaMart Kasir

A simple Android point-of-sale (cashier) app for NusaMart using Kotlin and XML.

## View

Open this project in Android Studio and run the `app` configuration on an Android emulator or physical device (Android 5.0 / API 21 or higher, compiled against API 31).

## Installation

1. Clone this repository:
   ```bash
   git clone https://github.com/mahendra-febrian/nusamart-kasir.git
   ```
2. Open the folder in Android Studio and let Gradle sync (`build.gradle` uses AGP 7.0.4, Kotlin 1.6.10, and Gradle 7.0.2).
3. Make sure your backend API is running and provides the following endpoints (See [Nusamart API](https://github.com/mahendra-febrian/nusamart-api)):
   - `POST /auth/login`
   - `POST /auth/logout`
   - `GET /categories`
   - `GET /products?search=&category_id=&page=&size=`
4. If your API is not served at the default emulator localhost address (`http://10.0.2.2:8000`), update `BASE_URL` in `app/src/main/java/com/github/mahendrafebrian/nusamartkasir/model/ApiClient.kt`.
5. Build from Android Studio or via Gradle:
   ```bash
   ./gradlew assembleDebug
   ```
   On Windows PowerShell/CMD, run `gradlew.bat assembleDebug`.

## Usage

- Launch the app to see the animated NusaMart splash screen (`SplashActivity`), which opens the login screen or skips straight to the catalog if a session token is already saved.
- Sign in with your cashier email and password. The session is stored in `SharedPreferences` and cleared automatically if an authenticated request returns `401`.
- Browse products in a 2-column grid with infinite scrolling, filter by category chips, and search with a 500 ms debounce.
- Tap any in-stock product card to increment the cart counter (limited by available stock). Out-of-stock items are dimmed and disabled. Prices are formatted in IDR.

This project will not be finished, so feel free to customize and extend it further (for example, adding a checkout screen or wiring up the logout UI).
