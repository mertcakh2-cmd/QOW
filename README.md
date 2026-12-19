# QOW
Android chat app for Qwen models. No Firebase, no backend: everything is stored on-device.
- On-device open-source models (Qwen, DeepSeek R1, Phi-4 mini, SmolLM, TinyLlama) downloaded in-app and run offline with MediaPipe, no API key
- Optional cloud (OpenRouter) and your own Ollama server
- Streaming replies with thinking + typing animations, saved chats
- Liquid-glass UI over a snowy background you can replace (png/jpg/gif)
- Connectors: Google Calendar, Drive, Tasks, GitHub, plus custom HTTP connectors

Publish from Termux: `bash publish.sh`. GitHub Actions builds the APK (Releases page).
