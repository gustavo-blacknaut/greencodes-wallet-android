# GreenCodes Wallet Android

Carteira autocustodial de criptomoedas para Android, escrita em Kotlin e Jetpack Compose. Um projeto GreenCodes Labs.

- **Redes:** Bitcoin, Litecoin, Solana, Ethereum, BNB Chain e Polygon
- **Seed única BIP39:** 12 ou 24 palavras com derivação padrão (`m/84'/0'/0'/0/0`, `m/84'/2'/0'/0/0`, `m/44'/501'/0'/0'`, `m/44'/60'/0'/0/0`)
- **Compatibilidade de backup:** lê e exporta o formato `.gcwallet` (AES-256-GCM + PBKDF2-HMAC-SHA256 com 600 mil iterações)
- **Proteção de tela:** ativa `FLAG_SECURE` ao exibir palavras de recuperação e opcionalmente em todo o app

## Desenvolvimento

Requisitos: Android Studio Ladybug+ e JDK 21.

```bash
./gradlew assembleDebug
```

Build de release:

```bash
./gradlew assembleRelease
```

## Estrutura

```
app/src/main/java/labs/greencodes/wallet/
  MainActivity.kt
  model/Models.kt
  crypto/
    Bip39.kt
    KeyDerivation.kt
    VaultCrypto.kt
  data/VaultStore.kt
  network/WalletRepository.kt
  ui/
    WalletViewModel.kt
    theme/Theme.kt
    screens/
      OnboardingScreen.kt
      PortfolioScreen.kt
      SendScreen.kt
      ReceiveScreen.kt
      HistoryScreen.kt
      SettingsScreen.kt
```

## Licença

MIT
