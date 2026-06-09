# 배달 메모 (Delivery Notes)

배달 기사를 위한 **위치 기반 메모 브리핑** 안드로이드 앱입니다.
배달지에 도착해 다른 앱(배민/쿠팡 등) 위에 떠 있는 **반투명 버튼**을 누르면,
현재 위치에 저장해 둔 메모(현관 비번 · 진입 요령 등)를 **팝업과 음성**으로 보여줍니다.

## 핵심 동작 (원터치 방식)

```
배달지 도착 → 다른 앱 위의 반투명 버튼 터치
        ↓
현재 GPS 위치 확인
        ↓
근처(설정 반경 내)에 저장된 메모가…
   • 1개  → 팝업 + 음성 브리핑
   • 여러 개 → 가까운 순 목록에서 선택
   • 없음  → "이 위치에 메모 저장" 입력 폼
```

> 다른 앱의 데이터를 읽지 않습니다. **내 GPS 위치**만 사용하므로 약관/정책 문제가 없습니다.

## 기능

- 🔘 다른 앱 위에 뜨는 반투명 플로팅 버튼 (드래그로 위치 이동, 탭으로 실행)
- 📍 버튼 탭 시 현재 위치 1회 측정 → 반경 내 메모 검색
- 🗂️ 항목별 메모: 현관 비번 / 진입 요령 / 주차 / 주의사항 / 기타
- 🔊 한국어 음성(TTS) 브리핑 (설정에서 끄기 가능)
- 🎚️ 위치 인식 반경 조절 (10~100m, 기본 40m)
- 💾 백업 내보내기 / 가져오기 (JSON)

## 기술 스택

- Kotlin · Jetpack Compose (Material 3)
- Room (로컬 DB)
- FusedLocationProvider (위치)
- Foreground Service + `SYSTEM_ALERT_WINDOW` (오버레이 버튼)
- Android TextToSpeech (음성)
- minSdk 26 / targetSdk 34

## 빌드 방법

이 프로젝트는 **Android Studio**(Hedgehog 이상 권장)에서 열어 빌드하는 것을 권장합니다.

1. Android Studio에서 `delivery-notes-app/` 폴더를 엽니다.
2. Gradle 동기화가 끝나면 실기기(또는 에뮬레이터)에 실행합니다.
3. 앱 첫 실행 시 두 가지 권한을 허용합니다.
   - **다른 앱 위에 표시** (오버레이 버튼)
   - **위치** 권한
4. "버튼 켜기"를 누르면 화면 위에 반투명 버튼이 나타납니다.

명령줄 빌드:

```bash
./gradlew assembleDebug
```

> ⚠️ 첫 빌드 시 Android Gradle Plugin·의존성 다운로드를 위해 인터넷 연결이 필요합니다.

## 프로젝트 구조

```
app/src/main/java/com/deliverynotes/app/
├── DeliveryNotesApp.kt        # Application (repository/settings 보관)
├── data/                      # Room: DeliveryNote, DAO, DB, Repository, SettingsStore
├── location/LocationProvider.kt  # 1회성 현재 위치 측정
├── overlay/OverlayService.kt     # 플로팅 버튼 (Foreground Service)
├── tts/Speaker.kt             # 음성 브리핑
├── util/GeoUtils.kt           # 좌표 간 거리 계산
└── ui/
    ├── MainActivity.kt        # 메인 화면 (권한/버튼/설정/목록/백업)
    ├── MainViewModel.kt
    ├── BriefActivity.kt       # 버튼 탭 시 뜨는 브리핑/선택/저장 팝업
    └── NoteEditor.kt          # 메모 입력 폼 (공용)
```

## 알려진 제약 / 다음 단계

- 같은 아파트 단지 등 메모가 몰린 곳은 **반경 내 목록 선택**으로 대응합니다. (반경 조절 권장)
- 향후: 음성으로 메모 입력(STT), 사진 첨부, 도착 시 진동 귀띔, 메모 검색/지도 보기.
