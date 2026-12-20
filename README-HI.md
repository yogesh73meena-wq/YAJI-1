# YAJI – Proactive Personal Manager (शुरुआती प्रोजेक्ट)

यह पहला Android foundation build है:
- हिंदी डैशबोर्ड
- लोकल उधार रिकॉर्ड
- लोकल कामों की सूची
- शुरुआती personal memory screen
- GitHub Actions से cloud APK build

## APK कैसे बनेगा
1. GitHub पर नया खाली repository बनाएं।
2. इस ZIP की सभी फाइलें repository में upload करें।
3. GitHub में Actions टैब खोलें।
4. `Build YAJI APK` workflow चलाएं (या main पर push के बाद अपने आप चलेगा)।
5. सफल build के बाद `YAJI-debug-apk` artifact डाउनलोड करें।

## जरूरी सीमाएँ
यह v0.1 foundation है, पूरा JARVIS नहीं। इसमें अभी ऑनलाइन AI, background proactive notifications, voice conversation, secure cloud sync और Android automation शामिल नहीं हैं। इन्हें अगले चरणों में जोड़ा जाएगा। ऐप में दर्ज डेटा फिलहाल फोन के स्थानीय app storage में रहता है। ऐप uninstall या data clear करने से पहले backup सुविधा अगले संस्करण में जोड़नी होगी।
