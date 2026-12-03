# KEY2 툴킷 · KEY2 런처 (작업 이름)

BlackBerry KEY2(LineageOS)의 물리 키보드와 키보드 터치패드를 최대한 활용하기 위한 앱 모음입니다.
개발 초기 단계입니다.

> 이 프로젝트는 BlackBerry 또는 TCL과 관계없는 개인 프로젝트입니다.

## 구성
| 모듈 | 앱 | 내용 |
|---|---|---|
| `common` | — | 두 앱이 함께 쓰는 코드: 초성 검색, 글자 단축키 저장 |
| `toolkit` | KEY2 툴킷 | 접근성 기반 기능. 지금은 상단바 KR/EN 표시 |
| `launcher` | KEY2 런처 | 홈 화면. 홈 화면이 멈추지 않도록 툴킷과 별도 앱으로 분리 |

## 지금 들어 있는 기능
**KEY2 툴킷**
- 한/영 표시: 키보드가 열려 있을 때만 상단바에 현재 입력 언어(KR/EN) 표시

**KEY2 런처** (0.1.0, 기기 시험 전)
- 홈 화면: 시계·날짜·날씨, 홈 격자(한 줄 4~6개), 독 4칸 + 가운데 앱 서랍 버튼
- 앱 서랍: 가나다순, 검색(초성 검색 지원: `ㅋㅋㅇ` → 카카오톡), Enter로 첫 결과 실행
- 물리 키보드 (BlackBerry 런처 방식)
  - 글자 길게 누르기 → 지정한 앱 실행
  - 글자 짧게 누르기 → 바로 검색 시작 (설정에서 '짧게 누르기 단축키'를 켜면 지정한 앱 실행)
  - 앱을 길게 누르고 '글자 단축키 지정'으로 26글자 × 짧게/길게 = 52개 지정
- 제스처: 위로 쓸기 = 앱 서랍, 빈 곳 아래로 쓸기 = 알림창, 빈 곳 길게 누르기 = 배경화면·설정
- 날씨 애니메이션: 맑음(해·햇살 / 밤에는 달·별), 구름, 안개, 이슬비·비(유리 물방울), 눈, 뇌우(번개)
  - 홈에 들어올 때 3.5초간 강하게 보여 준 뒤 은은하게 유지, 다른 앱을 쓰는 동안에는 멈춤
  - 날씨 영역을 누르면 Breezy Weather가 설치되어 있으면 열기

## 권한과 쓰는 이유
| 앱 | 권한 | 이유 |
|---|---|---|
| 툴킷 | 접근성 서비스 | 키보드 창이 떠 있는지 확인 (화면 내용은 읽지 않음) |
| 툴킷 | 알림 | 상단바 KR/EN 아이콘 |
| 런처 | 인터넷 | Open-Meteo에서 날씨 받기 (API 키 없음). 좌표는 약 1km 단위로 반올림해서 보냄 |
| 런처 | 대략적 위치 | 설정에서 '현재 위치 사용'을 켤 때만 요청 |
| 런처 | 상태 표시줄 펼치기 | 빈 곳 아래로 쓸어 알림창 열기 |

## 대상 기기
- BlackBerry KEY2 (athena), LineageOS 22.2 ZKrab (Android 15)에서 개발
- 최소 Android 11 (API 30)

## 빌드
Gradle 8.11 + Android Gradle Plugin 8.7 + JDK 17. Android SDK 경로는 `local.properties`의 `sdk.dir`에 적습니다(저장소에 올리지 않음).

```bash
./gradlew testDebugUnitTest assembleDebug
# toolkit/build/outputs/apk/debug/toolkit-debug.apk
# launcher/build/outputs/apk/debug/launcher-debug.apk
```

- 디버그 서명 키는 저장소 밖 `../keys/key2-toolkit-debug.keystore`가 있으면 그것을, 없으면 Gradle 기본 키를 씁니다.
- 배포용 서명 키는 환경 변수 `KEY2_RELEASE_KEYSTORE` 등으로 넣습니다(GitHub Actions 비밀값용).

## 라이선스
미정 (첫 공개 전에 결정)
