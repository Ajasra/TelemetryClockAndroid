# TelemetryClock

Minimal, free, ad-free monochrome **Clock + Dual Timezone + Weather** Android app and home-screen widget — companion to **PhoneStats** (so PhoneStats stays 100% offline with zero `INTERNET` permission).

- **Widget (`4×2` resizable):** Large local clock (`TextClock`, 0% battery), smaller secondary clock (**Edmonton / `America/Edmonton`** by default, editable to any IANA timezone), and current weather.
- **Weather source:** [Open-Meteo](https://open-meteo.com/) — free, no API key, global (works in Canada and without VPN), blends Environment Canada / ECMWF / NOAA / DWD.
- **Auto location:** Uses low-battery `ACCESS_COARSE_LOCATION` (network/cell) with manual city search fallback.
- **App tabs:** `WEATHER` (current + 24h hourly curve + 7-day forecast) and `SETTINGS` (auto-location, city search, 2nd clock timezone, °C/°F).
