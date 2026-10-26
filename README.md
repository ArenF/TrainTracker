# TrainTracker

기차 정보를 조회하고 추적하는 Android 애플리케이션.

## 기술 스택

- **언어**: Kotlin
- **UI**: Jetpack Compose + Material 3 (일부 View / XML 레이아웃 병행)
- **최소 SDK**: 24 (Android 7.0)
- **타깃 / 컴파일 SDK**: 37
- **백엔드 연동**: Firebase (Analytics)

## 프로젝트 구조

```
TrainTracker/
├── app/                     # 앱 모듈
│   ├── src/main/            # 소스 · 리소스 · AndroidManifest
│   │   └── java/com/choochoo/traintracker/
│   ├── google-services.json # Firebase 설정
│   └── build.gradle.kts
├── gradle/                  # 버전 카탈로그(libs.versions.toml) 등
├── build.gradle.kts         # 루트 빌드 스크립트
└── settings.gradle.kts
```

- 패키지: `com.choochoo.traintracker`

## 시작하기

### 요구 사항

- Android Studio (최신 버전 권장)
- JDK 11
- Android SDK 37

### 빌드 & 실행

```bash
# 디버그 APK 빌드
./gradlew assembleDebug

# 연결된 기기/에뮬레이터에 설치
./gradlew installDebug
```

또는 Android Studio에서 프로젝트를 열고 **Run ▶** 을 실행합니다.

### 테스트

```bash
# 로컬 단위 테스트
./gradlew test

# 계측 테스트 (기기/에뮬레이터 필요)
./gradlew connectedAndroidTest
```

## 참고

- `local.properties`는 로컬 SDK 경로를 담고 있어 버전 관리에서 제외됩니다.
- Firebase 설정(`google-services.json`)은 private 레포 기준으로 커밋에 포함되어 있습니다.
