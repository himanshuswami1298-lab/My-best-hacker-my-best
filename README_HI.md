# HACKER AI — Local Brain Starter

यह प्रोजेक्ट 4 GB RAM / 64 GB storage वाले Android फोन के लिए बनाया गया शुरुआती ढांचा है।

## चुना गया Offline AI model
- **Qwen3-0.6B GGUF, Q4_K_M** (लगभग 462 MiB)
- कारण: 0.6B छोटा मॉडल है, GGUF फॉर्मेट llama.cpp के साथ चलता है, और Qwen3 100+ भाषाओं का समर्थन बताता है।
- 4 GB RAM में भी Android सिस्टम और दूसरे ऐप RAM लेते हैं, इसलिए कम context (2048 tokens) और एक समय में कम ऐप चलाना बेहतर है।
- यह ChatGPT-जैसी क्षमता नहीं देगा, न ही सब कुछ जानता है। इसकी जानकारी सीमित/पुरानी हो सकती है। पूरी तरह offline होने पर live web जानकारी नहीं मिलेगी।

## जरूरी सच्चाई
यह ZIP **Android Studio project scaffold** है, तैयार APK नहीं। Android पर वास्तविक inference के लिए llama.cpp का Android binding/native libraries जोड़ना और model file फोन में रखना होगा। आधिकारिक Android binding उदाहरण:
https://github.com/ggml-org/llama.cpp/tree/master/examples/llama.android

## मॉडल
Official Qwen3 GGUF repository:
https://huggingface.co/Qwen/Qwen3-0.6B-GGUF

Q4_K_M quantized file का प्रकाशित आकार लगभग 484 MB (लगभग 462 MiB) है। इस प्रोजेक्ट में model weights शामिल नहीं हैं।

## इस starter में क्या है
- HACKER AI नाम का dark blue HUD-style basic chat screen
- हिंदी/अंग्रेज़ी prompt interface
- Model file चुनने के लिए Storage Access Framework picker
- अभी local engine adapter एक साफ placeholder है; llama.cpp Android binding जोड़ने के बाद inference चालू होगा
- कोई API key नहीं

## अगला तकनीकी चरण
1. Android Studio में project खोलें और Gradle sync करें।
2. आधिकारिक llama.cpp Android example को project में integrate करें।
3. Qwen3 GGUF Q4_K_M model को डाउनलोड करके app में चुनें।
4. 4 GB RAM डिवाइस पर context 2048 से शुरू करें; अगर फोन धीमा/गरम हो तो और कम करें।

## Build environment
- JDK 17
- Android SDK 35
- Android Gradle Plugin 8.7.3
- Kotlin 2.0.21
- minSdk 26

Termux में केवल Gradle install कर देने से Android SDK/NDK और native build chain अपने-आप उपलब्ध नहीं होते। Android Studio या cloud build ज्यादा आसान रहेगा।
