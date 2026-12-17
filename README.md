# MoaTab

광고를 보는 동안 숏폼·방치형 게임·여러 앱을 오버레이 창으로 오가며 쓰는 Android 앱.

## 스택

- Kotlin, Jetpack Compose (Material 3), Navigation 3
- Hilt, Room(작업 데이터), DataStore(설정)
- androidx.webkit(웹뷰 작업), lifecycle-service(오버레이 서비스)
- kotlinx-serialization, coroutines, AboutLibraries

## 구조

```
app/src/main/java/com/moatab/app/
├─ ui/theme/        디자인 시스템 토큰(색·타이포·간격·모서리)
├─ ui/navigation/   Navigation 3 라우트와 NavDisplay
├─ ui/home/         홈(전원 버튼, 퀵 작업)
├─ overlay/         오버레이 포그라운드 서비스, 권한
├─ data/local/      Room
├─ data/settings/   DataStore
└─ di/              Hilt 모듈
```

## 빌드

Android Studio(최신 안정판)로 열거나:

```
./gradlew assembleDebug
```

minSdk 26 (오버레이 `TYPE_APPLICATION_OVERLAY`), compileSdk 37.2, JDK 17.

## 기여

브랜치·커밋·PR 규칙은 [CONTRIBUTING.md](CONTRIBUTING.md)를 따릅니다. 작업 대상 브랜치는 `develop` 입니다.
