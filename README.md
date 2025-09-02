````markdown
# Voice-to-Voice Translator App

A mobile application that converts spoken words in one language into translated speech in another language in real-time. Built for Android using Java, this app leverages speech recognition, translation APIs, and text-to-speech functionality to provide an interactive multilingual communication tool.

---

## Features

- **Speech Recognition:** Convert spoken words into text using Android's `RecognizerIntent`.
- **Multilingual Translation:** Supports translation between multiple languages (English, Hindi, Spanish, French, German, and more) using **LibreTranslate** and fallback with **MyMemory** API.
- **Text-to-Speech (TTS):** Reads out the translated text in the target language.
- **Firebase Integration:** Stores translation history in real-time using Firebase Realtime Database.
- **User-Friendly Interface:** Simple UI with language selection spinners, buttons for recording, translating, playing, and saving.

---

## Screenshots


---

## Technologies & Tools Used

- Android Studio – IDE for Android development.
- Java – Primary programming language.
- Firebase Realtime Database – For storing translation history.
- TextToSpeech (TTS – Android TTS API for reading out translations.
- SpeechRecognizer API – For converting speech to text.
- LibreTranslate API – Open-source translation API.
- MyMemory API – Public free API used as a fallback for translations.
- HTTPURLConnection & JSON Parsing – Handling API requests and responses.

---

## Supported Languages

Currently supports translation between:

- English (`en`)
- Hindi (`hi`)
- Spanish (`es`)
- French (`fr`)
- German (`de`)
- Italian (`it`)
- Portuguese ('pt')
- Russian ('ru')
- Japanese ('ja')
- Chinese ('zh')
- Korean ('ko')

---

## Installation & Setup

1. **Clone the repository:**
   ```bash
   git clone https://github.com/yourusername/voice-to-voice-translator.git
2. **Open the project** in Android Studio.
3. **Add Firebase configuration:**

   * Go to Firebase Console → Add Android app → Download `google-services.json`.
   * Place it in `app/` directory.
4. **Grant microphone permission** when prompted.
5. **Run the app** on an Android device or emulator.

---

## Usage

1. Open the app.
2. Select **source** and **target** languages from the spinners.
3. Tap the **Record** button and speak into your microphone.
4. Tap **Translate** to convert the spoken text.
5. Tap **Play** to hear the translation.
6. Translations are automatically saved to Firebase.

---

## Notes

* Ensure internet connection for translation APIs.
* Some TTS voices may not support all languages. If unsupported, English is used by default.
* Firebase Realtime Database rules should allow write access for saving translations during testing.

---

## Future Improvements

* Support more languages dynamically via API.
* Allow offline translations using on-device models.
* Enable storing and managing translation history locally.
* Implement speech speed and voice selection for TTS.

---

## Author

**Sejal Jain** – Recent graduate from NIT Hamirpur

* GitHub: [https://github.com/saywater28](https://github.com/saywater28)
* LinkedIn: [https://www.linkedin.com/in/saywater](https://www.linkedin.com/in/saywater)
```
