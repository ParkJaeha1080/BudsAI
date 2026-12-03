# BudsAI

Galaxy Buds용 한국어 음성 AI 도우미의 Android 프로젝트입니다.

## 현재 구현 (0.1.0)

- 한국어 음성 입력: Android 음성 인식 서비스 사용
- Gemini API 호출
- Android 한국어 TTS로 답변 읽기
- GitHub Actions에서 Debug APK 자동 빌드

**중요:** 현재 버전은 앱에서 직접 '말하기' 버튼을 누르는 방식입니다. "헤이 BudsAI" 웨이크워드 상시 감지는 아직 연결되지 않았습니다. 한국어 호출어 모델과 Android 백그라운드 마이크 권한/포그라운드 서비스 설계를 확인한 뒤 별도 단계로 추가해야 합니다.

## APK 받기

1. GitHub 저장소의 **Actions** 탭을 엽니다.
2. **Build BudsAI APK** 실행이 완료될 때까지 기다립니다.
3. 실행 결과의 **Artifacts**에서 `BudsAI-debug-apk`를 내려받습니다.
4. ZIP 압축을 풀고 `app-debug.apk`를 Galaxy S25에 설치합니다.

## 사용법

1. 앱을 열고 Gemini API 키를 입력합니다.
2. **말하기**를 누르고 마이크 권한을 허용합니다.
3. 한국어로 질문합니다.
4. 답변은 화면에 표시되고 한국어 TTS로 읽힙니다. 이어폰이 연결되어 있으면 Android 오디오 출력 설정에 따라 이어폰으로 재생됩니다.

Gemini API 키는 앱 안에 입력하세요. 키를 소스 코드, 공개 이슈, 커밋에 올리지 마세요. APK에 입력한 개인용 키도 앱 외부에 안전하게 보관되는 것은 아니므로 이 빌드는 개인 테스트용입니다.

## 개발 환경

- Kotlin
- Android SDK 35
- JDK 17
- Gradle 8.11.1
- Android Gradle Plugin 8.9.2
