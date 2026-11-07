<p align="center">
  <img src="https://i.imgur.com/6LCMpug.png" alt="BK-Rynek" width="220">
</p>

<h1 align="center">BK-Rynek</h1>

<p align="center">
  <a href="https://bkubiak.dev/mods">Website</a> ·
  <a href="https://dc.bkubiak.dev">Discord</a> ·
  <a href="https://donate.bkubiak.dev">Support</a>
</p>

A standalone Fabric market automation mod for Minecraft. Browse configured items, manage buy and sell rules, and track market activity from one panel.

## Features

- Automatic market scanning, purchasing and listing items for sale.
- Price limits and filters for names, lore, enchantments, potion effects and custom item data.
- Standard, Anarchia, Rapy and Minestar market modes.
- Quick Add from an inventory slot or held item, with an item preview and buy/sell prices.
- Local profiles and JSON import/export.
- Transaction history, wallet display, HUD and configurable item highlighting.
- Configurable keybindings, reconnect handling, lobby automation and Discord webhook notifications.

## Requirements

Java **21**, Fabric Loader and Fabric API matching your Minecraft version.

Supported Minecraft versions: **1.21.1, 1.21.3, 1.21.4, 1.21.5, 1.21.6, 1.21.8 and 1.21.10**. Each version requires its own JAR.

## Getting started

Install the matching mod JAR and Fabric API in your Minecraft `mods` folder. Open the panel with `/bkr gui`, then configure your market profile and keybindings. Ctrl+A over an inventory slot opens Quick Add with the default binding.

Settings are stored in `config/BK-Mods/BK-Rynek`. Profile files are under `auto_market_configs`. Keep local configuration, login credentials, webhook URLs and `cloud-ownership-private.json` out of Git.

## Build

The root project targets Minecraft 1.21.4. Other versions are in `ports/<version>`.

```powershell
# Minecraft 1.21.4
.\gradlew.bat build -x test

# A different Minecraft version
.\gradlew.bat -p ports/1.21.10 build -x test
```

On Linux or macOS, use `./gradlew` instead of `.\gradlew.bat`. Built JARs are placed in the selected project's `build/libs` directory. Use the regular JAR in Minecraft, not the `-sources.jar`.

To build and collect all versions on Windows:

```powershell
.\tools\build-all.ps1
```

The commands above skip automated tests. Run `./gradlew test` in the desired project to run them separately.

## Online services

Cloud sharing and the online counter are disabled in this source release. No production API endpoint is bundled. Local profiles and JSON import/export remain available. Cloud actions report that the service is disabled.

## Issues and contributions

Report bugs with your Minecraft version, mod version and steps to reproduce. Remove credentials and personal information from logs before sharing them. Pull requests are welcome.
